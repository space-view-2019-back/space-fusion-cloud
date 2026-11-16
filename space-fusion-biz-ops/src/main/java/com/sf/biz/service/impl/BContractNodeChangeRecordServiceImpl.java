package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BContractNodeChangeRecordMapper;
import com.sf.biz.model.bo.NodeChangeFieldDiff;
import com.sf.biz.model.dto.contract.ContractCreateDTO;
import com.sf.biz.model.dto.contract.ContractNodeChangeRecordPageQueryDTO;
import com.sf.biz.model.dto.contract.ProofFileDTO;
import com.sf.biz.model.entity.BContractNodeChangeRecord;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.enums.ContractNodeChangeActionEnum;
import com.sf.biz.model.enums.NodeChangeApprovalStatusEnum;
import com.sf.biz.model.enums.NodeChangeProcessSourceEnum;
import com.sf.biz.model.vo.contract.ContractNodeChangeRecordVO;
import com.sf.biz.service.IBContractNodeChangeRecordService;
import com.sf.biz.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 * 合同节点变更记录 服务实现类（只读留痕，需求 §4.5.1.4 / F-CTR-12）
 * </p>
 * <p>
 * 本期审批流未接入（钉钉抓取模式与 OA 通用流程均未落地），节点变更一律直接生效：
 * approvalStatus = NOT_REQUIRED，processSource = NONE，approvalOpinion 留空。
 * </p>
 *
 * @since 2026-11-13
 */
@Slf4j
@Service
public class BContractNodeChangeRecordServiceImpl
        extends ServiceImpl<BContractNodeChangeRecordMapper, BContractNodeChangeRecord>
        implements IBContractNodeChangeRecordService {

    @Autowired
    private BContractNodeChangeRecordMapper changeRecordMapper;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Override
    public boolean recordNodeChange(RContractsSubjectNodes beforeNode,
                                    ContractCreateDTO.ContractSubjectNodeDTO saveDTO,
                                    BContracts contract,
                                    Long currentUserId) {
        if (ObjectUtil.isNull(beforeNode) || ObjectUtil.isNull(saveDTO) || ObjectUtil.isNull(contract)) {
            return false;
        }

        List<NodeChangeFieldDiff> diffs = diffNode(beforeNode, saveDTO);
        if (CollectionUtil.isEmpty(diffs)) {
            log.info("合同节点无实际变更，不写变更记录，节点ID：{}", beforeNode.getId());
            return false;
        }

        boolean plannedDateChanged = diffs.stream().anyMatch(item -> "plannedDate".equals(item.getField()));
        boolean onlyConfirm = !plannedDateChanged && diffs.stream()
                .allMatch(item -> "actualCompletionDate".equals(item.getField()));

        ContractNatureEnum contractNature = contract.getContractNature();
        ContractNodeChangeActionEnum actionType = onlyConfirm
                ? ContractNodeChangeActionEnum.CONFIRM
                : ContractNodeChangeActionEnum.ADJUST;

        // 计划时间变更属于需求 R23「节点变更」，必须填写变更原因；
        // 收款节点（项目收款合同）还须上传证明材料。
        List<ProofFileDTO> proofFiles = normalizeProofFiles(saveDTO.getProofFiles());
        if (plannedDateChanged) {
            if (StrUtil.isBlank(saveDTO.getChangeReason())) {
                throw new InvalidParamException("变更节点计划时间必须填写变更原因");
            }
            if (ContractNatureEnum.RECEIVABLE.equals(contractNature) && CollectionUtil.isEmpty(proofFiles)) {
                throw new InvalidParamException("收款节点变更计划时间必须上传证明材料");
            }
        }

        Long contractId = ObjectUtil.isNotNull(beforeNode.getContractId())
                ? beforeNode.getContractId() : contract.getId();

        BContractNodeChangeRecord record = new BContractNodeChangeRecord()
                .setContractId(contractId)
                .setContractSubjectId(beforeNode.getContractSubjectId())
                .setContractNodeId(beforeNode.getId())
                .setNodeName(saveDTO.getNodeName())
                .setContractNature(contractNature)
                .setActionType(actionType)
                .setBeforePlannedDate(beforeNode.getPlannedDate())
                .setAfterPlannedDate(saveDTO.getPlannedDate())
                .setChangeData(JacksonUtil.toJsonString(diffs))
                .setChangeReason(saveDTO.getChangeReason())
                .setProofFiles(JacksonUtil.toJsonString(proofFiles))
                .setProcessSource(NodeChangeProcessSourceEnum.NONE)
                .setApprovalStatus(NodeChangeApprovalStatusEnum.NOT_REQUIRED);
        record.pushCreatedInfo(currentUserId);

        save(record);
        log.info("写入合同节点变更记录，节点ID：{}，记录ID：{}，动作类型：{}", beforeNode.getId(), record.getId(), actionType);
        return true;
    }

    @Override
    public Page<ContractNodeChangeRecordVO> listPage(ContractNodeChangeRecordPageQueryDTO page) {
        Page<ContractNodeChangeRecordVO> result = changeRecordMapper.listPage(page);
        fillExtraInfo(result.getRecords());
        return result;
    }

    @Override
    public List<ContractNodeChangeRecordVO> listByNodeId(Long contractNodeId) {
        if (ObjectUtil.isNull(contractNodeId)) {
            return Collections.emptyList();
        }
        List<BContractNodeChangeRecord> records = lambdaQuery()
                .eq(BContractNodeChangeRecord::getContractNodeId, contractNodeId)
                .eq(BContractNodeChangeRecord::getDelFlag, DeleteFlagEnum.NORMAL)
                .orderByDesc(BContractNodeChangeRecord::getCreatedAt)
                .list();
        if (CollectionUtil.isEmpty(records)) {
            return Collections.emptyList();
        }
        List<ContractNodeChangeRecordVO> voList = records.stream()
                .map(this::transVO)
                .collect(Collectors.toList());
        fillExtraInfo(voList);
        return voList;
    }

    /**
     * 计算节点变更明细（只比较本次提交的字段；提交值为空的字段视为未修改）
     *
     * @param beforeNode 变更前节点
     * @param saveDTO    本次提交值
     * @return 变更明细，无变更时返回空集合
     */
    private List<NodeChangeFieldDiff> diffNode(RContractsSubjectNodes beforeNode,
                                               ContractCreateDTO.ContractSubjectNodeDTO saveDTO) {
        List<NodeChangeFieldDiff> diffs = new ArrayList<>();

        if (ObjectUtil.isNotNull(saveDTO.getNodeName())
                && !Objects.equals(beforeNode.getNodeName(), saveDTO.getNodeName())) {
            diffs.add(new NodeChangeFieldDiff("nodeName", "节点名称",
                    beforeNode.getNodeName(), saveDTO.getNodeName()));
        }
        if (ObjectUtil.isNotNull(saveDTO.getPlannedDate())
                && !Objects.equals(beforeNode.getPlannedDate(), saveDTO.getPlannedDate())) {
            diffs.add(new NodeChangeFieldDiff("plannedDate", "计划时间",
                    beforeNode.getPlannedDate(), saveDTO.getPlannedDate()));
        }
        if (ObjectUtil.isNotNull(saveDTO.getTaxNodeAmount())
                && !amountEquals(beforeNode.getTaxNodeAmount(), saveDTO.getTaxNodeAmount())) {
            diffs.add(new NodeChangeFieldDiff("taxNodeAmount", "节点金额（含税）",
                    beforeNode.getTaxNodeAmount(), saveDTO.getTaxNodeAmount()));
        }
        if (ObjectUtil.isNotNull(saveDTO.getActualCompletionDate())
                && !Objects.equals(beforeNode.getActualCompletionDate(), saveDTO.getActualCompletionDate())) {
            diffs.add(new NodeChangeFieldDiff("actualCompletionDate", "实际完成时间",
                    beforeNode.getActualCompletionDate(), saveDTO.getActualCompletionDate()));
        }
        if (ObjectUtil.isNotNull(saveDTO.getConfirmUserId())
                && !Objects.equals(beforeNode.getConfirmUserId(), saveDTO.getConfirmUserId())) {
            diffs.add(new NodeChangeFieldDiff("confirmUserId", "确认人ID",
                    beforeNode.getConfirmUserId(), saveDTO.getConfirmUserId()));
        }
        return diffs;
    }

    /**
     * 金额比较：忽略精度差异
     */
    private boolean amountEquals(BigDecimal before, BigDecimal after) {
        if (ObjectUtil.isNull(before) && ObjectUtil.isNull(after)) {
            return true;
        }
        if (ObjectUtil.isNull(before) || ObjectUtil.isNull(after)) {
            return false;
        }
        return before.compareTo(after) == 0;
    }

    /**
     * 证明材料清洗：过滤空地址，保留有效文件
     */
    private List<ProofFileDTO> normalizeProofFiles(List<ProofFileDTO> proofFiles) {
        if (CollectionUtil.isEmpty(proofFiles)) {
            return Collections.emptyList();
        }
        return proofFiles.stream()
                .filter(Objects::nonNull)
                .filter(item -> StrUtil.isNotBlank(item.getFileUrl()))
                .peek(item -> item.setFileUrl(item.getFileUrl().trim()))
                .collect(Collectors.toList());
    }

    /**
     * 实体转VO（合同冗余信息与变更人姓名由 {@link #fillExtraInfo} 统一回填）
     */
    private ContractNodeChangeRecordVO transVO(BContractNodeChangeRecord record) {
        ContractNodeChangeRecordVO vo = new ContractNodeChangeRecordVO();
        vo.setId(record.getId());
        vo.setContractId(record.getContractId());
        vo.setContractSubjectId(record.getContractSubjectId());
        vo.setContractNodeId(record.getContractNodeId());
        vo.setNodeName(record.getNodeName());
        vo.setContractNature(record.getContractNature());
        vo.setActionType(record.getActionType());
        vo.setActionTypeDesc(ObjectUtil.isNull(record.getActionType()) ? null : record.getActionType().getDesc());
        vo.setBeforePlannedDate(record.getBeforePlannedDate());
        vo.setAfterPlannedDate(record.getAfterPlannedDate());
        vo.setChangeList(JacksonUtil.jsonToList(record.getChangeData(), NodeChangeFieldDiff.class));
        vo.setChangeReason(record.getChangeReason());
        vo.setProofFiles(JacksonUtil.jsonToList(record.getProofFiles(), ProofFileDTO.class));
        vo.setProcessSource(record.getProcessSource());
        vo.setProcessId(record.getProcessId());
        vo.setApprovalStatus(record.getApprovalStatus());
        vo.setApprovalOpinion(record.getApprovalOpinion());
        vo.setCreatedAt(record.getCreatedAt());
        vo.setCreatedBy(record.getCreatedBy());
        return vo;
    }

    /**
     * 回填变更人姓名
     */
    private void fillExtraInfo(List<ContractNodeChangeRecordVO> records) {
        if (CollectionUtil.isEmpty(records)) {
            return;
        }
        Set<Long> userIds = records.stream()
                .map(ContractNodeChangeRecordVO::getCreatedBy)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (CollectionUtil.isEmpty(userIds)) {
            return;
        }
        Map<Long, UserBasicInfoVo> userMap;
        try {
            userMap = spaceFusionBasicFeignService.getBasicInfoAll().getInfo();
        } catch (Exception e) {
            log.warn("获取用户信息失败，变更人姓名将为空：{}", e.getMessage());
            return;
        }
        if (ObjectUtil.isNull(userMap)) {
            return;
        }
        records.forEach(item -> {
            UserBasicInfoVo user = userMap.get(item.getCreatedBy());
            if (ObjectUtil.isNotNull(user)) {
                item.setCreatedByName(user.getNickname());
            }
        });
    }
}
