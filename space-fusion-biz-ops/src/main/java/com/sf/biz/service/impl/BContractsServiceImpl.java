package com.sf.biz.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BContractsMapper;
import com.sf.biz.model.dto.contract.*;
import com.sf.biz.model.entity.*;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.enums.ContractNodeStatusEnum;
import com.sf.biz.model.vo.contract.ContractVO;
import com.sf.biz.service.*;
import com.sf.biz.util.CalcUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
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
    private IBDingProcessInstancesService dingProcessInstancesService;

    @Autowired
    private IRDingProcessService dingProcessService;

    @Autowired
    private BContractsMapper contractsMapper;

    @Autowired
    private IRContractsSubjectNodesService contractsSubjectNodesService;

    @Autowired
    private IRContractsSubjectService contractsSubjectService;

    @Autowired
    private IBProjectsService projectsService;

    @Autowired
    private IBContractNodeChangeRecordService contractNodeChangeRecordService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<Long> saveContract(ContractCreateDTO contractCreateDTO, Long currentUserId) {
        log.info("开始保存合同，合同名称：{}，操作人：{}", contractCreateDTO.getContractName(), currentUserId);
        // 1. 创建合同主记录
        BContracts contract = BeanUtil.copyProperties(contractCreateDTO, BContracts.class);


        Map<Long, RContractsSubjectNodes> contractsSubjectNodesMap = new HashMap<>();
        Map<Long, RContractsSubject> contractsSubjectMap = new HashMap<>();

        boolean isAdd = contractCreateDTO.isAdd();
        if (!isAdd) {
            BContracts cacheContracts = getById(contractCreateDTO.getId());
            if (Objects.isNull(cacheContracts)) {
                return CommonResponse.errorID();
            }
            contract.pushUpdatedInfo(currentUserId);
            contract.setUpdatedAt(LocalDateTime.now());
            contract.setUpdatedBy(currentUserId);
            if (contract.isSystemNode() != cacheContracts.isSystemNode()) {
                return CommonResponse.error("禁止修改【读取科研生产计划】选项");
            }
            contractsSubjectNodesMap.putAll(
                    contractsSubjectNodesService.lambdaQuery().eq(RContractsSubjectNodes::getContractId, contractCreateDTO.getId())
                            .select(RContractsSubjectNodes::getId, RContractsSubjectNodes::getContractId)
                            .list().stream().collect(Collectors.toMap(RContractsSubjectNodes::getId, Function.identity()))
            );
            contractsSubjectMap.putAll(
                    contractsSubjectService.lambdaQuery().eq(RContractsSubject::getContractId, contractCreateDTO.getId())
                            .select(RContractsSubject::getId, RContractsSubject::getContractId)
                            .list().stream().collect(Collectors.toMap(RContractsSubject::getId, Function.identity()))
            );
        } else {
            contract.setId(IdUtil.getSnowflakeNextId());
            contract.pushCreatedInfo(currentUserId);
        }
        if (contractCreateDTO.isSystemNode()) {
            contractCreateDTO.getSubjectList().forEach(item -> {
                item.getSubjectNodeList().forEach(subjectNode -> {
                    if (ObjectUtil.isNull(subjectNode.getNodeId())) {
                        throw new InvalidParamException(subjectNode.getNodeName() + ": 缺失nodeId");
                    }
                });
            });
        }


        List<RContractsSubject> saveContractsSubjectList = new ArrayList<>();
        List<RContractsSubjectNodes> saveContractsSubjectNodeList = new ArrayList<>();
        EntityValidateUtil.valid(contractCreateDTO.getSubjectList());

        contractCreateDTO.getSubjectList().forEach(item -> {
            EntityValidateUtil.valid(item.getSubjectNodeList());
            RContractsSubject contractsSubject = BeanUtil.copyProperties(item, RContractsSubject.class);
            if (!item.isAdd()) {
                contractsSubject.pushUpdatedInfo(currentUserId);
                contractsSubjectMap.remove(contractsSubject.getId());
            } else {
                contractsSubject.setId(IdUtil.getSnowflakeNextId());
                contractsSubject.pushCreatedInfo(currentUserId);
            }
            contractsSubject.setContractId(contract.getId());
            item.getSubjectNodeList().forEach(subItem -> {
                RContractsSubjectNodes contractsSubjectNodes = BeanUtil.copyProperties(subItem, RContractsSubjectNodes.class);
                if (!item.isAdd()) {
                    contractsSubjectNodes.pushUpdatedInfo(currentUserId);
                    contractsSubjectNodesMap.remove(contractsSubjectNodes.getId());
                } else {
                    contractsSubjectNodes.pushCreatedInfo(currentUserId);
                }
                contractsSubjectNodes.setContractId(contract.getId());
                contractsSubjectNodes.setContractSubjectId(contractsSubject.getId());
                saveContractsSubjectNodeList.add(contractsSubjectNodes);
                contractsSubjectNodesService.calculateNodeStatusInternal(contractsSubjectNodes, contract.getContractNature());
            });
            saveContractsSubjectList.add(contractsSubject);
        });

        saveOrUpdate(contract);

        if (CollectionUtil.isNotEmpty(contractsSubjectNodesMap)) {
            contractsSubjectNodesMap.values().forEach(contractsSubjectNodes -> {
                contractsSubjectNodes.setDelFlag(DeleteFlagEnum.REMOVE);
                saveContractsSubjectNodeList.add(contractsSubjectNodes);
            });
        }

        if (CollectionUtil.isNotEmpty(contractsSubjectMap)) {
            contractsSubjectMap.values().forEach(contractsSubject -> {
                contractsSubject.setDelFlag(DeleteFlagEnum.REMOVE);
                saveContractsSubjectList.add(contractsSubject);
            });
        }
        contractsSubjectNodesService.saveOrUpdateBatch(saveContractsSubjectNodeList);
        contractsSubjectService.saveOrUpdateBatch(saveContractsSubjectList);
        return CommonResponse.success();
    }

    @Override
    public ContractVO getContractDetail(Long contractId) {
        List<ContractVO> contractVOS = listPage(new ContractPageQueryDTO(contractId)).getRecords();
        if (CollectionUtil.isNotEmpty(contractVOS)) {
            return contractVOS.getFirst();
        }
        return null;
    }

    @Override
    public Page<ContractVO> listPage(ContractPageQueryDTO page) {
        Page<ContractVO> resultPage = contractsMapper.listPage(page);
        if (CollectionUtil.isNotEmpty(resultPage.getRecords())) {
            Map<Long, String> projectMap = projectsService.list().stream().collect(Collectors.toMap(BProjects::getId, BProjects::getProjectName));
            // 收集所有合同ID
            List<Long> contractIds = resultPage.getRecords().stream()
                    .map(ContractVO::getId)
                    .collect(Collectors.toList());

            // 按合同ID分组节点数据
            Map<Long, List<RContractsSubjectNodes>> contractsSubjectNodesMap = contractsSubjectNodesService
                    .lambdaQuery().in(RContractsSubjectNodes::getContractId, contractIds)
                    .eq(RContractsSubjectNodes::getDelFlag, DeleteFlagEnum.NORMAL)
                    .list()
                    .stream()
                    .collect(Collectors.groupingBy(RContractsSubjectNodes::getContractSubjectId));


            // 按合同ID分组节点数据
            Map<Long, List<RContractsSubject>> contractsSubjectMap = contractsSubjectService
                    .lambdaQuery().in(RContractsSubject::getContractId, contractIds)
                    .eq(RContractsSubject::getDelFlag, DeleteFlagEnum.NORMAL)
                    .list()
                    .stream()
                    .collect(Collectors.groupingBy(RContractsSubject::getContractId));

            // 转换为VO并设置节点信息
            resultPage.getRecords().forEach(contract -> {
                AtomicLong completeCount = new AtomicLong(), totalCount = new AtomicLong();
                // 获取该合同的标的数据
                List<ContractVO.ContractSubjectVO> subjectList = contractsSubjectMap.getOrDefault(contract.getId(), new ArrayList<>()).stream()
                        .sorted(Comparator.comparing(RContractsSubject::getSubjectContent))
                        .map(subject -> {
                                    ContractVO.ContractSubjectVO contractSubjectVO = BeanUtil.copyProperties(subject, ContractVO.ContractSubjectVO.class);
                                    contractSubjectVO.setProjectName(projectMap.get(contractSubjectVO.getProjectId()));
                                    contract.addTaxRate(contractSubjectVO.getTaxRate());
                                    contract.addProjectName(contractSubjectVO.getProjectName());
                                    contractSubjectVO.setAmount(CalcUtil.calculateTax(contractSubjectVO.getTaxAmount(), contractSubjectVO.getTaxRate()));
                                    // 获取该合同的节点数据
                                    List<ContractVO.ContractSubjectNodeVO> subjectNodeList = contractsSubjectNodesMap.getOrDefault(contractSubjectVO.getId(), new ArrayList<>()).stream()
                                            .sorted(Comparator.comparing(RContractsSubjectNodes::getPlannedDate))
                                            .map(this::transNodeVo
                                            )
                                            .collect(Collectors.toList());
                                    totalCount.addAndGet(subjectNodeList.size());
                                    completeCount.addAndGet(subjectNodeList.stream().filter(nodeVO -> ContractNodeStatusEnum.SETTLED.equals(nodeVO.getNodeStatus())).count());
                                    contractSubjectVO.setSubjectNodeList(subjectNodeList);
                                    contractSubjectVO.setTaxValidNodeAmount(CalcUtil.saveScale6(subjectNodeList.stream().map(ContractVO.ContractSubjectNodeVO::getTaxValidNodeAmount).toList()));
                                    return contractSubjectVO;
                                }
                        )
                        .collect(Collectors.toList());
                contract.setTotalAmount(
                        CalcUtil.saveScale6(subjectList.stream().map(ContractVO.ContractSubjectVO::getAmount).toList())
                );
                contract.setTaxTotalAmount(
                        CalcUtil.saveScale6(subjectList.stream().map(ContractVO.ContractSubjectVO::getTaxAmount).toList())
                );
                if(totalCount.get() > 0) {
                    contract.setAccumulatedRatio(CalcUtil.saveScale0(new BigDecimal((completeCount.get() / totalCount.get()) * 100)));
                } else {
                    contract.setAccumulatedRatio(new BigDecimal(0));
                }
                contract.setSubjectList(subjectList);
                contract.setTaxValidNodeAmount(CalcUtil.saveScale6(subjectList.stream().map(ContractVO.ContractSubjectVO::getTaxValidNodeAmount).toList()));
            });
        }
        return resultPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteContract(Long contractId) {
        log.info("删除合同，合同ID：{}", contractId);
        lambdaUpdate().eq(BContracts::getId, contractId).set(BContracts::getDelFlag, DeleteFlagEnum.REMOVE).update();
        contractsSubjectService.lambdaUpdate().eq(RContractsSubject::getId, contractId).set(RContractsSubject::getDelFlag, DeleteFlagEnum.REMOVE).update();
        contractsSubjectNodesService.lambdaUpdate().in(RContractsSubjectNodes::getContractId, contractId).set(RContractsSubjectNodes::getDelFlag, DeleteFlagEnum.REMOVE).update();
        List<Long> contractNodes = contractsSubjectNodesService.lambdaQuery().select(RContractsSubjectNodes::getId)
                .eq(RContractsSubjectNodes::getContractSubjectId, contractId).list().stream().map(RContractsSubjectNodes::getId).toList();
/*        if (CollectionUtil.isNotEmpty(contractNodes)) {
            dingProcessService.lambdaUpdate().in(RDingProcess::getDataId, contractNodes).remove();
        }*/
    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean saveContractNode(ContractCreateDTO.ContractSubjectNodeDTO contractNodeSaveDTO, Long currentUserId) {
        log.info("开始更新合同节点，节点ID：{}，更新人：{}", contractNodeSaveDTO.getId(), currentUserId);
        // 验证合同是否存在
        if (Objects.isNull(contractNodeSaveDTO.getContractSubjectId())) {
            throw new InvalidParamException("`合同标的ID必填");
        }
        RContractsSubject contractsSubject = contractsSubjectService.getById(contractNodeSaveDTO.getContractSubjectId());
        // 验证合同是否存在
        if (Objects.isNull(contractsSubject)) {
            throw new InvalidParamException("关联的合同标的ID异常");
        }
        BContracts contracts = getById(contractsSubject.getContractId());
        if (Objects.isNull(contracts) || DeleteFlagEnum.REMOVE.equals(contracts.getDelFlag())) {
            throw new InvalidParamException("关联的合同不存在");
        }

        // 变更前快照：必须在 copyProperties 之前读取（Hutool 复制会把 DTO 的 null 覆盖到实体上）
        boolean isAdd = contractNodeSaveDTO.isAdd();
        RContractsSubjectNodes beforeNode = null;
        if (!isAdd) {
            beforeNode = contractsSubjectNodesService.getById(contractNodeSaveDTO.getId());
            if (Objects.isNull(beforeNode) || DeleteFlagEnum.REMOVE.equals(beforeNode.getDelFlag())) {
                throw new InvalidParamException("合同节点不存在");
            }
        }

        RContractsSubjectNodes contractsSubjectNodes = BeanUtil.copyProperties(contractNodeSaveDTO, RContractsSubjectNodes.class);
        if (!isAdd) {
            contractsSubjectNodes.pushUpdatedInfo(currentUserId);
        } else {
            contractsSubjectNodes.pushCreatedInfo(currentUserId);
        }
        contractsSubjectNodes.setContractId(contracts.getId());

        contractsSubjectNodesService.calculateNodeStatusInternal(contractsSubjectNodes, contracts);

        Boolean saved = contractsSubjectNodesService.saveOrUpdate(contractsSubjectNodes);

        // 节点变更留痕（需求 §4.5.1.4 / F-CTR-12）：新增节点不记录；
        // 计划时间变更时校验变更原因（收款节点另校验证明材料必填），校验不通过整体回滚
        if (!isAdd) {
            contractNodeChangeRecordService.recordNodeChange(beforeNode, contractNodeSaveDTO, contracts, currentUserId);
        }
        return saved;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteContractNode(Long nodeId) {
        log.info("删除合同节点，节点ID：{}", nodeId);
        contractsSubjectNodesService.lambdaUpdate()
                .eq(RContractsSubjectNodes::getId, nodeId)
                .set(RContractsSubjectNodes::getDelFlag, DeleteFlagEnum.REMOVE).update();

        dingProcessService.lambdaUpdate().in(RDingProcess::getDataId, nodeId).remove();
    }

    @Override
    public ContractVO.ContractSubjectNodeVO getContractNodeDetail(Long nodeId) {
        log.info("获取合同节点详情，节点ID：{}", nodeId);
        RContractsSubjectNodes node = validNode(nodeId);
        return transNodeVo(node);
    }

    private ContractVO.ContractSubjectNodeVO transNodeVo(RContractsSubjectNodes node) {
        ContractVO.ContractSubjectNodeVO nodeVO = BeanUtil.copyProperties(node, ContractVO.ContractSubjectNodeVO.class);
        nodeVO.setDingCountMap(JacksonUtil.jsonToMap(node.getDingCount(), String.class, AtomicInteger.class));
        nodeVO.setPaymentInfos(JacksonUtil.jsonToList(node.getPaymentInfo(), RContractsSubjectNodes.PaymentInfo.class));
        nodeVO.setTaxValidNodeAmount(CalcUtil.saveScale6(nodeVO.getPaymentInfos().stream().map(RContractsSubjectNodes.PaymentInfo::getAmount).toList()));

        return nodeVO;
    }

    /**
     * @deprecated 前端已不再使用，节点更新统一走 {@link #saveContractNode}（含变更留痕）；
     * 本方法未写入变更记录，保留仅为兼容历史调用。
     */
    @Deprecated
    @Override
    public Boolean updateReceivableContractNode(ReceivableContractNodeUpdateDTO contractNodeUpdateDTO, Long currentUserId) {
        RContractsSubjectNodes cacheNode = validNode(contractNodeUpdateDTO.getId(), ContractNatureEnum.RECEIVABLE);
        BeanUtil.copyProperties(contractNodeUpdateDTO, cacheNode);
        cacheNode.setUpdatedAt(LocalDateTime.now());
        cacheNode.setUpdatedBy(currentUserId);
        contractsSubjectNodesService.calculateNodeStatusInternal(cacheNode, ContractNatureEnum.RECEIVABLE);
        return contractsSubjectNodesService.updateById(cacheNode);
    }

    /**
     * @deprecated 前端已不再使用，节点更新统一走 {@link #saveContractNode}（含变更留痕）；
     * 本方法未写入变更记录，保留仅为兼容历史调用。
     */
    @Deprecated
    @Override
    public Boolean updateExpenditurebleContractNode(ExpenditureContractNodeUpdateDTO contractNodeUpdateDTO, Long currentUserId) {
        RContractsSubjectNodes cacheNode = validNode(contractNodeUpdateDTO.getId(), ContractNatureEnum.EXPENDITURE);
        BeanUtil.copyProperties(contractNodeUpdateDTO, cacheNode);
        cacheNode.setUpdatedAt(LocalDateTime.now());
        cacheNode.setUpdatedBy(currentUserId);
        cacheNode.setPaymentInfo(JacksonUtil.toJsonString(contractNodeUpdateDTO.getPaymentInfos()));
        contractsSubjectNodesService.calculateNodeStatusInternal(cacheNode, ContractNatureEnum.EXPENDITURE);
        return contractsSubjectNodesService.updateById(cacheNode);
    }

    private RContractsSubjectNodes validNode(Long nodeId) {
        // 验证节点是否存在
        RContractsSubjectNodes existingNode = contractsSubjectNodesService.getById(nodeId);
        if (ObjectUtil.isNull(existingNode)) {
            log.warn("合同节点不存在，节点ID：{}", nodeId);
            throw new InvalidParamException("合同节点不存在");
        }
        return existingNode;
    }

    private RContractsSubjectNodes validNode(Long nodeId, ContractNatureEnum contractNatureEnum) {
        // 验证节点是否存在
        RContractsSubjectNodes existingNode = validNode(nodeId);
        // 验证合同是否存在
        BContracts contract = this.getById(existingNode.getContractSubjectId());
        if (ObjectUtil.isNull(contract) || !contractNatureEnum.equals(contract.getContractNature())) {
            log.warn("项目合同类型异常，合同ID：{}", existingNode.getContractSubjectId());
            throw new InvalidParamException("项目合同类型异常");
        }
        return existingNode;
    }

    @Override
    public Map<Long, String> getContracts(Boolean isAll, Set<Long> nodeIds) {
        return lambdaQuery().select(BContracts::getId, BContracts::getContractNumber)
                .in(CollectionUtil.isNotEmpty(nodeIds), BContracts::getId, nodeIds)
                .eq(!isAll, BContracts::getDelFlag, DeleteFlagEnum.NORMAL)
                .orderByDesc(BContracts::getContractNumber).list().stream().collect(Collectors.toMap(BContracts::getId, BContracts::getContractNumber));

    }
}
