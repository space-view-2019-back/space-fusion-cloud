package com.sf.biz.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.dao.mapper.BContractsMapper;
import com.sf.biz.model.dto.ContractCreateDTO;
import com.sf.biz.model.dto.ContractUpdateDTO;
import com.sf.biz.model.dto.ContractNodeCreateDTO;
import com.sf.biz.model.dto.ContractNodeUpdateDTO;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.entity.RContractNodes;
import com.sf.biz.model.enums.ContractNodeStatusEnum;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.vo.contract.ContractNodeVO;
import com.sf.biz.model.vo.contract.ContractPageVO;
import com.sf.biz.model.vo.contract.ContractVO;
import com.sf.biz.model.vo.contract.ContractNodeStatusVO;
import com.sf.biz.service.IBContractsService;
import com.sf.biz.service.IRContractNodesService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 合同信息主表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-09-17
 */
@Slf4j
@Service
public class BContractsServiceImpl extends ServiceImpl<BContractsMapper, BContracts> implements IBContractsService {

    @Autowired
    private IRContractNodesService contractNodesService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createContract(ContractCreateDTO contractCreateDTO, Long currentUserId) {
        log.info("开始创建合同，合同名称：{}，创建人：{}", contractCreateDTO.getContractName(), currentUserId);
        
        // 1. 创建合同主记录
        BContracts contract = BeanUtil.copyProperties(contractCreateDTO, BContracts.class);
        contract.setTotalAmountExcludingTax(calculateExcludingTax(contractCreateDTO.getTotalAmountIncludingTax(), contractCreateDTO.getTaxRate()));
        contract.setAccumulatedAmount(BigDecimal.ZERO);
        contract.setAccumulatedRatio(BigDecimal.ZERO);
        contract.setCreatedAt(LocalDateTime.now());
        contract.setUpdatedAt(LocalDateTime.now());
        // 设置创建人和更新人
        contract.setCreatedBy(currentUserId);
        contract.setUpdatedBy(currentUserId);
        
        this.save(contract);
        log.info("合同主记录创建成功，合同ID：{}", contract.getId());
        
        // 2. 创建合同节点
        if (CollUtil.isNotEmpty(contractCreateDTO.getContractNodes())) {
            List<RContractNodes> contractNodes = contractCreateDTO.getContractNodes().stream()
                    .map(nodeDTO -> {
                        RContractNodes node = BeanUtil.copyProperties(nodeDTO, RContractNodes.class);
                        node.setContractId(contract.getId());
                        node.setNodeStatus(ContractNodeStatusEnum.INCOMPLETE);
                        node.setCompleteNodeInvoice(false);
                        node.setCreatedAt(LocalDateTime.now());
                        node.setUpdatedAt(LocalDateTime.now());
                        node.setCreatedBy(currentUserId);
                        node.setUpdatedBy(currentUserId);
                        return node;
                    })
                    .collect(Collectors.toList());
            
            contractNodesService.saveBatch(contractNodes);
            log.info("合同节点创建成功，节点数量：{}", contractNodes.size());
        }
        
        return contract.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateContract(ContractUpdateDTO contractUpdateDTO, Long currentUserId) {
        log.info("开始更新合同，合同ID：{}，更新人：{}", contractUpdateDTO.getId(), currentUserId);
        
        // 1. 更新合同主记录
        BContracts contract = BeanUtil.copyProperties(contractUpdateDTO, BContracts.class);
        contract.setTotalAmountExcludingTax(calculateExcludingTax(contractUpdateDTO.getTotalAmountIncludingTax(), contractUpdateDTO.getTaxRate()));
        contract.setUpdatedAt(LocalDateTime.now());
        contract.setUpdatedBy(currentUserId);
        
        this.updateById(contract);
        log.info("合同主记录更新成功");
        
        // 2. 更新合同节点
        if (CollUtil.isNotEmpty(contractUpdateDTO.getContractNodes())) {
            // 删除原有节点
            LambdaQueryWrapper<RContractNodes> deleteWrapper = new LambdaQueryWrapper<>();
            deleteWrapper.eq(RContractNodes::getContractId, contractUpdateDTO.getId());
            contractNodesService.remove(deleteWrapper);
            
            // 创建新节点
            List<RContractNodes> contractNodes = contractUpdateDTO.getContractNodes().stream()
                    .map(nodeDTO -> {
                        RContractNodes node = BeanUtil.copyProperties(nodeDTO, RContractNodes.class);
                        node.setContractId(contractUpdateDTO.getId());
                        if (node.getNodeStatus() == null) {
                            node.setNodeStatus(ContractNodeStatusEnum.INCOMPLETE);
                        }
                        if (node.getCompleteNodeInvoice() == null) {
                            node.setCompleteNodeInvoice(false);
                        }
                        node.setCreatedAt(LocalDateTime.now());
                        node.setUpdatedAt(LocalDateTime.now());
                        // 更新时重新创建节点，创建人和更新人都设为当前用户
                        node.setCreatedBy(currentUserId);
                        node.setUpdatedBy(currentUserId);
                        return node;
                    })
                    .collect(Collectors.toList());
            
            contractNodesService.saveBatch(contractNodes);
            log.info("合同节点更新成功，节点数量：{}", contractNodes.size());
        }
        
        return true;
    }

    @Override
    public ContractVO getContractDetail(Long contractId) {
        log.info("获取合同详情，合同ID：{}", contractId);
        
        BContracts contract = this.getById(contractId);
        if (contract == null) {
            log.warn("合同不存在，合同ID：{}", contractId);
            return null;
        }
        
        ContractVO contractVO = BeanUtil.copyProperties(contract, ContractVO.class);
        
        // 获取合同节点
        LambdaQueryWrapper<RContractNodes> nodeWrapper = new LambdaQueryWrapper<>();
        nodeWrapper.eq(RContractNodes::getContractId, contractId)
                   .orderByAsc(RContractNodes::getPlannedDate);
        
        List<RContractNodes> contractNodes = contractNodesService.list(nodeWrapper);
        if (CollUtil.isNotEmpty(contractNodes)) {
            List<ContractNodeVO> nodeVOs = contractNodes.stream()
                    .map(node -> {
                        ContractNodeVO nodeVO = BeanUtil.copyProperties(node, ContractNodeVO.class);
                        // 计算并设置状态信息
                        ContractNodeStatusVO statusResult = calculateNodeStatusInternal(node, contract);
                        nodeVO.setStatusDescription(statusResult.getStatusDescription());
                        nodeVO.setPendingReceivableAmount(statusResult.getPendingReceivableAmount());
                        nodeVO.setAdvanceReceivedAmount(statusResult.getAdvanceReceivedAmount());
                        nodeVO.setPendingPaymentAmount(statusResult.getPendingPaymentAmount());
                        nodeVO.setAdvancePaymentAmount(statusResult.getAdvancePaymentAmount());
                        return nodeVO;
                    })
                    .collect(Collectors.toList());
            contractVO.setContractNodes(nodeVOs);
        }
        
        return contractVO;
    }

    @Override
    public Page<ContractPageVO> getContractPage(Page<BContracts> page, String contractName, String contractNumber, 
                                               String counterpartyUnit, ContractNatureEnum contractNature, String projectName, Long contractHandlerId) {
        log.info("分页查询合同列表，页码：{}，页大小：{}", page.getCurrent(), page.getSize());
        
        LambdaQueryWrapper<BContracts> queryWrapper = new LambdaQueryWrapper<>();
        
        if (StrUtil.isNotBlank(contractName)) {
            queryWrapper.like(BContracts::getContractName, contractName);
        }
        if (StrUtil.isNotBlank(contractNumber)) {
            queryWrapper.like(BContracts::getContractNumber, contractNumber);
        }
        if (StrUtil.isNotBlank(counterpartyUnit)) {
            queryWrapper.like(BContracts::getCounterpartyUnit, counterpartyUnit);
        }
        if (contractNature != null) {
            queryWrapper.eq(BContracts::getContractNature, contractNature);
        }
        if (StrUtil.isNotBlank(projectName)) {
            queryWrapper.like(BContracts::getProjectName, projectName);
        }
        if (contractHandlerId != null) {
            queryWrapper.eq(BContracts::getContractHandlerId, contractHandlerId);
        }
        
        queryWrapper.orderByDesc(BContracts::getCreatedAt);
        
        Page<BContracts> contractPage = this.page(page, queryWrapper);
        
        // 转换为VO并批量加载合同节点信息
        Page<ContractPageVO> resultPage = new Page<>(contractPage.getCurrent(), contractPage.getSize(), contractPage.getTotal());
        
        // 如果没有合同数据，直接返回空结果
        if (CollUtil.isEmpty(contractPage.getRecords())) {
            resultPage.setRecords(new ArrayList<>());
            return resultPage;
        }
        
        // 收集所有合同ID
        List<Long> contractIds = contractPage.getRecords().stream()
                .map(BContracts::getId)
                .collect(Collectors.toList());
        
        // 批量查询所有合同的节点信息
        LambdaQueryWrapper<RContractNodes> nodeWrapper = new LambdaQueryWrapper<>();
        nodeWrapper.in(RContractNodes::getContractId, contractIds)
                   .orderByAsc(RContractNodes::getContractId, RContractNodes::getPlannedDate);
        
        List<RContractNodes> allContractNodes = contractNodesService.list(nodeWrapper);
        
        // 按合同ID分组节点数据
        Map<Long, List<RContractNodes>> nodesByContractId = allContractNodes.stream()
                .collect(Collectors.groupingBy(RContractNodes::getContractId));
        
        // 转换为VO并设置节点信息
        List<ContractPageVO> contractPageVOs = contractPage.getRecords().stream()
                .map(contract -> {
                    ContractPageVO contractPageVO = BeanUtil.copyProperties(contract, ContractPageVO.class);
                    
                    // 获取该合同的节点数据
                    List<RContractNodes> contractNodes = nodesByContractId.get(contract.getId());
                    if (CollUtil.isNotEmpty(contractNodes)) {
                        List<ContractNodeVO> nodeVOs = contractNodes.stream()
                                .map(node -> {
                                    ContractNodeVO nodeVO = BeanUtil.copyProperties(node, ContractNodeVO.class);
                                    // 计算并设置状态信息
                                    ContractNodeStatusVO statusResult = calculateNodeStatusInternal(node, contract);
                                    nodeVO.setStatusDescription(statusResult.getStatusDescription());
                                    nodeVO.setPendingReceivableAmount(statusResult.getPendingReceivableAmount());
                                    nodeVO.setAdvanceReceivedAmount(statusResult.getAdvanceReceivedAmount());
                                    nodeVO.setPendingPaymentAmount(statusResult.getPendingPaymentAmount());
                                    nodeVO.setAdvancePaymentAmount(statusResult.getAdvancePaymentAmount());
                                    return nodeVO;
                                })
                                .collect(Collectors.toList());
                        contractPageVO.setContractNodes(nodeVOs);
                    }
                    
                    return contractPageVO;
                })
                .collect(Collectors.toList());
        
        resultPage.setRecords(contractPageVOs);
        return resultPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteContract(Long contractId) {
        log.info("删除合同，合同ID：{}", contractId);
        
        // 删除合同节点
        LambdaQueryWrapper<RContractNodes> nodeWrapper = new LambdaQueryWrapper<>();
        nodeWrapper.eq(RContractNodes::getContractId, contractId);
        contractNodesService.remove(nodeWrapper);
        
        // 删除合同主记录
        return this.removeById(contractId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createContractNode(ContractNodeCreateDTO contractNodeCreateDTO, Long currentUserId) {
        log.info("开始创建合同节点，合同ID：{}，节点名称：{}，创建人：{}", contractNodeCreateDTO.getContractId(), contractNodeCreateDTO.getNodeName(), currentUserId);
        
        // 验证合同是否存在
        BContracts contract = this.getById(contractNodeCreateDTO.getContractId());
        if (contract == null) {
            log.warn("合同不存在，合同ID：{}", contractNodeCreateDTO.getContractId());
            throw new RuntimeException("合同不存在");
        }
        
        RContractNodes contractNode = BeanUtil.copyProperties(contractNodeCreateDTO, RContractNodes.class);
        contractNode.setNodeStatus(ContractNodeStatusEnum.INCOMPLETE);
        contractNode.setCompleteNodeInvoice(false);
        contractNode.setCreatedAt(LocalDateTime.now());
        contractNode.setUpdatedAt(LocalDateTime.now());
        contractNode.setCreatedBy(currentUserId);
        contractNode.setUpdatedBy(currentUserId);
        
        contractNodesService.save(contractNode);
        log.info("合同节点创建成功，节点ID：{}", contractNode.getId());
        
        // 自动计算并更新节点状态
        ContractNodeStatusVO statusResult = calculateNodeStatusInternal(contractNode, contract);
        contractNode.setNodeStatus(statusResult.getNodeStatus());
        contractNodesService.updateById(contractNode);
        log.info("节点状态已更新为：{}", statusResult.getStatusDescription());
        
        return contractNode.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateContractNode(ContractNodeUpdateDTO contractNodeUpdateDTO, Long currentUserId) {
        log.info("开始更新合同节点，节点ID：{}，更新人：{}", contractNodeUpdateDTO.getId(), currentUserId);
        
        // 验证节点是否存在
        RContractNodes existingNode = contractNodesService.getById(contractNodeUpdateDTO.getId());
        if (existingNode == null) {
            log.warn("合同节点不存在，节点ID：{}", contractNodeUpdateDTO.getId());
            throw new RuntimeException("合同节点不存在");
        }
        
        // 验证合同是否存在
        BContracts contract = this.getById(contractNodeUpdateDTO.getContractId());
        if (contract == null) {
            log.warn("合同不存在，合同ID：{}", contractNodeUpdateDTO.getContractId());
            throw new RuntimeException("合同不存在");
        }
        
        // 构建更新的节点对象
        RContractNodes contractNode = BeanUtil.copyProperties(contractNodeUpdateDTO, RContractNodes.class);
        contractNode.setUpdatedAt(LocalDateTime.now());
        contractNode.setUpdatedBy(currentUserId);
        
        // 在更新之前计算节点状态，确保使用最新的节点数据
        ContractNodeStatusVO statusResult = calculateNodeStatusInternal(contractNode, contract);
        contractNode.setNodeStatus(statusResult.getNodeStatus());
        log.info("根据更新数据计算出的节点状态：{}", statusResult.getStatusDescription());
        
        // 一次性更新节点数据和状态
        boolean result = contractNodesService.updateById(contractNode);
        log.info("合同节点更新成功，节点ID：{}，最终状态：{}", contractNodeUpdateDTO.getId(), statusResult.getStatusDescription());
        
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteContractNode(Long nodeId) {
        log.info("删除合同节点，节点ID：{}", nodeId);
        
        // 验证节点是否存在
        RContractNodes existingNode = contractNodesService.getById(nodeId);
        if (existingNode == null) {
            log.warn("合同节点不存在，节点ID：{}", nodeId);
            throw new RuntimeException("合同节点不存在");
        }
        
        return contractNodesService.removeById(nodeId);
    }

    @Override
    public ContractNodeVO getContractNodeDetail(Long nodeId) {
        log.info("获取合同节点详情，节点ID：{}", nodeId);
        
        RContractNodes contractNode = contractNodesService.getById(nodeId);
        if (contractNode == null) {
            log.warn("合同节点不存在，节点ID：{}", nodeId);
            return null;
        }
        
        ContractNodeVO nodeVO = BeanUtil.copyProperties(contractNode, ContractNodeVO.class);
        
        // 获取合同信息并计算状态
        BContracts contract = this.getById(contractNode.getContractId());
        if (contract != null) {
            ContractNodeStatusVO statusResult = calculateNodeStatusInternal(contractNode, contract);
            nodeVO.setStatusDescription(statusResult.getStatusDescription());
            nodeVO.setPendingReceivableAmount(statusResult.getPendingReceivableAmount());
            nodeVO.setAdvanceReceivedAmount(statusResult.getAdvanceReceivedAmount());
            nodeVO.setPendingPaymentAmount(statusResult.getPendingPaymentAmount());
            nodeVO.setAdvancePaymentAmount(statusResult.getAdvancePaymentAmount());
        }
        
        return nodeVO;
    }

    @Override
    public ContractNodeStatusVO calculateNodeStatus(Long nodeId) {
        log.info("开始计算节点状态，节点ID：{}", nodeId);
        
        // 获取节点信息
        RContractNodes node = contractNodesService.getById(nodeId);
        if (node == null) {
            log.warn("合同节点不存在，节点ID：{}", nodeId);
            throw new RuntimeException("合同节点不存在");
        }
        
        // 获取合同信息
        BContracts contract = this.getById(node.getContractId());
        if (contract == null) {
            log.warn("合同不存在，合同ID：{}", node.getContractId());
            throw new RuntimeException("合同不存在");
        }
        
        return calculateNodeStatusInternal(node, contract);
    }

    /**
     * 内部节点状态计算方法
     * @param node 节点信息
     * @param contract 合同信息
     * @return 节点状态计算结果
     */
    private ContractNodeStatusVO calculateNodeStatusInternal(RContractNodes node, BContracts contract) {
        ContractNodeStatusVO.ContractNodeStatusVOBuilder builder = ContractNodeStatusVO.builder()
                .nodeId(node.getId());
        
        // 获取关键字段
        ContractNatureEnum contractNature = contract.getContractNature(); // H: 合同性质
        BigDecimal nodeAmountIncludingTax = node.getNodeAmountIncludingTax(); // O: 节点金额（含税）
        boolean isWorkCompleted = node.getActualCompletionDate() != null; // P: 实际完成时间是否为空
        Boolean completeNodeInvoice = node.getCompleteNodeInvoice(); // Q: 是否完成节点发票
        BigDecimal validNodeAmountIncludingTax = node.getValidNodeAmountIncludingTax(); // R: 确认节点金额（含税）
        
        // 处理null值
        if (completeNodeInvoice == null) {
            completeNodeInvoice = false;
        }
        boolean isValidAmountNotNull = validNodeAmountIncludingTax != null && validNodeAmountIncludingTax.compareTo(BigDecimal.ZERO) > 0;
        
        if (contractNature == ContractNatureEnum.RECEIVABLE) {
            // H=收款
            if (!isWorkCompleted) {
                // P为空值，我方工作未完成
                if (isValidAmountNotNull) {
                    // R不为空，我方已收款 -> "预收款"
                    builder.nodeStatus(ContractNodeStatusEnum.ADVANCE_RECEIVED)
                           .statusDescription("预收款")
                           .advanceReceivedAmount(validNodeAmountIncludingTax);
                } else {
                    // R为空，我方未收款 -> "未完成"
                    builder.nodeStatus(ContractNodeStatusEnum.INCOMPLETE)
                           .statusDescription("未完成");
                }
            } else {
                // P不为空值，我方工作已完成
                if (completeNodeInvoice) {
                    // Q=是，我方已开具足额发票
                    if (isValidAmountNotNull && validNodeAmountIncludingTax.compareTo(nodeAmountIncludingTax) == 0) {
                        // R=O，已足额收款 -> "已结清"
                        builder.nodeStatus(ContractNodeStatusEnum.SETTLED)
                               .statusDescription("已结清");
                    } else if (isValidAmountNotNull && validNodeAmountIncludingTax.compareTo(nodeAmountIncludingTax) < 0) {
                        // R＜O -> "待收回"
                        BigDecimal pendingAmount = nodeAmountIncludingTax.subtract(validNodeAmountIncludingTax);
                        builder.nodeStatus(ContractNodeStatusEnum.PENDING_RECEIVABLE)
                               .statusDescription("待收回")
                               .pendingReceivableAmount(pendingAmount);
                    } else {
                        // R为空或其他情况 -> "待收回"
                        builder.nodeStatus(ContractNodeStatusEnum.PENDING_RECEIVABLE)
                               .statusDescription("待收回")
                               .pendingReceivableAmount(nodeAmountIncludingTax);
                    }
                } else {
                    // Q=否，我方未开具足额发票
                    if (!isValidAmountNotNull) {
                        // R为空，我方未收款 -> "待开票"
                        builder.nodeStatus(ContractNodeStatusEnum.PENDING_INVOICE)
                               .statusDescription("待开票");
                    } else {
                        // R不为空，我方已收款 -> "待开票、预收款"
                        builder.nodeStatus(ContractNodeStatusEnum.PENDING_INVOICE_ADVANCE_RECEIVED)
                               .statusDescription("待开票、预收款")
                               .advanceReceivedAmount(validNodeAmountIncludingTax);
                    }
                }
            }
        } else if (contractNature == ContractNatureEnum.EXPENDITURE) {
            // H=支出
            if (!isWorkCompleted) {
                // P为空值，对方工作未完成
                if (isValidAmountNotNull) {
                    // R不为空，我方已付款 -> "预付款"
                    builder.nodeStatus(ContractNodeStatusEnum.ADVANCE_PAYMENT)
                           .statusDescription("预付款")
                           .advancePaymentAmount(validNodeAmountIncludingTax);
                } else {
                    // R为空，我方未付款 -> "未完成"
                    builder.nodeStatus(ContractNodeStatusEnum.INCOMPLETE)
                           .statusDescription("未完成");
                }
            } else {
                // P不为空值，对方工作已完成
                if (completeNodeInvoice) {
                    // Q=是，对方已开具足额发票
                    if (isValidAmountNotNull && validNodeAmountIncludingTax.compareTo(nodeAmountIncludingTax) == 0) {
                        // R=O，已足额付款 -> "已结清"
                        builder.nodeStatus(ContractNodeStatusEnum.SETTLED)
                               .statusDescription("已结清");
                    } else if (isValidAmountNotNull && validNodeAmountIncludingTax.compareTo(nodeAmountIncludingTax) < 0) {
                        // R＜O -> "待付款"
                        BigDecimal pendingAmount = nodeAmountIncludingTax.subtract(validNodeAmountIncludingTax);
                        builder.nodeStatus(ContractNodeStatusEnum.PENDING_PAYMENT)
                               .statusDescription("待付款")
                               .pendingPaymentAmount(pendingAmount);
                    } else {
                        // R为空或其他情况 -> "待付款"
                        builder.nodeStatus(ContractNodeStatusEnum.PENDING_PAYMENT)
                               .statusDescription("待付款")
                               .pendingPaymentAmount(nodeAmountIncludingTax);
                    }
                } else {
                    // Q=否，对方未开具足额发票
                    if (!isValidAmountNotNull) {
                        // R为空，我方未付款 -> "待收票"
                        builder.nodeStatus(ContractNodeStatusEnum.PENDING_RECEIPT)
                               .statusDescription("待收票");
                    } else {
                        // R不为空，我方已付款 -> "待收票、预付款"
                        builder.nodeStatus(ContractNodeStatusEnum.PENDING_RECEIPT_ADVANCE_PAYMENT)
                               .statusDescription("待收票、预付款")
                               .advancePaymentAmount(validNodeAmountIncludingTax);
                    }
                }
            }
        }
        
        ContractNodeStatusVO result = builder.build();
        log.info("节点状态计算完成，节点ID：{}，状态：{}", node.getId(), result.getStatusDescription());
        return result;
    }

    /**
     * 计算未税金额
     * @param includingTax 含税金额
     * @param taxRate 税率
     * @return 未税金额
     */
    private BigDecimal calculateExcludingTax(BigDecimal includingTax, BigDecimal taxRate) {
        if (includingTax == null || taxRate == null) {
            return BigDecimal.ZERO;
        }
        
        // 未税金额 = 含税金额 / (1 + 税率)
        BigDecimal divisor = BigDecimal.ONE.add(taxRate.divide(new BigDecimal("100")));
        return includingTax.divide(divisor, 2, java.math.RoundingMode.HALF_UP);
    }
}
