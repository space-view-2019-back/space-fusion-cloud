package com.sf.biz.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BContractsMapper;
import com.sf.biz.model.dto.contract.*;
import com.sf.biz.model.entity.BContracts;
import com.sf.biz.model.entity.BDingProcessInstances;
import com.sf.biz.model.entity.RContractNodes;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.enums.ContractNodeStatusEnum;
import com.sf.biz.model.vo.contract.ContractNodeVO;
import com.sf.biz.model.vo.contract.ContractVO;
import com.sf.biz.service.IBContractsService;
import com.sf.biz.service.IBDingProcessInstancesService;
import com.sf.biz.service.IRContractNodesService;
import com.sf.biz.util.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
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

    @Autowired
    private IBDingProcessInstancesService dingProcessInstancesService;

    @Autowired
    private BContractsMapper contractsMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createContract(ContractCreateDTO contractCreateDTO, Long currentUserId) {
        log.info("开始创建合同，合同名称：{}，创建人：{}", contractCreateDTO.getContractName(), currentUserId);

        // 1. 创建合同主记录
        BContracts contract = BeanUtil.copyProperties(contractCreateDTO, BContracts.class);
        contract.setCreatedAt(LocalDateTime.now());
        // 设置创建人和更新人
        contract.setCreatedBy(currentUserId);

        this.save(contract);
        log.info("合同主记录创建成功，合同ID：{}", contract.getId());

        ContractNodeStatusEnum nodeStatus = ContractNatureEnum.RECEIVABLE.equals(contract.getContractNature()) ? ContractNodeStatusEnum.ADVANCE_PAYMENT : ContractNodeStatusEnum.PENDING_PAYMENT;
        // 2. 创建合同节点
        if (CollUtil.isNotEmpty(contractCreateDTO.getContractNodes())) {
            List<RContractNodes> contractNodes = contractCreateDTO.getContractNodes().stream()
                    .map(nodeDTO -> {
                        RContractNodes node = BeanUtil.copyProperties(nodeDTO, RContractNodes.class);
                        node.setContractId(contract.getId());
                        node.setNodeStatus(nodeStatus);
                        node.setCreatedAt(LocalDateTime.now());
                        node.setCreatedBy(currentUserId);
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
        contract.setUpdatedAt(LocalDateTime.now());
        contract.setUpdatedBy(currentUserId);
        this.updateById(contract);
        log.info("合同主记录更新成功");
        return true;
    }

    @Override
    public ContractVO getContractDetail(Long contractId) {
        return listPage(new ContractPageQueryDTO(contractId)).getRecords().getFirst();
    }

    @Override
    public Page<ContractVO> listPage(ContractPageQueryDTO page) {
        log.info("分页查询合同列表，页码：{}，页大小：{}", page.getCurrent(), page.getSize());
        Page<ContractVO> resultPage = contractsMapper.listPage(page);
        if (CollectionUtil.isNotEmpty(resultPage.getRecords())) {
            // 收集所有合同ID
            List<Long> contractIds = resultPage.getRecords().stream()
                    .map(ContractVO::getId)
                    .collect(Collectors.toList());

            // 按合同ID分组节点数据
            Map<Long, List<RContractNodes>> nodesByContractId = contractNodesService
                    .lambdaQuery().in(RContractNodes::getContractId, contractIds)
                    .eq(RContractNodes::getDelFlag, DeleteFlagEnum.NORMAL)
                    .list()
                    .stream()
                    .collect(Collectors.groupingBy(RContractNodes::getContractId));

            // 转换为VO并设置节点信息
            resultPage.getRecords().forEach(contract -> {
                // 获取该合同的节点数据
                List<ContractNodeVO> nodeVOs = nodesByContractId.getOrDefault(contract.getId(), new ArrayList<>()).stream().sorted(Comparator.comparing(RContractNodes::getPlannedDate))
                        .map(node -> {
                                    ContractNodeVO nodeVO = BeanUtil.copyProperties(node, ContractNodeVO.class);
                                    nodeVO.setDingCountMap(JacksonUtil.jsonToMap(node.getDingCount(), String.class, AtomicInteger.class));
                                    nodeVO.setPaymentInfos(JacksonUtil.jsonToList(node.getPaymentInfo(), RContractNodes.PaymentInfo.class));
                                    return nodeVO;
                                }
                        )
                        .collect(Collectors.toList());

                contract.setContractNodes(nodeVOs);
            });
        }
        return resultPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteContract(Long contractId) {
        log.info("删除合同，合同ID：{}", contractId);
        // 删除合同节点
        LambdaQueryWrapper<RContractNodes> nodeWrapper = new LambdaQueryWrapper<>();
        nodeWrapper.eq(RContractNodes::getContractId, contractId);
        lambdaUpdate()
                .eq(BContracts::getId, contractId)
                .set(BContracts::getDelFlag, DeleteFlagEnum.REMOVE).update();

        List<Long> contractNodes = contractNodesService.lambdaQuery().select(RContractNodes::getId)
                .eq(RContractNodes::getContractId, contractId).list().stream().map(RContractNodes::getId).toList();

        if (CollectionUtil.isNotEmpty(contractNodes)) {
            contractNodesService.lambdaUpdate()
                    .in(RContractNodes::getId, contractId)
                    .set(RContractNodes::getDelFlag, DeleteFlagEnum.REMOVE).update();

            //取消绑定
            dingProcessInstancesService.lambdaUpdate()
                    .in(BDingProcessInstances::getContractNodeId, contractNodes)
                    .set(BDingProcessInstances::getContractNodeId, null)
                    .update();
        }
    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean saveContractNode(ContractNodeSaveDTO contractNodeSaveDTO, Long currentUserId) {
        log.info("开始更新合同节点，节点ID：{}，更新人：{}", contractNodeSaveDTO.getId(), currentUserId);

        // 验证合同是否存在
        BContracts contract = this.getById(contractNodeSaveDTO.getContractId());
        if (Objects.isNull(contract)) {
            throw new InvalidParamException("关联的合同ID异常");
        }
        boolean isAdd = ObjectUtil.isNull(contractNodeSaveDTO.getId());
        RContractNodes contractNode = null;
        if (!isAdd) {
            contractNode = validNode(contractNodeSaveDTO.getId());
            contractNode.setUpdatedAt(LocalDateTime.now());
            contractNode.setUpdatedBy(currentUserId);
        } else {
            contractNode = new RContractNodes();
            contractNode.setCreatedAt(LocalDateTime.now());
            contractNode.setCreatedBy(currentUserId);
        }
        BeanUtil.copyProperties(contractNodeSaveDTO, contractNode);
        contractNodesService.calculateNodeStatusInternal(contractNode, contract);
        return contractNodesService.saveOrUpdate(contractNode);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteContractNode(Long nodeId) {
        log.info("删除合同节点，节点ID：{}", nodeId);
        contractNodesService.lambdaUpdate()
                .eq(RContractNodes::getId, nodeId)
                .set(RContractNodes::getDelFlag, DeleteFlagEnum.REMOVE).update();
        //取消绑定
        dingProcessInstancesService.lambdaUpdate()
                .eq(BDingProcessInstances::getContractNodeId, nodeId)
                .set(BDingProcessInstances::getContractNodeId, null)
                .update();

    }

    @Override
    public ContractNodeVO getContractNodeDetail(Long nodeId) {
        log.info("获取合同节点详情，节点ID：{}", nodeId);
        RContractNodes contractNode = validNode(nodeId);
        return BeanUtil.copyProperties(contractNode, ContractNodeVO.class);
    }

    @Override
    public Boolean updateReceivableContractNode(ReceivableContractNodeUpdateDTO contractNodeUpdateDTO, Long currentUserId) {
        RContractNodes cacheNode = validNode(contractNodeUpdateDTO.getId(), ContractNatureEnum.RECEIVABLE);
        BeanUtil.copyProperties(contractNodeUpdateDTO, cacheNode);
        cacheNode.setUpdatedAt(LocalDateTime.now());
        cacheNode.setUpdatedBy(currentUserId);
        contractNodesService.calculateNodeStatusInternal(cacheNode, ContractNatureEnum.RECEIVABLE);
        contractNodesService.updateById(cacheNode);
        return null;
    }

    @Override
    public Boolean updateExpenditurebleContractNode(ExpenditureContractNodeUpdateDTO contractNodeUpdateDTO, Long currentUserId) {
        RContractNodes cacheNode = validNode(contractNodeUpdateDTO.getId(), ContractNatureEnum.EXPENDITURE);
        BeanUtil.copyProperties(contractNodeUpdateDTO, cacheNode);
        cacheNode.setUpdatedAt(LocalDateTime.now());
        cacheNode.setUpdatedBy(currentUserId);
        cacheNode.setPaymentInfo(JacksonUtil.toJsonString(contractNodeUpdateDTO.getPaymentInfos()));
        contractNodesService.calculateNodeStatusInternal(cacheNode, ContractNatureEnum.EXPENDITURE);
        contractNodesService.updateById(cacheNode);
        return null;
    }

    private RContractNodes validNode(Long nodeId) {
        // 验证节点是否存在
        RContractNodes existingNode = contractNodesService.getById(nodeId);
        if (ObjectUtil.isNull(existingNode)) {
            log.warn("合同节点不存在，节点ID：{}", nodeId);
            throw new InvalidParamException("合同节点不存在");
        }
        return existingNode;
    }

    private RContractNodes validNode(Long nodeId, ContractNatureEnum contractNatureEnum) {
        // 验证节点是否存在
        RContractNodes existingNode = validNode(nodeId);
        // 验证合同是否存在
        BContracts contract = this.getById(existingNode.getContractId());
        if (ObjectUtil.isNull(contract) || !contractNatureEnum.equals(contract.getContractNature())) {
            log.warn("合同性质异常，合同ID：{}", existingNode.getContractId());
            throw new InvalidParamException("合同性质异常");
        }
        return existingNode;
    }

    public static void main(String[] args) {
        ExpenditureContractNodeUpdateDTO contractNodeUpdateDTO = new ExpenditureContractNodeUpdateDTO();
        contractNodeUpdateDTO.setId(1L);
        contractNodeUpdateDTO.setNodeName("test");

        RContractNodes cacheNode = new RContractNodes();
        cacheNode.setNodeName("test");
        cacheNode.setPaymentInfo("test");

        BeanUtil.copyProperties(contractNodeUpdateDTO, cacheNode);

        System.out.println(cacheNode.getPaymentInfo());

    }

    @Override
    public Map<Long, String> getContracts(Boolean isAll, Set<Long> nodeIds) {
        return lambdaQuery().select(BContracts::getId, BContracts::getContractNumber)
                .in(CollectionUtil.isNotEmpty(nodeIds), BContracts::getId, nodeIds)
                .eq(!isAll, BContracts::getDelFlag, DeleteFlagEnum.NORMAL)
                .orderByDesc(BContracts::getContractNumber).list().stream().collect(Collectors.toMap(BContracts::getId, BContracts::getContractNumber));

    }
}
