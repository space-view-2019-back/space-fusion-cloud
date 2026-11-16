package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.constant.SfBizDictGlobalConstant;
import com.sf.biz.dao.mapper.BAppropriationRequestMapper;
import com.sf.biz.dao.mapper.RContractSubjectNodesMapper;
import com.sf.biz.model.dto.contract.ContractNodeFundsResultDTO;
import com.sf.biz.model.dto.contract.ContractNodeJoinDingDTO;
import com.sf.biz.model.dto.contract.ContractNodeReceiveInvoiceDTO;
import com.sf.biz.model.entity.BAppropriationRequest;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.entity.BDingProcessInstances;
import com.sf.biz.model.entity.RContractsSubjectNodes;
import com.sf.biz.model.entity.RDingProcess;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.enums.ContractNodeStatusEnum;
import com.sf.biz.service.*;
import com.sf.biz.util.CalcUtil;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.utils.JacksonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 合同节点信息表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-09-17
 */
@Service
public class RContractsSubjectNodesServiceImpl extends ServiceImpl<RContractSubjectNodesMapper, RContractsSubjectNodes> implements IRContractsSubjectNodesService {

    @Autowired
    private IBContractsService contractsService;

    @Autowired
    private IBDingProcessInstancesService dingProcessInstancesService;

    @Autowired
    private IRDingProcessService dingProcessService;

    @Autowired
    private IDCustomDictService customDictService;

    @Autowired
    private BAppropriationRequestMapper appropriationRequestMapper;

    @Override
    public CommonResponse<Boolean> nodeJoinDing(ContractNodeJoinDingDTO contractNodeJoinDingDTO) {
        RContractsSubjectNodes contractNodes = getById(contractNodeJoinDingDTO.getContractNodeID());
        if (ObjectUtil.isNull(contractNodes)) {
            return CommonResponse.error("contractNodeID");
        }
        Map<String,String> processCodeMap = JacksonUtil.jsonToMap(customDictService.getValue(SfBizDictGlobalConstant.DING_PROCESS_CRAWL_JOB), String.class,String.class);

        String processCode = processCodeMap.get(contractNodeJoinDingDTO.getProcessType());
        dingProcessService.save(new RDingProcess(contractNodes.getId(),contractNodeJoinDingDTO.getDingProcessInstanceId(),processCode));
        contractNodes.dingCountCalc(contractNodeJoinDingDTO.getProcessType(),Boolean.TRUE);
        dingProcessInstancesService.calcContractNodeData(contractNodeJoinDingDTO.getProcessType(),contractNodes);

        updateById(contractNodes);
        return CommonResponse.success(true);
    }

    @Override
    public CommonResponse<Boolean> cancelJoinDing(ContractNodeJoinDingDTO contractNodeJoinDingDTO) {
        RContractsSubjectNodes contractNodes = getById(contractNodeJoinDingDTO.getContractNodeID());
        if (ObjectUtil.isNull(contractNodes)) {
            return CommonResponse.error("contractNodeID");
        }
        Map<String,String> processCodeMap = JacksonUtil.jsonToMap(customDictService.getValue(SfBizDictGlobalConstant.DING_PROCESS_CRAWL_JOB), String.class,String.class);

        //取消
        dingProcessService.lambdaUpdate()
                .eq(RDingProcess::getDingInstancesId,contractNodeJoinDingDTO.getDingProcessInstanceId())
                .eq(RDingProcess::getDataId,contractNodeJoinDingDTO.getContractNodeID())
                .eq(RDingProcess::getProcessCode,processCodeMap.get(contractNodeJoinDingDTO.getProcessType()))
                .remove();

        contractNodes.dingCountCalc(contractNodeJoinDingDTO.getProcessType(),Boolean.FALSE);
        dingProcessInstancesService.calcContractNodeData(contractNodeJoinDingDTO.getProcessType(),contractNodes);
        updateById(contractNodes);
        return CommonResponse.success(true);
    }

    @Override
    public CommonResponse<Boolean> receiveInvoice(ContractNodeReceiveInvoiceDTO contractNodeReceiveInvoiceDTO) {
        RContractsSubjectNodes contractNodes = getById(contractNodeReceiveInvoiceDTO.getNodeId());
        if (ObjectUtil.isNull(contractNodes)) {
            return CommonResponse.error("nodeId");
        }
        BContracts contracts = contractsService.getById(contractNodes.getContractId());
        //必须是支出
        if (ContractNatureEnum.RECEIVABLE.equals(contracts.getContractNature())) {
            return CommonResponse.error("必须是收款，才可以标记收到足额发票..");
        }
        contractNodes.setCompleteNodeInvoice(contractNodeReceiveInvoiceDTO.isReceiveInvoice());
        calculateNodeStatusInternal(contractNodes,contracts);
        updateById(contractNodes);
        return CommonResponse.success(true);
    }

    @Override
    public CommonResponse<Boolean> fundsResult(ContractNodeFundsResultDTO contractNodeFundsResultDTO) {
        RContractsSubjectNodes contractNodes = getById(contractNodeFundsResultDTO.getNodeId());
        if (ObjectUtil.isNull(contractNodes)) {
            return CommonResponse.error("nodeId");
        }
        BContracts contracts = contractsService.getById(contractNodes.getContractId());
        //必须是支出
        if (ContractNatureEnum.RECEIVABLE.equals(contracts.getContractNature())) {
            return CommonResponse.error("必须是支出，才可以手动填写..");
        }
        // 校验：该节点已登记【合同经费拨款请示】单据
        // TODO 后续拨款请示接入审批流程后，此处需改为校验单据审批状态为「已通过」，而不是仅判断单据存在
        Long appropriationCount = appropriationRequestMapper.selectCount(
                Wrappers.<BAppropriationRequest>lambdaQuery()
                        .eq(BAppropriationRequest::getContractNodeId, contractNodes.getId())
                        .eq(BAppropriationRequest::getDelFlag, DeleteFlagEnum.NORMAL));
        if (ObjectUtil.isNull(appropriationCount) || appropriationCount < 1) {
            return CommonResponse.error("未登记【合同经费拨款请示】..");
        }
        lambdaUpdate()
                .eq(RContractsSubjectNodes::getId,contractNodes.getId())
                .set(RContractsSubjectNodes::getTaxValidNodeAmount,contractNodeFundsResultDTO.getTaxValidNodeAmount())
                .set(RContractsSubjectNodes::getPaymentInfo,JacksonUtil.toJsonString(List.of(new RContractsSubjectNodes.PaymentInfo(contractNodeFundsResultDTO.getTaxValidNodeAmount(),contractNodeFundsResultDTO.getPaymentDate()))))
                .set(RContractsSubjectNodes::getPaymentDate,contractNodeFundsResultDTO.getPaymentDate())
                .update();

        return CommonResponse.success(true);
    }

    /**
     * 内部节点状态计算方法
     * @param node 节点信息
     * @param contract 合同信息
     * @return 节点状态计算结果
     */
    @Override
    public void calculateNodeStatusInternal(RContractsSubjectNodes node, BContracts contract) {
        calculateNodeStatusInternal(node, contract.getContractNature());
    }

    @Override
    public void calculateNodeStatusInternal(RContractsSubjectNodes node, ContractNatureEnum contractNature) {
        ContractNodeStatusEnum nodeStatus = ContractNatureEnum.RECEIVABLE.equals(contractNature) ? ContractNodeStatusEnum.ADVANCE_PAYMENT : ContractNodeStatusEnum.PENDING_PAYMENT;
        node.setNodeStatus(nodeStatus);

        // 获取关键字段
        BigDecimal nodeAmountIncludingTax = node.getTaxNodeAmount(); // O: 节点金额（含税）
        boolean isWorkCompleted = ObjectUtil.isNotNull(node.getActualCompletionDate()); // P: 实际完成时间是否为空
        Boolean completeNodeInvoice = node.getCompleteNodeInvoice(); // Q: 是否完成节点发票
        BigDecimal taxValidNodeAmount = node.getTaxValidNodeAmount(); // R: 确认节点金额（含税）

        boolean hasNodeAmount = CalcUtil.isGreaterThan(taxValidNodeAmount,BigDecimal.ZERO);

        if (ContractNatureEnum.RECEIVABLE.equals(contractNature)) {
            // H=收款
            if (!isWorkCompleted) {
                // P为空值，我方工作未完成
                if (hasNodeAmount) {
                    // R不为空，我方已收款 -> "预收款"
                    node.setNodeStatus(ContractNodeStatusEnum.ADVANCE_RECEIVED);
                } else {
                    // R为空，我方未收款 -> "未完成"
                    node.setNodeStatus(ContractNodeStatusEnum.INCOMPLETE);
                }
            } else {
                // P不为空值，我方工作已完成
                if (completeNodeInvoice) {
                    // Q=是，我方已开具足额发票
                    if (hasNodeAmount && CalcUtil.isGreaterEqThan(nodeAmountIncludingTax,taxValidNodeAmount)) {
                        // R=O，已足额收款 -> "已结清"
                        node.setNodeStatus(ContractNodeStatusEnum.SETTLED);
                    } else {
                        node.setNodeStatus(ContractNodeStatusEnum.PENDING_RECEIVABLE);
                    }
                } else {
                    // Q=否，我方未开具足额发票
                    if (!hasNodeAmount) {
                        // R为空，我方未收款 -> "待开票"
                        node.setNodeStatus(ContractNodeStatusEnum.PENDING_INVOICE);
                    } else {
                        // R不为空，我方已收款 -> "待开票、预收款"
                        node.setNodeStatus(ContractNodeStatusEnum.PENDING_INVOICE_ADVANCE_RECEIVED);
                    }
                }
            }
        } else if (contractNature == ContractNatureEnum.EXPENDITURE) {
            // H=支出
            if (!isWorkCompleted) {
                // P为空值，对方工作未完成
                if (hasNodeAmount) {
                    // R不为空，我方已付款 -> "预付款"
                    node.setNodeStatus(ContractNodeStatusEnum.ADVANCE_PAYMENT);
                } else {
                    // R为空，我方未付款 -> "未完成"
                    node.setNodeStatus(ContractNodeStatusEnum.INCOMPLETE);
                }
            } else {
                // P不为空值，对方工作已完成
                if (completeNodeInvoice) {
                    // Q=是，对方已开具足额发票
                    if (hasNodeAmount && CalcUtil.isGreaterEqThan(taxValidNodeAmount,nodeAmountIncludingTax)) {
                        // R=O，已足额付款 -> "已结清"
                        node.setNodeStatus(ContractNodeStatusEnum.SETTLED);
                    }  else {
                        // R为空或其他情况 -> "待付款"
                        node.setNodeStatus(ContractNodeStatusEnum.PENDING_PAYMENT);
                    }
                } else {
                    // Q=否，对方未开具足额发票
                    if (!hasNodeAmount) {
                        // R为空，我方未付款 -> "待收票"
                        node.setNodeStatus(ContractNodeStatusEnum.PENDING_RECEIPT);
                    } else {
                        // R不为空，我方已付款 -> "待收票、预付款"
                        node.setNodeStatus(ContractNodeStatusEnum.PENDING_RECEIPT_ADVANCE_PAYMENT);
                    }
                }
            }
        }
    }

    @Override
    public Map<Long, RContractsSubjectNodes> getContractNodes(Boolean isAll, Set<Long> contractNodeIds) {
        return lambdaQuery()
                .in(CollectionUtil.isNotEmpty(contractNodeIds), RContractsSubjectNodes::getId, contractNodeIds)
                .eq(!isAll, RContractsSubjectNodes::getDelFlag, DeleteFlagEnum.NORMAL)
                .orderByDesc(RContractsSubjectNodes::getNodeName).list().stream().collect(Collectors.toMap(RContractsSubjectNodes::getId, Function.identity()));

    }


}
