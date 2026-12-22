package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BContractNodeProgressMapper;
import com.sf.biz.model.dto.contract.ContractNodeOverdueProgressDTO;
import com.sf.biz.model.entity.BContractNodeProgress;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.entity.RContractsSubject;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.sf.biz.model.enums.ContractNodeStatusEnum;
import com.sf.biz.model.vo.contract.ContractNodeProgressVO;
import com.sf.biz.service.IBContractNodeProgressService;
import com.sf.biz.service.IBProjectsService;
import com.sf.biz.service.IRContractsSubjectNodesService;
import com.sf.biz.service.IRContractsSubjectService;
import com.sf.biz.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * <p>
 * 合同节点逾期进展填报 服务实现类
 * </p>
 * <p>仅「已逾期且未完成」的合同节点可填报，且仅该项目负责人可填报；每次填报追加一条记录，历史不覆盖。</p>
 *
 * @author Wh
 * @since 2026-12-18
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BContractNodeProgressServiceImpl
        extends ServiceImpl<BContractNodeProgressMapper, BContractNodeProgress>
        implements IBContractNodeProgressService {

    private final IRContractsSubjectNodesService contractNodesService;

    private final IRContractsSubjectService contractsSubjectService;

    private final IBProjectsService projectsService;

    private final SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long reportOverdueProgress(ContractNodeOverdueProgressDTO reportDTO, LoginUserInfo currentUser) {
        RContractsSubjectNodes node = contractNodesService.getById(reportDTO.getNodeId());
        if (ObjectUtil.isNull(node) || DeleteFlagEnum.REMOVE.equals(node.getDelFlag())) {
            throw new InvalidParamException("合同节点不存在：" + reportDTO.getNodeId());
        }
        if (!isOverdue(node)) {
            throw new InvalidParamException("该合同节点未逾期或已完成，不支持填报逾期进展");
        }

        // 节点 → 合同标的 → 项目，取项目负责人做权限校验
        RContractsSubject subject = ObjectUtil.isNull(node.getContractSubjectId())
                ? null : contractsSubjectService.getById(node.getContractSubjectId());
        Long projectId = ObjectUtil.isNull(subject) ? null : subject.getProjectId();
        BProjects project = ObjectUtil.isNull(projectId) ? null : projectsService.getById(projectId);
        if (ObjectUtil.isNull(project) || DeleteFlagEnum.REMOVE.equals(project.getDelFlag())) {
            throw new InvalidParamException("合同节点所属项目不存在，无法填报逾期进展");
        }
        if (ObjectUtil.isNull(currentUser) || !Objects.equals(project.getProjectLeaderId(), currentUser.getUserId())) {
            throw new InvalidParamException("仅项目负责人可填报合同节点逾期进展");
        }

        BContractNodeProgress progress = new BContractNodeProgress()
                .setContractNodeId(node.getId())
                .setContractId(node.getContractId())
                .setContractSubjectId(node.getContractSubjectId())
                .setProjectId(project.getId())
                .setNodeName(node.getNodeName())
                .setPlannedDate(node.getPlannedDate())
                .setOverdueReason(reportDTO.getOverdueReason().trim())
                .setCurrentProgress(reportDTO.getCurrentProgress().trim())
                .setTargetPlan(reportDTO.getTargetPlan().trim());
        progress.pushCreatedInfo(currentUser.getUserId());

        save(progress);
        log.info("填报合同节点逾期进展，节点ID: {}, 项目ID: {}, 记录ID: {}",
                node.getId(), project.getId(), progress.getId());
        return progress.getId();
    }

    /**
     * 节点是否处于「已逾期且未完成」状态
     * <p>逾期：计划时间早于当天；未完成：无实际完成时间且状态非已结清。</p>
     *
     * @param node 合同节点
     * @return 是返回 true
     */
    private boolean isOverdue(RContractsSubjectNodes node) {
        if (ObjectUtil.isNull(node.getPlannedDate()) || !node.getPlannedDate().isBefore(LocalDate.now())) {
            return false;
        }
        return ObjectUtil.isNull(node.getActualCompletionDate())
                && !ContractNodeStatusEnum.SETTLED.equals(node.getNodeStatus());
    }

    @Override
    public List<ContractNodeProgressVO> listByNodeId(Long nodeId) {
        if (ObjectUtil.isNull(nodeId)) {
            return Collections.emptyList();
        }
        List<BContractNodeProgress> records = lambdaQuery()
                .eq(BContractNodeProgress::getContractNodeId, nodeId)
                .eq(BContractNodeProgress::getDelFlag, DeleteFlagEnum.NORMAL)
                .orderByDesc(BContractNodeProgress::getCreatedAt)
                .list();
        if (CollectionUtil.isEmpty(records)) {
            return Collections.emptyList();
        }
        List<ContractNodeProgressVO> voList = records.stream()
                .map(this::transVO)
                .collect(Collectors.toList());
        fillReporterName(voList);
        return voList;
    }

    /**
     * 实体转VO
     */
    private ContractNodeProgressVO transVO(BContractNodeProgress progress) {
        return ContractNodeProgressVO.builder()
                .id(progress.getId())
                .contractNodeId(progress.getContractNodeId())
                .projectId(progress.getProjectId())
                .nodeName(progress.getNodeName())
                .plannedDate(progress.getPlannedDate())
                .overdueReason(progress.getOverdueReason())
                .currentProgress(progress.getCurrentProgress())
                .targetPlan(progress.getTargetPlan())
                .createdAt(progress.getCreatedAt())
                .createdBy(progress.getCreatedBy())
                .build();
    }

    /**
     * 回填填报人姓名，失败时降级为空
     */
    private void fillReporterName(List<ContractNodeProgressVO> voList) {
        try {
            Map<Long, UserBasicInfoVo> userMap = spaceFusionBasicFeignService.getBasicInfoAll().getInfo();
            if (ObjectUtil.isNull(userMap)) {
                return;
            }
            voList.forEach(item -> {
                UserBasicInfoVo user = userMap.get(item.getCreatedBy());
                if (ObjectUtil.isNotNull(user)) {
                    item.setCreatedByName(user.getNickname());
                }
            });
        } catch (Exception e) {
            log.warn("获取人员基础信息失败，填报人姓名降级处理", e);
        }
    }

}
