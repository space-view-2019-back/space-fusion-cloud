package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.constant.SfBizDictGlobalConstant;
import com.sf.biz.dao.mapper.RContractNodesMapper;
import com.sf.biz.model.dto.contract.ContractNodeFundsResultDTO;
import com.sf.biz.model.dto.contract.ContractNodeJoinDingDTO;
import com.sf.biz.model.dto.contract.ContractNodeReceiveInvoiceDTO;
import com.sf.biz.model.dto.contract.ContractPageQueryDTO;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.entity.BDingProcessInstances;
import com.sf.biz.model.entity.RContractNodes;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.enums.ContractNodeStatusEnum;
import com.sf.biz.model.vo.contract.ContractVO;
import com.sf.biz.service.IBContractsService;
import com.sf.biz.service.IBDingProcessInstancesService;
import com.sf.biz.service.IDCustomDictService;
import com.sf.biz.service.IRContractNodesService;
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
public class RContractNodesServiceImpl extends ServiceImpl<RContractNodesMapper, RContractNodes> implements IRContractNodesService {

    @Autowired
    private IBContractsService contractsService;

    @Autowired
    private IBDingProcessInstancesService dingProcessInstancesService;

    @Autowired
    private IDCustomDictService customDictService;

    @Override
    public CommonResponse<Boolean> nodeJoinDing(ContractNodeJoinDingDTO contractNodeJoinDingDTO) {
        RContractNodes contractNodes = getById(contractNodeJoinDingDTO.getContractNodeID());
        if (ObjectUtil.isNull(contractNodes)) {
            return CommonResponse.error("contractNodeID");
        }
        Map<String,String> processCodeMap = JacksonUtil.jsonToMap(customDictService.getValue(SfBizDictGlobalConstant.DING_PROCESS_CRAWL_JOB), String.class,String.class);
        Long dingCount =   dingProcessInstancesService.lambdaQuery()
                .eq(BDingProcessInstances::getProcessCode,processCodeMap.get(contractNodeJoinDingDTO.getProcessType()))
                .in(BDingProcessInstances::getId,contractNodeJoinDingDTO.getDingProcessInstances())
                .isNull(BDingProcessInstances::getContractNodeId)
                .count();
        if(dingCount.intValue() != contractNodeJoinDingDTO.getDingProcessInstances().size()){
            return CommonResponse.error("存在错误的钉钉钉钉流程..");
        }
        //绑定
        dingProcessInstancesService.lambdaUpdate()
                .in(BDingProcessInstances::getId,contractNodeJoinDingDTO.getDingProcessInstances())
                .set(BDingProcessInstances::getContractNodeId,contractNodes.getId())
                .update();
        contractNodes.dingCountCalc(contractNodeJoinDingDTO.getProcessType(),Boolean.TRUE);
        dingProcessInstancesService.calcContractNodeData(contractNodeJoinDingDTO.getProcessType(),contractNodes);

        updateById(contractNodes);
        return CommonResponse.success(true);
    }

    @Override
    public CommonResponse<Boolean> cancelJoinDing(ContractNodeJoinDingDTO contractNodeJoinDingDTO) {
        RContractNodes contractNodes = getById(contractNodeJoinDingDTO.getContractNodeID());
        if (ObjectUtil.isNull(contractNodes)) {
            return CommonResponse.error("contractNodeID");
        }
        Map<String,String> processCodeMap = JacksonUtil.jsonToMap(customDictService.getValue(SfBizDictGlobalConstant.DING_PROCESS_CRAWL_JOB), String.class,String.class);
        Long dingCount =   dingProcessInstancesService.lambdaQuery()
                .eq(BDingProcessInstances::getProcessCode,processCodeMap.get(contractNodeJoinDingDTO.getProcessType()))
                .eq(BDingProcessInstances::getContractNodeId,contractNodeJoinDingDTO.getContractNodeID())
                .in(BDingProcessInstances::getId,contractNodeJoinDingDTO.getDingProcessInstances())
                .count();
        if(dingCount.intValue() != contractNodeJoinDingDTO.getDingProcessInstances().size()){
            return CommonResponse.error("存在错误的钉钉钉钉流程..");
        }
        //绑定
        dingProcessInstancesService.lambdaUpdate()
                .in(BDingProcessInstances::getId,contractNodeJoinDingDTO.getDingProcessInstances())
                .set(BDingProcessInstances::getContractNodeId,null)
                .update();
        contractNodes.dingCountCalc(contractNodeJoinDingDTO.getProcessType(),Boolean.FALSE);
        dingProcessInstancesService.calcContractNodeData(contractNodeJoinDingDTO.getProcessType(),contractNodes);
        updateById(contractNodes);
        return CommonResponse.success(true);
    }

    @Override
    public CommonResponse<Boolean> receiveInvoice(ContractNodeReceiveInvoiceDTO contractNodeReceiveInvoiceDTO) {
        RContractNodes contractNodes = getById(contractNodeReceiveInvoiceDTO.getNodeId());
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
        RContractNodes contractNodes = getById(contractNodeFundsResultDTO.getNodeId());
        if (ObjectUtil.isNull(contractNodes)) {
            return CommonResponse.error("nodeId");
        }
        BContracts contracts = contractsService.getById(contractNodes.getContractId());
        //必须是支出
        if (ContractNatureEnum.RECEIVABLE.equals(contracts.getContractNature())) {
            return CommonResponse.error("必须是支出，才可以手动填写..");
        }
        Map<String,String> processCodeMap = JacksonUtil.jsonToMap(customDictService.getValue(SfBizDictGlobalConstant.DING_PROCESS_CRAWL_JOB), String.class,String.class);
        Long dingCount =   dingProcessInstancesService.lambdaQuery()
                .eq(BDingProcessInstances::getProcessCode,processCodeMap.get("合同经费拨款请示"))
                .in(BDingProcessInstances::getContractNodeId,contractNodes.getId())
                .count();
        if(dingCount.intValue() < 1){
            return CommonResponse.error("未关联钉钉【合同经费拨款请示】流程..");
        }

        lambdaUpdate()
                .eq(RContractNodes::getId,contractNodes.getId())
                .set(RContractNodes::getValidNodeAmountIncludingTax,contractNodeFundsResultDTO.getValidNodeAmountIncludingTax())
                .set(RContractNodes::getPaymentInfo,JacksonUtil.toJsonString(List.of(new RContractNodes.PaymentInfo(contractNodeFundsResultDTO.getValidNodeAmountIncludingTax(),contractNodeFundsResultDTO.getPaymentDate()))))
                .set(RContractNodes::getPaymentDate,contractNodeFundsResultDTO.getPaymentDate())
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
    public void calculateNodeStatusInternal(RContractNodes node, BContracts contract) {
        calculateNodeStatusInternal(node, contract.getContractNature());
    }

    @Override
    public void calculateNodeStatusInternal(RContractNodes node, ContractNatureEnum contractNature) {
        // 获取关键字段
        BigDecimal nodeAmountIncludingTax = node.getNodeAmountIncludingTax(); // O: 节点金额（含税）
        boolean isWorkCompleted = ObjectUtil.isNotNull(node.getActualCompletionDate()); // P: 实际完成时间是否为空
        Boolean completeNodeInvoice = node.getCompleteNodeInvoice(); // Q: 是否完成节点发票
        BigDecimal validNodeAmountIncludingTax = node.getValidNodeAmountIncludingTax(); // R: 确认节点金额（含税）

        boolean hasNodeAmount = CalcUtil.isGreaterThan(validNodeAmountIncludingTax,BigDecimal.ZERO);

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
                    if (hasNodeAmount && CalcUtil.isGreaterEqThan(nodeAmountIncludingTax,validNodeAmountIncludingTax)) {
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
                    if (hasNodeAmount && CalcUtil.isGreaterEqThan(validNodeAmountIncludingTax,nodeAmountIncludingTax)) {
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
    public Map<Long, RContractNodes> getContractNodes(Boolean isAll, Set<Long> contractNodeIds) {
        return lambdaQuery()
                .in(CollectionUtil.isNotEmpty(contractNodeIds),RContractNodes::getId, contractNodeIds)
                .eq(!isAll,RContractNodes::getDelFlag, DeleteFlagEnum.NORMAL)
                .orderByDesc(RContractNodes::getNodeName).list().stream().collect(Collectors.toMap(RContractNodes::getId, Function.identity()));

    }


}
