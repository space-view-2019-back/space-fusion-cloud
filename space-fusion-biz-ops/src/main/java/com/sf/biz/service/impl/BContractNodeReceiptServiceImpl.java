package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BContractNodeReceiptMapper;
import com.sf.biz.model.dto.contract.ContractNodeReceiptBatchConfirmDTO;
import com.sf.biz.model.dto.contract.ContractNodeReceiptConfirmDTO;
import com.sf.biz.model.dto.contract.ContractNodeReceiptInitiateDTO;
import com.sf.biz.model.dto.contract.ContractNodeReceiptPageQueryDTO;
import com.sf.biz.model.dto.contract.ProofFileDTO;
import com.sf.biz.model.dto.contract.ReceiptNoticeSaveDTO;
import com.sf.biz.model.entity.BContractNodeReceipt;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.entity.RContractsSubject;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.enums.ContractNodeStatusEnum;
import com.sf.biz.model.enums.NodeReceiptConfirmStatusEnum;
import com.sf.biz.model.enums.NodeReceiptSourceEnum;
import com.sf.biz.model.enums.ProjectStatusEnum;
import com.sf.biz.model.vo.contract.ContractNodeReceiptPageVO;
import com.sf.biz.model.vo.contract.ContractNodeReceiptPendingVO;
import com.sf.biz.service.IBContractsService;
import com.sf.biz.service.IBProjectsService;
import com.sf.biz.service.IContractNodeReceiptService;
import com.sf.biz.service.IRContractsSubjectNodesService;
import com.sf.biz.service.IRContractsSubjectService;
import com.sf.biz.service.feign.SpaceFusionBasicFeignService;
import com.sf.biz.util.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 * 节点收款单 服务实现类（收款侧统一收款单据）
 * </p>
 * <p>
 * 两个入口共用同一张表 {@code b_contract_node_receipt}，结果一致（已确认且金额足额后节点置为完成状态）：
 * </p>
 * <ul>
 *     <li>市场部直接登记（原「到款通知单」）：登记即已确认，节点随即完成</li>
 *     <li>负责人发起请款（上传请款凭证）→ 市场部确认（上传确认凭证）：确认后节点随即完成</li>
 * </ul>
 *
 * @since 2026-12-19
 */
@Slf4j
@Service
public class BContractNodeReceiptServiceImpl extends ServiceImpl<BContractNodeReceiptMapper, BContractNodeReceipt>
        implements IContractNodeReceiptService {

    @Autowired
    private IBContractsService contractsService;

    @Autowired
    private IBProjectsService projectsService;

    @Autowired
    private IRContractsSubjectNodesService contractsSubjectNodesService;

    @Autowired
    private IRContractsSubjectService contractsSubjectService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<Long> initiateReceipt(ContractNodeReceiptInitiateDTO initiateDTO, Long currentUserId) {
        log.info("发起节点收款，合同ID：{}，节点ID：{}，操作人：{}",
                initiateDTO.getContractId(), initiateDTO.getContractNodeId(), currentUserId);

        // 1. 合同与节点校验
        RContractsSubjectNodes node = validContractNode(initiateDTO.getContractId(), initiateDTO.getContractNodeId());

        // 2. 请款凭证校验：负责人发起请款必须上传附件
        List<ProofFileDTO> attachments = normalizeAttachments(initiateDTO.getAttachments());
        if (CollectionUtil.isEmpty(attachments)) {
            throw new InvalidParamException("发起收款必须上传请款凭证");
        }

        // 3. 收款金额校验：同一节点累计收款（含待确认）不得超过节点含税金额
        BigDecimal receiptAmount = ObjectUtil.defaultIfNull(initiateDTO.getReceiptAmount(), BigDecimal.ZERO);
        checkAmountLimit(node, receiptAmount, null);

        // 4. 落库：生成待确认的节点收款单
        BContractNodeReceipt receipt = new BContractNodeReceipt()
                .setProjectId(resolveProjectId(node))
                .setContractId(node.getContractId())
                .setContractSubjectId(node.getContractSubjectId())
                .setContractNodeId(node.getId())
                .setSourceType(NodeReceiptSourceEnum.LEADER_REQUEST)
                .setReceiptAmount(receiptAmount)
                .setReceiptDate(initiateDTO.getReceiptDate())
                .setPayerUnit(initiateDTO.getPayerUnit())
                .setReceiptDescription(initiateDTO.getReceiptDescription())
                .setInitiateAttachmentInfo(JacksonUtil.toJsonString(attachments))
                .setConfirmStatus(NodeReceiptConfirmStatusEnum.PENDING_CONFIRM);
        receipt.setId(IdUtil.getSnowflakeNextId());
        receipt.pushCreatedInfo(currentUserId);
        save(receipt);

        log.info("发起节点收款成功，收款单ID：{}，节点ID：{}", receipt.getId(), node.getId());
        return CommonResponse.success(receipt.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<Boolean> confirmReceipt(ContractNodeReceiptConfirmDTO confirmDTO, Long currentUserId) {
        log.info("确认收款，收款单ID：{}，操作人：{}", confirmDTO.getReceiptId(), currentUserId);
        return confirmReceipts(Collections.singletonList(confirmDTO.getReceiptId()),
                confirmDTO.getConfirmAttachments(), currentUserId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<Boolean> confirmReceiptBatch(ContractNodeReceiptBatchConfirmDTO batchConfirmDTO, Long currentUserId) {
        log.info("批量确认收款，收款单数量：{}，操作人：{}",
                ObjectUtil.isNull(batchConfirmDTO.getReceiptIds()) ? 0 : batchConfirmDTO.getReceiptIds().size(), currentUserId);
        return confirmReceipts(batchConfirmDTO.getReceiptIds(), batchConfirmDTO.getConfirmAttachments(), currentUserId);
    }

    /**
     * 确认收款核心逻辑（单条与批量共用）
     * <p>多条收款单共用同一份确认凭证；逐单校验存在性与待确认状态、合同与节点合法性，
     * 全部校验通过后再统一落库，并按节点（去重）重算累计已收款金额与节点状态。</p>
     *
     * @param receiptIds        收款单ID列表
     * @param confirmAttachments 确认附件（本批共用）
     * @param currentUserId     当前操作人
     * @return 是否确认成功
     */
    private CommonResponse<Boolean> confirmReceipts(List<Long> receiptIds, List<ProofFileDTO> confirmAttachments,
                                                     Long currentUserId) {
        // 0. 权限校验：仅管理人员（超管 / 本模块管理员）可确认收款
        if (SpaceFusionStpUtil.isCommonUser()) {
            throw new InvalidParamException("仅管理人员可确认收款");
        }

        // 1. 收款单ID规整：过滤空值并去重
        List<Long> idList = ObjectUtil.isNull(receiptIds) ? Collections.emptyList() : receiptIds.stream()
                .filter(ObjectUtil::isNotNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollectionUtil.isEmpty(idList)) {
            throw new InvalidParamException("收款单不能为空");
        }

        // 2. 收款单校验：必须存在且处于待确认状态
        Map<Long, BContractNodeReceipt> receiptMap = listByIds(idList).stream()
                .collect(Collectors.toMap(BContractNodeReceipt::getId, item -> item, (a, b) -> a));
        for (Long receiptId : idList) {
            BContractNodeReceipt receipt = receiptMap.get(receiptId);
            if (ObjectUtil.isNull(receipt) || DeleteFlagEnum.REMOVE.equals(receipt.getDelFlag())) {
                throw new InvalidParamException("节点收款单不存在");
            }
            if (!NodeReceiptConfirmStatusEnum.PENDING_CONFIRM.equals(receipt.getConfirmStatus())) {
                throw new InvalidParamException("该节点收款单已确认，请勿重复确认");
            }
        }

        // 3. 合同与节点校验（逐单校验，保证与单条确认口径一致）
        Set<Long> nodeIds = new LinkedHashSet<>();
        for (Long receiptId : idList) {
            BContractNodeReceipt receipt = receiptMap.get(receiptId);
            RContractsSubjectNodes node = validContractNode(receipt.getContractId(), receipt.getContractNodeId());
            nodeIds.add(node.getId());
        }

        // 4. 确认附件校验：确认收款必须上传附件（本批共用同一份）
        List<ProofFileDTO> attachments = normalizeAttachments(confirmAttachments);
        if (CollectionUtil.isEmpty(attachments)) {
            throw new InvalidParamException("确认收款必须上传附件");
        }

        // 5. 收款单置为已确认
        String attachmentInfo = JacksonUtil.toJsonString(attachments);
        LocalDateTime confirmTime = LocalDateTime.now();
        for (Long receiptId : idList) {
            BContractNodeReceipt receipt = receiptMap.get(receiptId);
            receipt.setConfirmStatus(NodeReceiptConfirmStatusEnum.CONFIRMED);
            receipt.setConfirmUserId(currentUserId);
            receipt.setConfirmTime(confirmTime);
            receipt.setConfirmAttachmentInfo(attachmentInfo);
            receipt.pushUpdatedInfo(currentUserId);
            updateById(receipt);
        }

        // 6. 回写节点：累计已收款金额、实际完成时间、确认人，确认金额足额节点含税金额时节点置为完成状态（已结清），未足额保持待收 / 待付等中间态
        for (Long nodeId : nodeIds) {
            recalcNodeReceiptState(nodeId);
        }

        log.info("确认收款成功，收款单数量：{}，涉及节点数：{}", idList.size(), nodeIds.size());
        return CommonResponse.success(true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<Long> saveMarketReceipt(ReceiptNoticeSaveDTO saveDTO, Long currentUserId) {
        log.info("市场部登记收款，合同ID：{}，节点ID：{}，操作人：{}",
                saveDTO.getContractId(), saveDTO.getContractNodeId(), currentUserId);

        // 1. 合同与节点校验
        BigDecimal receiptAmount = ObjectUtil.defaultIfNull(saveDTO.getReceiptAmount(), BigDecimal.ZERO);

        if (saveDTO.isAdd()) {
            RContractsSubjectNodes node = validContractNode(saveDTO.getContractId(), saveDTO.getContractNodeId());
            // 2. 新增：累计金额校验
            checkAmountLimit(node, receiptAmount, null);

            // 3. 落库：市场部登记即已确认
            BContractNodeReceipt receipt = new BContractNodeReceipt()
                    .setProjectId(resolveProjectId(node))
                    .setContractId(node.getContractId())
                    .setContractSubjectId(node.getContractSubjectId())
                    .setContractNodeId(node.getId())
                    .setSourceType(NodeReceiptSourceEnum.MARKET)
                    .setReceiptAmount(receiptAmount)
                    .setReceiptDate(saveDTO.getReceiptDate())
                    .setPayerUnit(saveDTO.getPayerUnit())
                    .setReceiptDescription(saveDTO.getReceiptDescription())
                    .setConfirmStatus(NodeReceiptConfirmStatusEnum.CONFIRMED)
                    .setConfirmUserId(currentUserId)
                    .setConfirmTime(LocalDateTime.now());
            receipt.setId(IdUtil.getSnowflakeNextId());
            receipt.pushCreatedInfo(currentUserId);
            save(receipt);

            // 4. 回写节点：登记即完成节点
            recalcNodeReceiptState(node.getId());

            log.info("市场部登记收款成功，收款单ID：{}，节点ID：{}", receipt.getId(), node.getId());
            return CommonResponse.success(receipt.getId());
        }

        // 修改：仅允许修改市场部登记来源的收款单
        BContractNodeReceipt cache = getById(saveDTO.getId());
        if (ObjectUtil.isNull(cache) || DeleteFlagEnum.REMOVE.equals(cache.getDelFlag())) {
            throw new InvalidParamException("到款通知单不存在");
        }
        if (!NodeReceiptSourceEnum.MARKET.equals(cache.getSourceType())) {
            throw new InvalidParamException("该收款单不是到款通知单，不支持修改");
        }
        // 以单据自身的合同/节点为准重新校验
        RContractsSubjectNodes cacheNode = validContractNode(cache.getContractId(), cache.getContractNodeId());
        checkAmountLimit(cacheNode, receiptAmount, cache.getId());

        cache.setReceiptAmount(receiptAmount);
        cache.setReceiptDate(saveDTO.getReceiptDate());
        cache.setPayerUnit(saveDTO.getPayerUnit());
        cache.setReceiptDescription(saveDTO.getReceiptDescription());
        cache.pushUpdatedInfo(currentUserId);
        updateById(cache);

        // 回写节点：金额变化后重新累计
        recalcNodeReceiptState(cacheNode.getId());

        log.info("修改到款通知单成功，收款单ID：{}，节点ID：{}", cache.getId(), cacheNode.getId());
        return CommonResponse.success(cache.getId());
    }

    @Override
    public List<ContractNodeReceiptPendingVO> listPendingReceipts(Long contractNodeId) {
        // 1. 参数校验
        //    说明：待确认单据为只读列表，不做管理员限制（真正的写操作 confirmReceipt 有限制），
        //    避免前端「管理人员判定」与后端 adminSystemSet 口径不一致时按钮可见却查不到数据
        if (ObjectUtil.isNull(contractNodeId)) {
            throw new InvalidParamException("合同节点不能为空");
        }

        // 2. 节点校验
        RContractsSubjectNodes node = contractsSubjectNodesService.getById(contractNodeId);
        if (ObjectUtil.isNull(node) || DeleteFlagEnum.REMOVE.equals(node.getDelFlag())) {
            throw new InvalidParamException("合同节点不存在");
        }

        // 3. 待确认收款单查询（按发起时间倒序）
        List<BContractNodeReceipt> receiptList = lambdaQuery()
                .eq(BContractNodeReceipt::getContractNodeId, contractNodeId)
                .eq(BContractNodeReceipt::getConfirmStatus, NodeReceiptConfirmStatusEnum.PENDING_CONFIRM)
                .eq(BContractNodeReceipt::getDelFlag, DeleteFlagEnum.NORMAL)
                .orderByDesc(BContractNodeReceipt::getCreatedAt)
                .list();
        if (CollectionUtil.isEmpty(receiptList)) {
            return new ArrayList<>();
        }

        // 4. 发起人姓名回填（失败不影响主流程）
        Map<Long, UserBasicInfoVo> userMap = getUserBasicInfoMap();
        List<ContractNodeReceiptPendingVO> result = new ArrayList<>();
        for (BContractNodeReceipt item : receiptList) {
            ContractNodeReceiptPendingVO vo = new ContractNodeReceiptPendingVO();
            vo.setReceiptId(item.getId());
            vo.setReceiptAmount(item.getReceiptAmount());
            vo.setReceiptDate(item.getReceiptDate());
            vo.setPayerUnit(item.getPayerUnit());
            vo.setReceiptDescription(item.getReceiptDescription());
            vo.setSourceType(ObjectUtil.isNull(item.getSourceType()) ? null : item.getSourceType().getValue());
            vo.setInitiateTime(item.getCreatedAt());
            vo.setAttachments(JacksonUtil.jsonToList(item.getInitiateAttachmentInfo(), ProofFileDTO.class));
            UserBasicInfoVo user = ObjectUtil.isNull(item.getCreatedBy()) ? null : userMap.get(item.getCreatedBy());
            vo.setInitiateUserName(ObjectUtil.isNull(user) ? null : user.getNickname());
            result.add(vo);
        }
        log.info("查询待确认收款单完成，合同节点ID：{}，待确认单据数：{}", contractNodeId, result.size());
        return result;
    }

    /**
     * 分页查询节点收款明细
     * <p>一行 = 一张收款单（含待确认与已确认），带出所属项目 / 合同 / 标的 / 节点信息；
     * 数据范围与节点分页一致：管理人员查全部，普通用户仅查本人负责项目的收款单。</p>
     *
     * @param query 查询条件（含分页参数）
     * @return 收款明细分页结果
     */
    @Override
    public Page<ContractNodeReceiptPageVO> listReceiptPage(ContractNodeReceiptPageQueryDTO query) {
        Long loginId = SpaceFusionStpUtil.getLoginId();
        // 数据范围：管理人员查全部；普通用户仅可查本人作为项目负责人的项目下的收款单
        boolean manager = !SpaceFusionStpUtil.isCommonUser();
        query.setProjectLeaderId(manager ? null : loginId);
        log.info("分页查询节点收款明细，登录人：{}，管理人员：{}", loginId, manager);

        Page<ContractNodeReceiptPageVO> page = baseMapper.listReceiptPage(query);
        if (Objects.isNull(page) || CollectionUtil.isEmpty(page.getRecords())) {
            return page;
        }

        // 枚举中文描述 + 人员姓名回填（人员信息获取失败不影响主流程）
        Map<Long, UserBasicInfoVo> userMap = getUserBasicInfoMap();
        page.getRecords().forEach(item -> {
            if (ObjectUtil.isNotNull(item.getSourceType())) {
                NodeReceiptSourceEnum source = NodeReceiptSourceEnum.fromValue(item.getSourceType());
                item.setSourceTypeDesc(ObjectUtil.isNull(source) ? null : source.getDesc());
            }
            if (ObjectUtil.isNotNull(item.getConfirmStatus())) {
                NodeReceiptConfirmStatusEnum status = NodeReceiptConfirmStatusEnum.fromValue(item.getConfirmStatus());
                item.setConfirmStatusDesc(ObjectUtil.isNull(status) ? null : status.getDesc());
            }
            if (ObjectUtil.isNotNull(item.getConfirmUserId())) {
                UserBasicInfoVo user = userMap.get(item.getConfirmUserId());
                if (ObjectUtil.isNotNull(user)) {
                    item.setConfirmUserName(user.getNickname());
                }
            }
            if (ObjectUtil.isNotNull(item.getCreatedBy())) {
                UserBasicInfoVo user = userMap.get(item.getCreatedBy());
                if (ObjectUtil.isNotNull(user)) {
                    item.setCreatedByName(user.getNickname());
                }
            }
        });
        return page;
    }

    /**
     * 获取全部用户基础信息（用户ID → 用户信息），失败返回空 Map，不影响主流程
     */
    private Map<Long, UserBasicInfoVo> getUserBasicInfoMap() {        try {
            CommonResponse<Map<Long, UserBasicInfoVo>> response = spaceFusionBasicFeignService.getBasicInfoAll();
            if (Objects.isNull(response) || Objects.isNull(response.getInfo())) {
                return Collections.emptyMap();
            }
            return response.getInfo();
        } catch (Exception e) {
            log.warn("获取用户信息失败，发起人姓名将为空：{}", e.getMessage());
            return Collections.emptyMap();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recalcNodeReceiptState(Long contractNodeId) {
        if (ObjectUtil.isNull(contractNodeId)) {
            return;
        }
        RContractsSubjectNodes node = contractsSubjectNodesService.getById(contractNodeId);
        if (ObjectUtil.isNull(node) || DeleteFlagEnum.REMOVE.equals(node.getDelFlag())) {
            return;
        }

        // 已确认的收款单（含市场部登记与负责人请款确认两类来源）
        List<BContractNodeReceipt> confirmedList = lambdaQuery()
                .eq(BContractNodeReceipt::getContractNodeId, contractNodeId)
                .eq(BContractNodeReceipt::getConfirmStatus, NodeReceiptConfirmStatusEnum.CONFIRMED)
                .eq(BContractNodeReceipt::getDelFlag, DeleteFlagEnum.NORMAL)
                .orderByAsc(BContractNodeReceipt::getReceiptDate)
                .list();

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<RContractsSubjectNodes.PaymentInfo> paymentInfoList = new ArrayList<>();
        LocalDate latestReceiptDate = null;
        Long latestConfirmUserId = null;
        for (BContractNodeReceipt item : confirmedList) {
            BigDecimal amount = ObjectUtil.defaultIfNull(item.getReceiptAmount(), BigDecimal.ZERO);
            totalAmount = totalAmount.add(amount);
            paymentInfoList.add(new RContractsSubjectNodes.PaymentInfo(amount, item.getReceiptDate()));
            latestReceiptDate = item.getReceiptDate();
            latestConfirmUserId = item.getConfirmUserId();
        }

        if (totalAmount.compareTo(BigDecimal.ZERO) > 0) {
            // 有已确认收款：回写收款结果并按「足额才结清」的口径重算节点状态
            // 说明：足额（已确认收款合计 >= 节点含税金额）才置 SETTLED（已结清），
            //      未足额时按状态机回退为「待收款 / 预收款」等中间态，
            //      避免出现「已收 49.5 / 节点 50 / 剩余 0.5 却显示已结清」的自相矛盾数据
            contractsSubjectNodesService.lambdaUpdate()
                    .eq(RContractsSubjectNodes::getId, contractNodeId)
                    .set(RContractsSubjectNodes::getTaxValidNodeAmount, totalAmount)
                    .set(RContractsSubjectNodes::getPaymentInfo, JacksonUtil.toJsonString(paymentInfoList))
                    .set(RContractsSubjectNodes::getPaymentDate, latestReceiptDate)
                    // 实际完成时间：节点未登记时以最近一笔收款日期补齐
                    .set(ObjectUtil.isNull(node.getActualCompletionDate()),
                            RContractsSubjectNodes::getActualCompletionDate, latestReceiptDate)
                    .set(ObjectUtil.isNull(node.getConfirmUserId()),
                            RContractsSubjectNodes::getConfirmUserId, latestConfirmUserId)
                    .update();
            // 重算节点状态：先置 INCOMPLETE 清除「已结清」终态标记，再由状态机按金额判定
            node.setTaxValidNodeAmount(totalAmount);
            node.setNodeStatus(ContractNodeStatusEnum.INCOMPLETE);
            BContracts contract = ObjectUtil.isNull(node.getContractId())
                    ? null : contractsService.getById(node.getContractId());
            if (ObjectUtil.isNotNull(contract)) {
                contractsSubjectNodesService.calculateNodeStatusInternal(node, contract.getContractNature());
            }
            contractsSubjectNodesService.lambdaUpdate()
                    .eq(RContractsSubjectNodes::getId, contractNodeId)
                    .set(RContractsSubjectNodes::getNodeStatus, node.getNodeStatus())
                    .update();
            return;
        }

        // 无已确认收款：清空收款结果，并按现有状态计算逻辑回退节点状态
        BContracts contract = ObjectUtil.isNull(node.getContractId())
                ? null : contractsService.getById(node.getContractId());
        node.setTaxValidNodeAmount(BigDecimal.ZERO);
        node.setNodeStatus(ContractNodeStatusEnum.INCOMPLETE);
        if (ObjectUtil.isNotNull(contract)) {
            contractsSubjectNodesService.calculateNodeStatusInternal(node, contract.getContractNature());
        }
        contractsSubjectNodesService.lambdaUpdate()
                .eq(RContractsSubjectNodes::getId, contractNodeId)
                .set(RContractsSubjectNodes::getTaxValidNodeAmount, BigDecimal.ZERO)
                .set(RContractsSubjectNodes::getPaymentInfo, ServiceUtil.EMPTY_ARRAY_JSON)
                .set(RContractsSubjectNodes::getPaymentDate, null)
                .set(RContractsSubjectNodes::getNodeStatus, node.getNodeStatus())
                .update();
    }

    /**
     * 合同与节点校验
     *
     * @param contractId      合同ID
     * @param contractNodeId  合同节点ID
     * @return 校验通过的合同节点
     */
    private RContractsSubjectNodes validContractNode(Long contractId, Long contractNodeId) {
        // 合同校验：节点收款仅允许登记「项目收款合同」
        BContracts contract = contractsService.getById(contractId);
        if (ObjectUtil.isNull(contract) || DeleteFlagEnum.REMOVE.equals(contract.getDelFlag())) {
            throw new InvalidParamException("合同不存在");
        }
        if (!ContractNatureEnum.RECEIVABLE.equals(contract.getContractNature())) {
            throw new InvalidParamException("节点收款仅支持【项目收款合同】，当前项目合同类型为："
                    + contract.getContractNature());
        }

        // 合同节点校验：节点必须存在且属于该合同
        RContractsSubjectNodes node = contractsSubjectNodesService.getById(contractNodeId);
        if (ObjectUtil.isNull(node) || DeleteFlagEnum.REMOVE.equals(node.getDelFlag())) {
            throw new InvalidParamException("合同节点不存在");
        }
        if (!Objects.equals(node.getContractId(), contract.getId())) {
            throw new InvalidParamException("合同节点与所选合同不匹配");
        }

        // 项目校验：项目已关闭时禁止登记收款实绩
        RContractsSubject subject = ObjectUtil.isNull(node.getContractSubjectId())
                ? null : contractsSubjectService.getById(node.getContractSubjectId());
        checkProjectClosed(subject);

        return node;
    }

    /**
     * 收款金额校验：同一节点累计收款（含待确认）不得超过节点含税金额
     *
     * @param node           合同节点
     * @param receiptAmount  本次收款金额
     * @param excludeId      需排除的单据ID（修改场景），可为 null
     */
    private void checkAmountLimit(RContractsSubjectNodes node, BigDecimal receiptAmount, Long excludeId) {
        BigDecimal accumulated = sumReceiptAmount(node.getId(), excludeId);
        BigDecimal nodeAmount = ObjectUtil.defaultIfNull(node.getTaxNodeAmount(), BigDecimal.ZERO);
        if (nodeAmount.compareTo(BigDecimal.ZERO) > 0
                && accumulated.add(receiptAmount).compareTo(nodeAmount) > 0) {
            throw new InvalidParamException("本次收款金额超出节点未收款金额，当前节点剩余可收款金额为："
                    + nodeAmount.subtract(accumulated).stripTrailingZeros().toPlainString() + " 万元");
        }
    }

    /**
     * 解析合同节点所属项目ID（由合同标的带出，用于收款单冗余存储，便于统计）
     *
     * @param node 合同节点
     * @return 项目ID；无标的或标的不存在时返回 null
     */
    private Long resolveProjectId(RContractsSubjectNodes node) {
        if (ObjectUtil.isNull(node) || ObjectUtil.isNull(node.getContractSubjectId())) {
            return null;
        }
        RContractsSubject subject = contractsSubjectService.getById(node.getContractSubjectId());
        return ObjectUtil.isNull(subject) ? null : subject.getProjectId();
    }

    /**
     * 校验所属项目是否已关闭
     *
     * @param subject 合同标的
     */
    private void checkProjectClosed(RContractsSubject subject) {
        if (ObjectUtil.isNull(subject) || ObjectUtil.isNull(subject.getProjectId())) {
            return;
        }
        BProjects project = projectsService.getById(subject.getProjectId());
        if (ObjectUtil.isNull(project) || DeleteFlagEnum.REMOVE.equals(project.getDelFlag())) {
            throw new InvalidParamException("所属项目不存在");
        }
        if (ProjectStatusEnum.CLOSED.equals(project.getProjectStatus())) {
            throw new InvalidParamException("所属项目已关闭，不支持登记收款");
        }
    }

    /**
     * 统计节点累计收款金额（含待确认收款单）
     *
     * @param contractNodeId 合同节点ID
     * @return 累计收款金额
     */
    @Override
    public BigDecimal sumNodeReceiptAmount(Long contractNodeId) {
        return sumReceiptAmount(contractNodeId, null);
    }

    /**
     * 统计节点累计收款金额（含待确认收款单）
     *
     * @param contractNodeId 合同节点ID
     * @param excludeId      需排除的单据ID（修改场景），可为 null
     * @return 累计收款金额
     */
    private BigDecimal sumReceiptAmount(Long contractNodeId, Long excludeId) {
        List<BContractNodeReceipt> receiptList = lambdaQuery()
                .eq(BContractNodeReceipt::getContractNodeId, contractNodeId)
                .eq(BContractNodeReceipt::getDelFlag, DeleteFlagEnum.NORMAL)
                .ne(ObjectUtil.isNotNull(excludeId), BContractNodeReceipt::getId, excludeId)
                .list();
        return receiptList.stream()
                .map(item -> ObjectUtil.defaultIfNull(item.getReceiptAmount(), BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * 附件规整：过滤无效项（无 fileUrl 视为未上传）
     *
     * @param attachments 附件列表
     * @return 有效附件列表
     */
    private List<ProofFileDTO> normalizeAttachments(List<ProofFileDTO> attachments) {
        if (CollectionUtil.isEmpty(attachments)) {
            return new ArrayList<>();
        }
        return attachments.stream()
                .filter(Objects::nonNull)
                .filter(item -> ObjectUtil.isNotEmpty(item.getFileUrl()))
                .collect(Collectors.toList());
    }
}
