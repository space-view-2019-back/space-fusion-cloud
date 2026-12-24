package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BAppropriationRequestMapper;
import com.sf.biz.model.dto.contract.AppropriationRequestSaveDTO;
import com.sf.biz.model.dto.contract.ContractNodePaymentBatchConfirmDTO;
import com.sf.biz.model.dto.contract.ContractNodePaymentConfirmDTO;
import com.sf.biz.model.dto.contract.ContractNodePaymentInitiateDTO;
import com.sf.biz.model.dto.contract.ContractNodePaymentPageQueryDTO;
import com.sf.biz.model.dto.contract.ProofFileDTO;
import com.sf.biz.model.entity.BAppropriationRequest;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.entity.RContractsSubject;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.enums.ContractNodeStatusEnum;
import com.sf.biz.model.enums.NodePaymentConfirmStatusEnum;
import com.sf.biz.model.enums.NodePaymentSourceEnum;
import com.sf.biz.model.enums.ProjectStatusEnum;
import com.sf.biz.model.vo.contract.ContractNodePaymentPageVO;
import com.sf.biz.model.vo.contract.ContractNodePaymentPendingVO;
import com.sf.biz.service.IBContractsService;
import com.sf.biz.service.IBProjectsService;
import com.sf.biz.service.IContractNodePaymentService;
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
 * 节点付款单 服务实现类（付款侧统一付款单据）
 * </p>
 * <p>
 * 两个入口共用同一张表 {@code b_appropriation_request}，结果一致（已确认且金额足额后节点置为完成状态）：
 * </p>
 * <ul>
 *     <li>登记即已确认（原「合同经费拨款请示」）：登记后节点随即完成</li>
 *     <li>负责人发起付款（上传付款凭证）→ 管理人员确认（上传确认凭证）：确认后节点随即完成</li>
 * </ul>
 *
 * @since 2026-12-21
 */
@Slf4j
@Service
public class BContractNodePaymentServiceImpl extends ServiceImpl<BAppropriationRequestMapper, BAppropriationRequest>
        implements IContractNodePaymentService {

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
    public CommonResponse<Long> initiatePayment(ContractNodePaymentInitiateDTO initiateDTO, Long currentUserId) {
        log.info("发起节点付款，合同ID：{}，节点ID：{}，操作人：{}",
                initiateDTO.getContractId(), initiateDTO.getContractNodeId(), currentUserId);

        // 1. 合同与节点校验
        RContractsSubjectNodes node = validContractNode(initiateDTO.getContractId(), initiateDTO.getContractNodeId());

        // 2. 付款凭证校验：负责人发起付款必须上传附件
        List<ProofFileDTO> attachments = normalizeAttachments(initiateDTO.getAttachments());
        if (CollectionUtil.isEmpty(attachments)) {
            throw new InvalidParamException("发起付款必须上传付款凭证");
        }

        // 3. 付款金额校验：同一节点累计付款（含待确认）不得超过节点含税金额
        BigDecimal paymentAmount = ObjectUtil.defaultIfNull(initiateDTO.getPaymentAmount(), BigDecimal.ZERO);
        checkAmountLimit(node, paymentAmount, null);

        // 4. 落库：生成待确认的节点付款单
        BAppropriationRequest payment = new BAppropriationRequest()
                .setProjectId(resolveProjectId(node))
                .setContractId(node.getContractId())
                .setContractSubjectId(node.getContractSubjectId())
                .setContractNodeId(node.getId())
                .setAppropriationAmount(paymentAmount)
                .setPaymentDate(initiateDTO.getPaymentDate())
                .setPayeeUnit(initiateDTO.getPayeeUnit())
                .setInvoiceType(initiateDTO.getInvoiceType())
                .setTaxRate(initiateDTO.getTaxRate())
                .setAppropriationDescription(initiateDTO.getPaymentDescription())
                .setSourceType(NodePaymentSourceEnum.LEADER_REQUEST)
                .setConfirmStatus(NodePaymentConfirmStatusEnum.PENDING_CONFIRM)
                .setInitiateAttachmentInfo(JacksonUtil.toJsonString(attachments));
        payment.setId(IdUtil.getSnowflakeNextId());
        payment.pushCreatedInfo(currentUserId);
        save(payment);

        log.info("发起节点付款成功，付款单ID：{}，节点ID：{}", payment.getId(), node.getId());
        return CommonResponse.success(payment.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<Boolean> confirmPayment(ContractNodePaymentConfirmDTO confirmDTO, Long currentUserId) {
        log.info("确认付款，付款单ID：{}，操作人：{}", confirmDTO.getPaymentId(), currentUserId);
        return confirmPayments(Collections.singletonList(confirmDTO.getPaymentId()),
                confirmDTO.getConfirmAttachments(), currentUserId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<Boolean> confirmPaymentBatch(ContractNodePaymentBatchConfirmDTO batchConfirmDTO, Long currentUserId) {
        log.info("批量确认付款，付款单数量：{}，操作人：{}",
                ObjectUtil.isNull(batchConfirmDTO.getPaymentIds()) ? 0 : batchConfirmDTO.getPaymentIds().size(), currentUserId);
        return confirmPayments(batchConfirmDTO.getPaymentIds(), batchConfirmDTO.getConfirmAttachments(), currentUserId);
    }

    /**
     * 确认付款核心逻辑（单条与批量共用）
     * <p>多条付款单共用同一份确认凭证；逐单校验存在性与待确认状态、合同与节点合法性，
     * 全部校验通过后再统一落库，并按节点（去重）重算累计已付款金额与节点状态。</p>
     *
     * @param paymentIds         付款单ID列表
     * @param confirmAttachments 确认附件（本批共用）
     * @param currentUserId      当前操作人
     * @return 是否确认成功
     */
    private CommonResponse<Boolean> confirmPayments(List<Long> paymentIds, List<ProofFileDTO> confirmAttachments,
                                                      Long currentUserId) {
        // 0. 权限校验：仅管理人员（超管 / 本模块管理员）可确认付款
        if (SpaceFusionStpUtil.isCommonUser()) {
            throw new InvalidParamException("仅管理人员可确认付款");
        }

        // 1. 付款单ID规整：过滤空值并去重
        List<Long> idList = ObjectUtil.isNull(paymentIds) ? Collections.emptyList() : paymentIds.stream()
                .filter(ObjectUtil::isNotNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollectionUtil.isEmpty(idList)) {
            throw new InvalidParamException("付款单不能为空");
        }

        // 2. 付款单校验：必须存在且处于待确认状态
        Map<Long, BAppropriationRequest> paymentMap = listByIds(idList).stream()
                .collect(Collectors.toMap(BAppropriationRequest::getId, item -> item, (a, b) -> a));
        for (Long paymentId : idList) {
            BAppropriationRequest payment = paymentMap.get(paymentId);
            if (ObjectUtil.isNull(payment) || DeleteFlagEnum.REMOVE.equals(payment.getDelFlag())) {
                throw new InvalidParamException("节点付款单不存在");
            }
            if (!NodePaymentConfirmStatusEnum.PENDING_CONFIRM.equals(payment.getConfirmStatus())) {
                throw new InvalidParamException("该节点付款单已确认，请勿重复确认");
            }
        }

        // 3. 合同与节点校验（逐单校验，保证与单条确认口径一致）
        Set<Long> nodeIds = new LinkedHashSet<>();
        for (Long paymentId : idList) {
            BAppropriationRequest payment = paymentMap.get(paymentId);
            RContractsSubjectNodes node = validContractNode(payment.getContractId(), payment.getContractNodeId());
            nodeIds.add(node.getId());
        }

        // 4. 确认附件校验：确认付款必须上传附件（本批共用同一份）
        List<ProofFileDTO> attachments = normalizeAttachments(confirmAttachments);
        if (CollectionUtil.isEmpty(attachments)) {
            throw new InvalidParamException("确认付款必须上传附件");
        }

        // 5. 付款单置为已确认
        String attachmentInfo = JacksonUtil.toJsonString(attachments);
        LocalDateTime confirmTime = LocalDateTime.now();
        for (Long paymentId : idList) {
            BAppropriationRequest payment = paymentMap.get(paymentId);
            payment.setConfirmStatus(NodePaymentConfirmStatusEnum.CONFIRMED);
            payment.setConfirmUserId(currentUserId);
            payment.setConfirmTime(confirmTime);
            payment.setConfirmAttachmentInfo(attachmentInfo);
            payment.pushUpdatedInfo(currentUserId);
            updateById(payment);
        }

        // 6. 回写节点：累计已付款金额、实际完成时间、确认人，确认金额足额节点含税金额时节点置为完成状态（已结清），未足额保持待收 / 待付等中间态
        for (Long nodeId : nodeIds) {
            recalcNodePaymentState(nodeId);
        }

        log.info("确认付款成功，付款单数量：{}，涉及节点数：{}", idList.size(), nodeIds.size());
        return CommonResponse.success(true);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<Long> saveRegisteredPayment(AppropriationRequestSaveDTO saveDTO, Long currentUserId) {
        log.info("登记付款，合同ID：{}，节点ID：{}，操作人：{}",
                saveDTO.getContractId(), saveDTO.getContractNodeId(), currentUserId);

        // 1. 合同与节点校验
        RContractsSubjectNodes node = validContractNode(saveDTO.getContractId(), saveDTO.getContractNodeId());

        // 2. 付款金额校验：同一节点累计付款（含待确认）不得超过节点含税金额
        BigDecimal paymentAmount = ObjectUtil.defaultIfNull(saveDTO.getAppropriationAmount(), BigDecimal.ZERO);
        checkAmountLimit(node, paymentAmount, saveDTO.getId());

        // 3. 关联冗余字段：所属项目、合同标的
        RContractsSubject subject = ObjectUtil.isNull(node.getContractSubjectId())
                ? null : contractsSubjectService.getById(node.getContractSubjectId());
        BContracts contract = contractsService.getById(node.getContractId());

        // 4. 落库：登记即已确认
        BAppropriationRequest payment = new BAppropriationRequest()
                .setProjectId(ObjectUtil.isNull(subject) ? null : subject.getProjectId())
                .setContractId(node.getContractId())
                .setContractSubjectId(node.getContractSubjectId())
                .setContractNodeId(node.getId())
                .setAppropriationAmount(paymentAmount)
                .setPaymentDate(ObjectUtil.isNull(saveDTO.getPaymentDate()) ? LocalDate.now() : saveDTO.getPaymentDate())
                .setPayeeUnit(resolvePayeeUnit(saveDTO.getPayeeUnit(), contract))
                .setInvoiceType(saveDTO.getInvoiceType())
                .setTaxRate(saveDTO.getTaxRate())
                .setAppropriationDescription(saveDTO.getAppropriationDescription())
                .setSourceType(NodePaymentSourceEnum.MARKET)
                .setConfirmStatus(NodePaymentConfirmStatusEnum.CONFIRMED)
                .setConfirmUserId(currentUserId)
                .setConfirmTime(LocalDateTime.now());

        if (saveDTO.isAdd()) {
            payment.setId(IdUtil.getSnowflakeNextId());
            payment.pushCreatedInfo(currentUserId);
            save(payment);
        } else {
            // 修改：仅允许修改「登记即已确认」来源的付款单
            BAppropriationRequest cache = getById(saveDTO.getId());
            if (ObjectUtil.isNull(cache) || DeleteFlagEnum.REMOVE.equals(cache.getDelFlag())) {
                throw new InvalidParamException("合同经费拨款请示不存在");
            }
            if (!NodePaymentSourceEnum.MARKET.equals(cache.getSourceType())) {
                throw new InvalidParamException("该付款单不是登记即已确认来源，不支持修改");
            }
            payment.setId(cache.getId());
            payment.setCreatedAt(cache.getCreatedAt());
            payment.setCreatedBy(cache.getCreatedBy());
            payment.pushUpdatedInfo(currentUserId);
            updateById(payment);
        }

        // 5. 回写节点：登记即完成节点
        recalcNodePaymentState(node.getId());

        log.info("登记付款成功，付款单ID：{}，节点ID：{}", payment.getId(), node.getId());
        return CommonResponse.success(payment.getId());
    }

    @Override
    public List<ContractNodePaymentPendingVO> listPendingPayments(Long contractNodeId) {
        // 1. 参数校验
        //    说明：待确认单据为只读列表，不做管理员限制（真正的写操作 confirmPayment 有限制），
        //    避免前端「管理人员判定」与后端 adminSystemSet 口径不一致时按钮可见却查不到数据
        if (ObjectUtil.isNull(contractNodeId)) {
            throw new InvalidParamException("合同节点不能为空");
        }

        // 2. 节点校验
        RContractsSubjectNodes node = contractsSubjectNodesService.getById(contractNodeId);
        if (ObjectUtil.isNull(node) || DeleteFlagEnum.REMOVE.equals(node.getDelFlag())) {
            throw new InvalidParamException("合同节点不存在");
        }

        // 3. 待确认付款单查询（按发起时间倒序）
        List<BAppropriationRequest> paymentList = lambdaQuery()
                .eq(BAppropriationRequest::getContractNodeId, contractNodeId)
                .eq(BAppropriationRequest::getConfirmStatus, NodePaymentConfirmStatusEnum.PENDING_CONFIRM)
                .eq(BAppropriationRequest::getDelFlag, DeleteFlagEnum.NORMAL)
                .orderByDesc(BAppropriationRequest::getCreatedAt)
                .list();
        if (CollectionUtil.isEmpty(paymentList)) {
            return new ArrayList<>();
        }

        // 4. 发起人姓名回填（失败不影响主流程）
        Map<Long, UserBasicInfoVo> userMap = getUserBasicInfoMap();
        List<ContractNodePaymentPendingVO> result = new ArrayList<>();
        for (BAppropriationRequest item : paymentList) {
            ContractNodePaymentPendingVO vo = new ContractNodePaymentPendingVO();
            vo.setPaymentId(item.getId());
            vo.setPaymentAmount(item.getAppropriationAmount());
            vo.setPaymentDate(item.getPaymentDate());
            vo.setPayeeUnit(item.getPayeeUnit());
            vo.setInvoiceType(item.getInvoiceType());
            vo.setTaxRate(item.getTaxRate());
            vo.setPaymentDescription(item.getAppropriationDescription());
            vo.setSourceType(ObjectUtil.isNull(item.getSourceType()) ? null : item.getSourceType().getValue());
            vo.setInitiateTime(item.getCreatedAt());
            vo.setAttachments(JacksonUtil.jsonToList(item.getInitiateAttachmentInfo(), ProofFileDTO.class));
            UserBasicInfoVo user = ObjectUtil.isNull(item.getCreatedBy()) ? null : userMap.get(item.getCreatedBy());
            vo.setInitiateUserName(ObjectUtil.isNull(user) ? null : user.getNickname());
            result.add(vo);
        }
        log.info("查询待确认付款单完成，合同节点ID：{}，待确认单据数：{}", contractNodeId, result.size());
        return result;
    }

    @Override
    public Page<ContractNodePaymentPageVO> listPaymentPage(ContractNodePaymentPageQueryDTO query) {
        Long loginId = SpaceFusionStpUtil.getLoginId();
        // 数据范围：管理人员查全部；普通用户仅可查本人作为项目负责人的项目下的付款单
        boolean manager = !SpaceFusionStpUtil.isCommonUser();
        query.setProjectLeaderId(manager ? null : loginId);
        log.info("分页查询节点付款明细，登录人：{}，管理人员：{}", loginId, manager);

        Page<ContractNodePaymentPageVO> page = baseMapper.listPaymentPage(query);
        if (Objects.isNull(page) || CollectionUtil.isEmpty(page.getRecords())) {
            return page;
        }

        // 枚举中文描述 + 人员姓名回填（人员信息获取失败不影响主流程）
        Map<Long, UserBasicInfoVo> userMap = getUserBasicInfoMap();
        page.getRecords().forEach(item -> {
            if (ObjectUtil.isNotNull(item.getSourceType())) {
                NodePaymentSourceEnum source = NodePaymentSourceEnum.fromValue(item.getSourceType());
                item.setSourceTypeDesc(ObjectUtil.isNull(source) ? null : source.getDesc());
            }
            if (ObjectUtil.isNotNull(item.getConfirmStatus())) {
                NodePaymentConfirmStatusEnum status = NodePaymentConfirmStatusEnum.fromValue(item.getConfirmStatus());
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
    private Map<Long, UserBasicInfoVo> getUserBasicInfoMap() {
        try {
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
    public void recalcNodePaymentState(Long contractNodeId) {
        if (ObjectUtil.isNull(contractNodeId)) {
            return;
        }
        RContractsSubjectNodes node = contractsSubjectNodesService.getById(contractNodeId);
        if (ObjectUtil.isNull(node) || DeleteFlagEnum.REMOVE.equals(node.getDelFlag())) {
            return;
        }

        // 已确认的付款单（含登记即已确认与负责人发起确认两类来源）
        List<BAppropriationRequest> confirmedList = lambdaQuery()
                .eq(BAppropriationRequest::getContractNodeId, contractNodeId)
                .eq(BAppropriationRequest::getConfirmStatus, NodePaymentConfirmStatusEnum.CONFIRMED)
                .eq(BAppropriationRequest::getDelFlag, DeleteFlagEnum.NORMAL)
                .orderByAsc(BAppropriationRequest::getPaymentDate)
                .list();

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<RContractsSubjectNodes.PaymentInfo> paymentInfoList = new ArrayList<>();
        LocalDate latestPaymentDate = null;
        Long latestConfirmUserId = null;
        for (BAppropriationRequest item : confirmedList) {
            BigDecimal amount = ObjectUtil.defaultIfNull(item.getAppropriationAmount(), BigDecimal.ZERO);
            totalAmount = totalAmount.add(amount);
            // 收 / 支明细逐笔记录（金额无条件的，日期缺失时以 null 占位），
            // 保证前端按 paymentInfos 汇总的金额与节点累计已付款金额一致
            paymentInfoList.add(new RContractsSubjectNodes.PaymentInfo(amount, item.getPaymentDate()));
            if (ObjectUtil.isNotNull(item.getPaymentDate())) {
                latestPaymentDate = item.getPaymentDate();
            }
            latestConfirmUserId = item.getConfirmUserId();
        }

        if (totalAmount.compareTo(BigDecimal.ZERO) > 0) {
            // 有已确认付款：回写付款结果并按「足额才结清」的口径重算节点状态
            // 说明：足额（已确认付款合计 >= 节点含税金额）才置 SETTLED（已结清），
            //      未足额时按状态机回退为「待付款 / 预付款」等中间态，
            //      避免出现「已付 49.5 / 节点 50 / 剩余 0.5 却显示已结清」的自相矛盾数据
            contractsSubjectNodesService.lambdaUpdate()
                    .eq(RContractsSubjectNodes::getId, contractNodeId)
                    .set(RContractsSubjectNodes::getTaxValidNodeAmount, totalAmount)
                    .set(RContractsSubjectNodes::getPaymentInfo, JacksonUtil.toJsonString(paymentInfoList))
                    .set(RContractsSubjectNodes::getPaymentDate, latestPaymentDate)
                    // 实际完成时间：节点未登记时以最近一笔付款日期补齐
                    .set(ObjectUtil.isNull(node.getActualCompletionDate()),
                            RContractsSubjectNodes::getActualCompletionDate, latestPaymentDate)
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

        // 无已确认付款：清空付款结果，并按现有状态计算逻辑回退节点状态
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
     * @param contractNodeId 合同节点ID
     * @return 校验通过的合同节点
     */
    private RContractsSubjectNodes validContractNode(Long contractId, Long contractNodeId) {
        // 合同校验：节点付款仅允许登记「项目付款合同」
        BContracts contract = contractsService.getById(contractId);
        if (ObjectUtil.isNull(contract) || DeleteFlagEnum.REMOVE.equals(contract.getDelFlag())) {
            throw new InvalidParamException("合同不存在");
        }
        if (!ContractNatureEnum.EXPENDITURE.equals(contract.getContractNature())) {
            throw new InvalidParamException("节点付款仅支持【项目付款合同】，当前项目合同类型为："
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

        // 项目校验：项目已关闭时禁止登记付款实绩
        RContractsSubject subject = ObjectUtil.isNull(node.getContractSubjectId())
                ? null : contractsSubjectService.getById(node.getContractSubjectId());
        checkProjectClosed(subject);

        return node;
    }

    /**
     * 付款金额校验：同一节点累计付款（含待确认）不得超过节点含税金额
     *
     * @param node          合同节点
     * @param paymentAmount 本次付款金额
     * @param excludeId     需排除的单据ID（修改场景），可为 null
     */
    private void checkAmountLimit(RContractsSubjectNodes node, BigDecimal paymentAmount, Long excludeId) {
        BigDecimal accumulated = sumPaymentAmount(node.getId(), excludeId);
        BigDecimal nodeAmount = ObjectUtil.defaultIfNull(node.getTaxNodeAmount(), BigDecimal.ZERO);
        if (nodeAmount.compareTo(BigDecimal.ZERO) > 0
                && accumulated.add(paymentAmount).compareTo(nodeAmount) > 0) {
            throw new InvalidParamException("本次付款金额超出节点未付款金额，当前节点剩余可付款金额为："
                    + nodeAmount.subtract(accumulated).stripTrailingZeros().toPlainString() + " 万元");
        }
    }

    /**
     * 解析合同节点所属项目ID（由合同标的带出，用于付款单冗余存储，便于统计）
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
     * 收款单位默认值：未填写时带出合同对方单位
     *
     * @param payeeUnit 传入的收款单位
     * @param contract  合同
     * @return 收款单位
     */
    private String resolvePayeeUnit(String payeeUnit, BContracts contract) {
        if (ObjectUtil.isNotEmpty(payeeUnit)) {
            return payeeUnit;
        }
        return ObjectUtil.isNull(contract) ? null : contract.getCounterpartyUnit();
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
            throw new InvalidParamException("所属项目已关闭，不支持登记付款");
        }
    }

    @Override
    public BigDecimal sumNodePaymentAmount(Long contractNodeId) {
        return sumPaymentAmount(contractNodeId, null);
    }

    /**
     * 统计节点累计付款金额（含待确认付款单）
     *
     * @param contractNodeId 合同节点ID
     * @param excludeId      需排除的单据ID（修改场景），可为 null
     * @return 累计付款金额
     */
    private BigDecimal sumPaymentAmount(Long contractNodeId, Long excludeId) {
        List<BAppropriationRequest> paymentList = lambdaQuery()
                .eq(BAppropriationRequest::getContractNodeId, contractNodeId)
                .eq(BAppropriationRequest::getDelFlag, DeleteFlagEnum.NORMAL)
                .ne(ObjectUtil.isNotNull(excludeId), BAppropriationRequest::getId, excludeId)
                .list();
        return paymentList.stream()
                .map(item -> ObjectUtil.defaultIfNull(item.getAppropriationAmount(), BigDecimal.ZERO))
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
