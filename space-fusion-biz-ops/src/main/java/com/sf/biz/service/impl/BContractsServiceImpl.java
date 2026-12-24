package com.sf.biz.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.BContractsMapper;
import com.sf.biz.dao.mapper.BContractNodeReceiptMapper;
import com.sf.biz.dao.mapper.BAppropriationRequestMapper;
import com.sf.biz.dao.mapper.RContractSubjectNodesMapper;
import com.sf.biz.model.bo.ContractNodeHistoryBO;
import com.sf.biz.model.bo.ContractNodePaymentAmountBO;
import com.sf.biz.model.bo.ContractNodeReceiptAmountBO;
import com.sf.biz.model.dto.contract.*;
import com.sf.biz.model.entity.*;
import com.sf.biz.model.enums.ContractNatureEnum;
import com.sf.biz.model.enums.ContractNodeStatusEnum;
import com.sf.biz.model.vo.contract.ContractNodeFundPageVO;
import com.sf.biz.model.vo.contract.ContractNodePageVO;
import com.sf.biz.model.vo.contract.ContractVO;
import com.sf.biz.service.*;
import com.sf.biz.service.feign.SpaceFusionBasicFeignService;
import com.sf.biz.util.CalcUtil;
import com.sf.biz.util.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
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

    /**
     * 节点历史版本最大保留条数，超出丢弃最旧版本
     */
    private static final int NODE_HISTORY_MAX_SIZE = 20;

    @Autowired
    private IBDingProcessInstancesService dingProcessInstancesService;

    @Autowired
    private IRDingProcessService dingProcessService;

    @Autowired
    private BContractsMapper contractsMapper;

    @Autowired
    private RContractSubjectNodesMapper contractSubjectNodesMapper;

    @Autowired
    private BContractNodeReceiptMapper contractNodeReceiptMapper;

    @Autowired
    private BAppropriationRequestMapper appropriationRequestMapper;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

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
                contractsSubjectNodes.setAttachmentInfo(toAttachmentJson(normalizeAttachments(subItem.getAttachments())));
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
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<Long> saveContractSubject(ContractSubjectSaveDTO contractSubjectSaveDTO, Long currentUserId) {
        log.info("开始保存合同标的，标的ID：{}，合同ID：{}，操作人：{}", contractSubjectSaveDTO.getId(),
                contractSubjectSaveDTO.getContractId(), currentUserId);
        // 1. 校验合同存在
        BContracts contract = getById(contractSubjectSaveDTO.getContractId());
        if (Objects.isNull(contract) || DeleteFlagEnum.REMOVE.equals(contract.getDelFlag())) {
            throw new InvalidParamException("关联的合同不存在");
        }
        // 2. 校验所属项目存在
        if (Objects.isNull(projectsService.getById(contractSubjectSaveDTO.getProjectId()))) {
            throw new InvalidParamException("关联的项目不存在");
        }

        // 3. 保存合同标的：ID为空视为新增，有值视为编辑
        boolean isAdd = contractSubjectSaveDTO.isAdd();
        RContractsSubject contractsSubject = BeanUtil.copyProperties(contractSubjectSaveDTO, RContractsSubject.class);
        if (isAdd) {
            contractsSubject.setId(IdUtil.getSnowflakeNextId());
            contractsSubject.setContractId(contract.getId());
            contractsSubject.pushCreatedInfo(currentUserId);
        } else {
            RContractsSubject beforeSubject = contractsSubjectService.getById(contractSubjectSaveDTO.getId());
            if (Objects.isNull(beforeSubject) || DeleteFlagEnum.REMOVE.equals(beforeSubject.getDelFlag())) {
                throw new InvalidParamException("合同标的不存在");
            }
            if (!Objects.equals(beforeSubject.getContractId(), contract.getId())) {
                throw new InvalidParamException("合同标的与合同不匹配");
            }
            // 保留服务端维护的字段（归属合同、删除标识、创建信息）
            contractsSubject.setContractId(beforeSubject.getContractId());
            contractsSubject.setDelFlag(beforeSubject.getDelFlag());
            contractsSubject.setCreatedAt(beforeSubject.getCreatedAt());
            contractsSubject.setCreatedBy(beforeSubject.getCreatedBy());
            contractsSubject.pushUpdatedInfo(currentUserId);
        }
        contractsSubjectService.saveOrUpdate(contractsSubject);

        // 4. 保存节点：新增节点或编辑节点（复用节点保存逻辑，含附件校验、变更留痕、历史版本）
        EntityValidateUtil.valid(contractSubjectSaveDTO.getSubjectNodeList());
        for (ContractCreateDTO.ContractSubjectNodeDTO subjectNodeDTO : contractSubjectSaveDTO.getSubjectNodeList()) {
            if (contract.isSystemNode() && Objects.isNull(subjectNodeDTO.getNodeId())) {
                throw new InvalidParamException(subjectNodeDTO.getNodeName() + ": 缺失nodeId");
            }
            if (!subjectNodeDTO.isAdd()) {
                RContractsSubjectNodes beforeNode = contractsSubjectNodesService.getById(subjectNodeDTO.getId());
                if (Objects.isNull(beforeNode) || DeleteFlagEnum.REMOVE.equals(beforeNode.getDelFlag())) {
                    throw new InvalidParamException("合同节点不存在");
                }
                if (!Objects.equals(beforeNode.getContractSubjectId(), contractsSubject.getId())) {
                    throw new InvalidParamException("合同节点与合同标的不匹配");
                }
            }
            subjectNodeDTO.setContractSubjectId(contractsSubject.getId());
            saveContractNode(subjectNodeDTO, currentUserId);
        }
        return CommonResponse.success(contractsSubject.getId());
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
            Map<Long, BProjects> projectMap = projectsService.list().stream()
                    .collect(Collectors.toMap(BProjects::getId, Function.identity()));
            // 部门名称映射，失败时降级为空集合（不影响合同主数据返回）
            Map<Long, String> deptMap = getDeptMap();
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
                                    BProjects project = projectMap.get(contractSubjectVO.getProjectId());
                                    contractSubjectVO.setProjectName(Objects.isNull(project) ? null : project.getProjectName());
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
                // 汇总项目编号与所属部门（取合同标的关联项目的责任部门）
                Set<String> projectNumbers = new LinkedHashSet<>();
                Set<Long> deptIdList = new LinkedHashSet<>();
                Set<String> deptNames = new LinkedHashSet<>();
                subjectList.forEach(contractSubject -> {
                    BProjects project = projectMap.get(contractSubject.getProjectId());
                    if (Objects.isNull(project)) {
                        return;
                    }
                    if (StrUtil.isNotBlank(project.getProjectNumber())) {
                        projectNumbers.add(project.getProjectNumber());
                    }
                    if (Objects.nonNull(project.getResponsibleDeptId())) {
                        deptIdList.add(project.getResponsibleDeptId());
                        String deptName = deptMap.get(project.getResponsibleDeptId());
                        if (StrUtil.isNotBlank(deptName)) {
                            deptNames.add(deptName);
                        }
                    }
                });
                contract.setProjectNumbers(new ArrayList<>(projectNumbers));
                contract.setDeptIdList(new ArrayList<>(deptIdList));
                contract.setDeptNames(new ArrayList<>(deptNames));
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
            // 保留服务端维护的字段：节点表单不包含这些字段，编辑时若不回填会被清空
            // （发票信息、确认收款金额、实际完成时间、节点状态、确认人、钉钉绑定统计、历史版本等）
            contractsSubjectNodes.setInvoiceTotal(beforeNode.getInvoiceTotal());
            contractsSubjectNodes.setCompleteNodeInvoice(beforeNode.getCompleteNodeInvoice());
            contractsSubjectNodes.setActualCompletionDate(beforeNode.getActualCompletionDate());
            contractsSubjectNodes.setTaxValidNodeAmount(beforeNode.getTaxValidNodeAmount());
            contractsSubjectNodes.setPaymentDate(beforeNode.getPaymentDate());
            contractsSubjectNodes.setPaymentInfo(beforeNode.getPaymentInfo());
            contractsSubjectNodes.setNodeStatus(beforeNode.getNodeStatus());
            contractsSubjectNodes.setDingCount(beforeNode.getDingCount());
            contractsSubjectNodes.setConfirmUserId(beforeNode.getConfirmUserId());
            contractsSubjectNodes.setHistoryInfo(beforeNode.getHistoryInfo());
            contractsSubjectNodes.pushUpdatedInfo(currentUserId);
        } else {
            contractsSubjectNodes.pushCreatedInfo(currentUserId);
        }
        contractsSubjectNodes.setContractId(contracts.getId());

        // 附件：新增可选，编辑必填（无有效 fileUrl 视为未上传）
        List<ProofFileDTO> attachments = normalizeAttachments(contractNodeSaveDTO.getAttachments());
        if (!isAdd && CollectionUtil.isEmpty(attachments)) {
            throw new InvalidParamException("编辑合同节点必须上传附件");
        }
        contractsSubjectNodes.setAttachmentInfo(toAttachmentJson(attachments));

        // 历史版本：编辑且确有变更时，把「变更前」的节点信息追加为一条历史版本
        if (!isAdd && hasNodeChanged(beforeNode, contractNodeSaveDTO, attachments)) {
            contractsSubjectNodes.setHistoryInfo(appendHistory(beforeNode, currentUserId));
        }

        contractsSubjectNodesService.calculateNodeStatusInternal(contractsSubjectNodes, contracts);

        Boolean saved = contractsSubjectNodesService.saveOrUpdate(contractsSubjectNodes);

        // 节点变更留痕（需求 §4.5.1.4 / F-CTR-12）：新增节点不记录，有实际差异时才记录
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

    @Override
    public Page<ContractNodePageVO> listContractNodePage(ContractNodePageQueryDTO page) {
        Long loginId = SpaceFusionStpUtil.getLoginId();
        // 数据范围：管理人员查全部；普通用户仅查本人作为项目负责人的项目下的节点
        boolean manager = !SpaceFusionStpUtil.isCommonUser();
        page.setProjectLeaderId(manager ? null : loginId);
        log.info("分页查询合同节点列表，登录人：{}，管理人员：{}", loginId, manager);

        // 逾期过滤：口径与列表返回的 overdue 标记保持一致（计划时间当天 18:00 之前不算逾期）
        LocalDateTime now = LocalDateTime.now();
        if (Objects.nonNull(page.getOverdue())) {
            page.setOverdueBefore(buildOverdueBefore(now));
        }

        Page<ContractNodePageVO> result = contractSubjectNodesMapper.listPage(page);
        if (Objects.isNull(result) || CollectionUtil.isEmpty(result.getRecords())) {
            return result;
        }

        // 附件解析 + 逾期标记
        result.getRecords().forEach(item -> {
            List<ProofFileDTO> attachments = JacksonUtil.jsonToList(item.getAttachmentInfo(), ProofFileDTO.class);
            item.setAttachments(CollectionUtil.isEmpty(attachments) ? Collections.emptyList() : attachments);
            item.setAttachmentInfo(null);
            // 计划时间为空视为无截止时间，不算逾期
            item.setOverdue(item.getPlannedDate() != null
                    && now.isAfter(item.getPlannedDate().atTime(18, 0)));
        });

        // 收款金额回填（含待确认占用），保证前端「剩余可收款」与后端额度校验口径一致
        fillReceiptAmount(result.getRecords());

        // 付款金额回填（含待确认占用），保证前端「剩余可付款」与后端额度校验口径一致
        fillPaymentAmount(result.getRecords());

        // 项目负责人姓名回填
        Set<Long> leaderIds = result.getRecords().stream()
                .map(ContractNodePageVO::getProjectLeaderId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (CollectionUtil.isNotEmpty(leaderIds)) {
            Map<Long, UserBasicInfoVo> userMap = getUserBasicInfoMap();
            result.getRecords().forEach(item -> {
                if (Objects.isNull(item.getProjectLeaderId())) {
                    return;
                }
                UserBasicInfoVo leader = userMap.get(item.getProjectLeaderId());
                if (Objects.nonNull(leader)) {
                    item.setProjectLeaderName(leader.getNickname());
                }
            });
        }
        return result;
    }

    /**
     * 计算逾期判定基准日期
     * <p>
     * 逾期口径：节点计划时间当天 18:00 之前不算逾期，超过 18:00 即算逾期；
     * 等价于「计划时间早于基准日期即为逾期」，其中：
     * <ul>
     *     <li>当前时间在 18:00 之前 → 基准日期为今天（今天的计划时间尚未到点，不算逾期）</li>
     *     <li>当前时间在 18:00 之后 → 基准日期为明天（今天的计划时间已过 18:00，算逾期）</li>
     * </ul>
     *
     * @param now 当前时间
     * @return 逾期判定基准日期
     */
    private LocalDate buildOverdueBefore(LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        return now.toLocalTime().isAfter(LocalTime.of(18, 0)) ? today.plusDays(1) : today;
    }

    /**
     * 回填节点收款金额（累计已收款 / 待确认收款 / 剩余可收款）
     * <p>
     * 口径与「节点收款额度校验」一致：统计该节点下全部未删除收款单（含待确认），
     * 待确认单据同样占用节点可收款额度，避免前端展示的剩余可收款金额与后端校验不一致。
     * </p>
     *
     * @param records 节点分页记录
     */
    private void fillReceiptAmount(List<ContractNodePageVO> records) {
        List<Long> nodeIds = records.stream()
                .map(ContractNodePageVO::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (CollectionUtil.isEmpty(nodeIds)) {
            return;
        }
        List<ContractNodeReceiptAmountBO> amountList = contractNodeReceiptMapper.sumAmountByNodeIds(nodeIds);
        Map<Long, ContractNodeReceiptAmountBO> amountMap = CollectionUtil.isEmpty(amountList)
                ? Collections.emptyMap()
                : amountList.stream().collect(Collectors.toMap(ContractNodeReceiptAmountBO::getContractNodeId,
                Function.identity(), (first, second) -> first));
        records.forEach(item -> {
            BigDecimal receivedAmount = BigDecimal.ZERO;
            BigDecimal pendingAmount = BigDecimal.ZERO;
            ContractNodeReceiptAmountBO amountBO = amountMap.get(item.getId());
            if (ObjectUtil.isNotNull(amountBO)) {
                receivedAmount = ObjectUtil.defaultIfNull(amountBO.getReceivedAmount(), BigDecimal.ZERO);
                pendingAmount = ObjectUtil.defaultIfNull(amountBO.getPendingAmount(), BigDecimal.ZERO);
            }
            item.setReceivedAmount(receivedAmount);
            item.setPendingReceiptAmount(pendingAmount);
            BigDecimal nodeAmount = ObjectUtil.defaultIfNull(item.getTaxNodeAmount(), BigDecimal.ZERO);
            item.setRemainingReceivableAmount(nodeAmount.subtract(receivedAmount).max(BigDecimal.ZERO));
        });
    }

    /**
     * 回填节点付款金额（累计已付款 / 待确认付款 / 剩余可付款）
     * <p>
     * 口径与「节点付款额度校验」一致：统计该节点下全部未删除付款单（含待确认），
     * 待确认单据同样占用节点可付款额度，避免前端展示的剩余可付款金额与后端校验不一致。
     * </p>
     *
     * @param records 节点分页记录
     */
    private void fillPaymentAmount(List<ContractNodePageVO> records) {
        List<Long> nodeIds = records.stream()
                .map(ContractNodePageVO::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (CollectionUtil.isEmpty(nodeIds)) {
            return;
        }
        List<ContractNodePaymentAmountBO> amountList = appropriationRequestMapper.sumAmountByNodeIds(nodeIds);
        Map<Long, ContractNodePaymentAmountBO> amountMap = CollectionUtil.isEmpty(amountList)
                ? Collections.emptyMap()
                : amountList.stream().collect(Collectors.toMap(ContractNodePaymentAmountBO::getContractNodeId,
                Function.identity(), (first, second) -> first));
        records.forEach(item -> {
            BigDecimal paidAmount = BigDecimal.ZERO;
            BigDecimal pendingAmount = BigDecimal.ZERO;
            ContractNodePaymentAmountBO amountBO = amountMap.get(item.getId());
            if (ObjectUtil.isNotNull(amountBO)) {
                paidAmount = ObjectUtil.defaultIfNull(amountBO.getPaidAmount(), BigDecimal.ZERO);
                pendingAmount = ObjectUtil.defaultIfNull(amountBO.getPendingAmount(), BigDecimal.ZERO);
            }
            item.setPaidAmount(paidAmount);
            item.setPendingPaymentAmount(pendingAmount);
            BigDecimal nodeAmount = ObjectUtil.defaultIfNull(item.getTaxNodeAmount(), BigDecimal.ZERO);
            item.setRemainingPayableAmount(nodeAmount.subtract(paidAmount).max(BigDecimal.ZERO));
        });
    }

     /**
     * 分页查询已收款 / 已付款合同节点列表（节点维度聚合收付款实绩）
     * <p>
     * 收款：以节点收款单「已确认」单据为实绩，年份按收款日期筛选；
     * 付款：以节点付款单「已确认」单据为实绩，年份按付款日期筛选。
     * </p>
     *
     * @param query 查询条件（含分页参数、合同类型、年份）
     * @return 分页结果
     */
    @Override
    public Page<ContractNodeFundPageVO> listContractNodeFundPage(ContractNodeFundPageQueryDTO query) {
        Long loginId = SpaceFusionStpUtil.getLoginId();
        // 数据范围：管理人员查全部；普通用户仅查本人作为项目负责人的项目下的节点
        boolean manager = !SpaceFusionStpUtil.isCommonUser();
        query.setProjectLeaderId(manager ? null : loginId);
        // 合同类型字面值，供 SQL 判别收款 / 付款口径
        query.setNatureValue(query.getContractNature().getValue());
        // 年份 → 起止日期区间
        if (ObjectUtil.isNotNull(query.getYear())) {
            query.setYearStart(LocalDate.of(query.getYear(), 1, 1));
            query.setYearEnd(LocalDate.of(query.getYear(), 12, 31));
        }
        log.info("分页查询已收款/已付款合同节点列表，登录人：{}，管理人员：{}，合同类型：{}，年份：{}",
                loginId, manager, query.getContractNature(), query.getYear());

        Page<ContractNodeFundPageVO> result = contractSubjectNodesMapper.listFundPage(query);
        if (Objects.isNull(result) || CollectionUtil.isEmpty(result.getRecords())) {
            return result;
        }

        // 是否足额结清：累计收/付款金额 ≥ 节点含税金额（节点金额为 0 时不判结清）
        result.getRecords().forEach(item -> {
            // 聚合列可能为空（该年份无实绩），统一归零，避免前端拿到 null
            item.setFundAmount(ObjectUtil.defaultIfNull(item.getFundAmount(), BigDecimal.ZERO));
            item.setFundTotalAmount(ObjectUtil.defaultIfNull(item.getFundTotalAmount(), BigDecimal.ZERO));
            item.setFundCount(ObjectUtil.defaultIfNull(item.getFundCount(), 0L));
            BigDecimal nodeAmount = ObjectUtil.defaultIfNull(item.getTaxNodeAmount(), BigDecimal.ZERO);
            item.setSettled(nodeAmount.compareTo(BigDecimal.ZERO) > 0
                    && CalcUtil.isGreaterEqThan(item.getFundTotalAmount(), nodeAmount));
        });

        // 项目负责人姓名回填
        Set<Long> leaderIds = result.getRecords().stream()
                .map(ContractNodeFundPageVO::getProjectLeaderId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (CollectionUtil.isNotEmpty(leaderIds)) {
            Map<Long, UserBasicInfoVo> userMap = getUserBasicInfoMap();
            result.getRecords().forEach(item -> {
                if (Objects.isNull(item.getProjectLeaderId())) {
                    return;
                }
                UserBasicInfoVo leader = userMap.get(item.getProjectLeaderId());
                if (Objects.nonNull(leader)) {
                    item.setProjectLeaderName(leader.getNickname());
                }
            });
        }
        return result;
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
            log.warn("获取用户信息失败，负责人姓名将为空：{}", e.getMessage());
            return Collections.emptyMap();
        }
    }

    private ContractVO.ContractSubjectNodeVO transNodeVo(RContractsSubjectNodes node) {
        ContractVO.ContractSubjectNodeVO nodeVO = BeanUtil.copyProperties(node, ContractVO.ContractSubjectNodeVO.class);
        nodeVO.setDingCountMap(JacksonUtil.jsonToMap(node.getDingCount(), String.class, AtomicInteger.class));
        nodeVO.setPaymentInfos(JacksonUtil.jsonToList(node.getPaymentInfo(), RContractsSubjectNodes.PaymentInfo.class));
        List<ProofFileDTO> attachments = JacksonUtil.jsonToList(node.getAttachmentInfo(), ProofFileDTO.class);
        nodeVO.setAttachments(CollectionUtil.isEmpty(attachments) ? Collections.emptyList() : attachments);
        List<ContractNodeHistoryBO> history = JacksonUtil.jsonToList(node.getHistoryInfo(), ContractNodeHistoryBO.class);
        nodeVO.setHistory(CollectionUtil.isEmpty(history) ? Collections.emptyList() : history);
        nodeVO.setTaxValidNodeAmount(CalcUtil.saveScale6(nodeVO.getPaymentInfos().stream().map(RContractsSubjectNodes.PaymentInfo::getAmount).toList()));

        return nodeVO;
    }

    /**
     * 附件清洗：过滤空地址的无效文件
     *
     * @param attachments 附件列表，可为空
     * @return 有效附件列表
     */
    private List<ProofFileDTO> normalizeAttachments(List<ProofFileDTO> attachments) {
        if (CollectionUtil.isEmpty(attachments)) {
            return Collections.emptyList();
        }
        return attachments.stream()
                .filter(Objects::nonNull)
                .filter(item -> StrUtil.isNotBlank(item.getFileUrl()))
                .peek(item -> item.setFileUrl(item.getFileUrl().trim()))
                .collect(Collectors.toList());
    }

    /**
     * 附件序列化：保存为 JSON 数组
     *
     * @param attachments 附件列表，可为空
     * @return JSON 字符串，空时返回空数组
     */
    private String toAttachmentJson(List<ProofFileDTO> attachments) {
        return CollectionUtil.isEmpty(attachments) ? ServiceUtil.EMPTY_ARRAY_JSON : JacksonUtil.toJsonString(attachments);
    }

    /**
     * 节点信息是否发生实际变更（名称 / 计划时间 / 金额 / 附件）
     *
     * @param beforeNode 变更前节点
     * @param saveDTO    本次提交值
     * @param attachments 本次提交的附件（已清洗）
     * @return 有实际差异返回 true
     */
    private boolean hasNodeChanged(RContractsSubjectNodes beforeNode,
                                   ContractCreateDTO.ContractSubjectNodeDTO saveDTO,
                                   List<ProofFileDTO> attachments) {
        if (!Objects.equals(beforeNode.getNodeName(), saveDTO.getNodeName())
                || !Objects.equals(beforeNode.getPlannedDate(), saveDTO.getPlannedDate())
                || !amountEquals(beforeNode.getTaxNodeAmount(), saveDTO.getTaxNodeAmount())) {
            return true;
        }
        String beforeAttachments = StrUtil.isBlank(beforeNode.getAttachmentInfo())
                ? ServiceUtil.EMPTY_ARRAY_JSON : beforeNode.getAttachmentInfo();
        return !Objects.equals(beforeAttachments, JacksonUtil.toJsonString(attachments));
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
     * 追加历史版本：把「变更前」的节点信息作为一条历史版本追加到数组末尾
     * <p>最多保留 {@link #NODE_HISTORY_MAX_SIZE} 条，超出丢弃最旧的版本</p>
     *
     * @param beforeNode    变更前节点
     * @param currentUserId 操作人
     * @return 历史版本 JSON 字符串
     */
    private String appendHistory(RContractsSubjectNodes beforeNode, Long currentUserId) {
        List<ContractNodeHistoryBO> historyList = JacksonUtil.jsonToList(beforeNode.getHistoryInfo(), ContractNodeHistoryBO.class);
        if (CollectionUtil.isEmpty(historyList)) {
            historyList = new ArrayList<>();
        }

        ContractNodeHistoryBO history = new ContractNodeHistoryBO();
        history.setNodeName(beforeNode.getNodeName());
        history.setPlannedDate(beforeNode.getPlannedDate());
        history.setTaxNodeAmount(beforeNode.getTaxNodeAmount());
        List<ProofFileDTO> beforeAttachments = JacksonUtil.jsonToList(beforeNode.getAttachmentInfo(), ProofFileDTO.class);
        history.setAttachments(CollectionUtil.isEmpty(beforeAttachments) ? Collections.emptyList() : beforeAttachments);
        history.setChangedBy(currentUserId);
        history.setChangedAt(LocalDateTime.now());
        historyList.add(history);

        if (historyList.size() > NODE_HISTORY_MAX_SIZE) {
            historyList = historyList.subList(historyList.size() - NODE_HISTORY_MAX_SIZE, historyList.size());
        }
        return JacksonUtil.toJsonString(historyList);
    }

    /**
     * @deprecated 前端已不再使用，节点更新统一走 {@link #saveContractNode}（含变更留痕）；
     * 本方法未写入变更记录，保留仅为兼容历史调用。
     */
    @Deprecated
    @Override
    public Boolean updateReceivableContractNode(ReceivableContractNodeUpdateDTO contractNodeUpdateDTO, Long currentUserId) {        RContractsSubjectNodes cacheNode = validNode(contractNodeUpdateDTO.getId(), ContractNatureEnum.RECEIVABLE);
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

    /**
     * 获取部门名称映射，失败时降级为空集合（不影响合同主数据返回）
     */
    private Map<Long, String> getDeptMap() {
        try {
            Map<Long, String> deptMap = spaceFusionBasicFeignService.nameMapped().getInfo();
            return Objects.isNull(deptMap) ? Collections.emptyMap() : deptMap;
        } catch (Exception e) {
            log.warn("获取部门基础信息失败，合同所属部门名称降级处理", e);
            return Collections.emptyMap();
        }
    }
}
