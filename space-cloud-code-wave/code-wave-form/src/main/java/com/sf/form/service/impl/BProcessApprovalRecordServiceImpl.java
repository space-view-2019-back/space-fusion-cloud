package com.sf.form.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.form.dao.mapper.BProcessApprovalRecordMapper;
import com.sf.form.model.dto.ProcessApprovalDetailQueryDTO;
import com.sf.form.model.dto.ProcessApprovalOperateDTO;
import com.sf.form.model.dto.ProcessApprovalQueryDTO;
import com.sf.form.model.dto.ProcessApprovalSubmitDTO;
import com.sf.form.model.dto.DingTalkProcessNodeDTO;
import com.sf.form.model.dto.DingTalkProcessNodeSubmitDTO;
import com.sf.form.model.dto.DingTalkProcessNodeSubmitPropertiesDTO;
import com.sf.form.model.entity.BProcessNodeApprovalRecord;
import com.sf.form.model.enums.NodeApprovalRecordStatusEnum;
import com.sf.form.model.vo.ProcessNodeApprovalRecordVO;
import com.sf.form.service.BProcessNodeApprovalRecordService;
import com.sf.form.model.entity.BProcessApprovalRecord;
import com.sf.form.model.enums.ProcessApprovalStatusEnum;
import com.sf.form.model.enums.ProcessBusTypeEnum;
import com.sf.form.enums.BusNodeApprovalStatusEnum;
import com.sf.form.model.vo.ProcessApprovalVO;
import com.sf.form.service.IBProcessApprovalRecordService;
import com.sf.form.service.IFlowableProcessService;
import com.sf.form.service.IBProcessDefinitionService;
import com.sf.form.service.ProcessCardMessageService;
import com.sf.form.model.vo.ProcessConfigInfo;
import com.sf.form.utils.ProcessVariableExtractor;
import com.sf.form.utils.DingTalkProcessNodeParameterExtractor;
import com.sf.form.validator.DingTalkProcessNodeValidator;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.core.exception.InvalidParamException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.task.api.Task;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.function.Function;

/**
 * <p>
 * 业务流程主表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-09-10
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BProcessApprovalRecordServiceImpl extends ServiceImpl<BProcessApprovalRecordMapper, BProcessApprovalRecord> implements IBProcessApprovalRecordService {

    @Autowired
    @Lazy
    private IFlowableProcessService flowableProcessService;
    
    @Autowired
    @Lazy
    private IBProcessDefinitionService processDefinitionService;
    
    @Autowired
    @Lazy
    private ProcessCardMessageService processCardMessageService;
    
    @Autowired
    @Lazy
    private ProcessVariableExtractor processVariableExtractor;

    @Autowired
    @Lazy
    private BProcessNodeApprovalRecordService processNodeApprovalRecordService;

    @Autowired
    @Lazy
    private DingTalkProcessNodeParameterExtractor dingTalkParameterExtractor;

    @Autowired
    @Lazy
    private DingTalkProcessNodeValidator processNodeValidator;
    
    @Autowired
    @Lazy
    private TaskService taskService;
    
    @Autowired
    @Lazy
    private RuntimeService runtimeService;

    

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<Long> submitApproval(ProcessApprovalSubmitDTO submitDTO) {
        log.info("开始提交审批流程，业务类型：{}，关联业务ID：{}", submitDTO.getBusType(), submitDTO.getRefId());

        // 校验
        submitDTO.valid();

        try {
            // 1. 获取流程配置信息
            ProcessConfigInfo processConfig = processDefinitionService.getProcessConfigByBusIdAndType(
                submitDTO.getBusId(), submitDTO.getBusType().getType());
            
            if (processConfig == null) {
                throw new RuntimeException("未找到对应的流程配置，业务ID：" + submitDTO.getRefId() + "，业务类型：" + submitDTO.getBusType());
            }

            // 2. 获取refInfo（直接使用DTO中的refInfo）
            String refInfo = submitDTO.getRefInfo();

            // 3. 创建审批记录
            BProcessApprovalRecord record = new BProcessApprovalRecord();
            record.setId(IdUtil.getSnowflakeNextId());
            record.setBusType(submitDTO.getBusType());
            record.setRefId(submitDTO.getRefId());
            record.setRefInfo(refInfo);
            record.setCreateBy(submitDTO.getCurrentUserId());
            record.setCreateAt(LocalDateTime.now());
            record.setSubmitProcessNodeInfo(JacksonUtil.toJsonString(submitDTO.getProcessNodeConfigList()));
            record.setBusId(submitDTO.getBusId());
            
            // 4. 构建流程变量（从流程配置中提取必要参数，包含审批记录ID）
            Map<String, Object> processVariables = buildProcessVariables(submitDTO, processConfig, record);
            record.setSubmitVariablesInfo(JacksonUtil.toJsonString(processVariables));
            
            // 生成审批编号
            record.setApprovalNo(generateApprovalNumber(submitDTO.getBusType()));
            
            // 5. 从流程定义中获取并组装全部参数
            if (StringUtils.hasText(processConfig.getProcessJson())) {
                log.info("开始解析流程定义JSON并提取所有节点参数");
                
                // 解析流程JSON
                DingTalkProcessNodeDTO processNodeConfig = parseProcessJson(processConfig.getProcessJson());
                
                // 将除condition类型外的所有节点转换为DingTalkProcessNodeSubmitDTO列表
                List<DingTalkProcessNodeSubmitDTO> allProcessNodeConfigList = convertToSubmitDtoList(processNodeConfig);
                
                // 合并主表和子表数据
//                Map<String, Object> formData = buildFormData(submitDTO);
                
                // 使用processNodeValidator提取所有流程变量
                Map<String, Object> allVariables = processNodeValidator.extractVariablesFromNodeList(
                    allProcessNodeConfigList, null);
                
                // 将allVariables转换为JSON并设置到record.originalVariablesInfo
                record.setOriginalVariablesInfo(JacksonUtil.toJsonString(allVariables));
                
                // 将allVariables里面有，但是processVariables没有的数据，put进processVariables里面
                // 注意processVariables里面原来有的数据不能覆盖
                Map<String, Object> mergedProcessVariables = processVariables;
                for (Map.Entry<String, Object> entry : allVariables.entrySet()) {
                    String key = entry.getKey();
                    Object value = entry.getValue();
                    // 只有当processVariables中不存在该key时，才添加
                    if (!mergedProcessVariables.containsKey(key)) {
                        mergedProcessVariables.put(key, value);
                        log.debug("从流程定义中补充变量: {} = {}", key, value);
                    }
                }
                
                // 将合并后的processVariables转成json然后set到record.actualSubmitVariablesInfo
                record.setActualSubmitVariablesInfo(JacksonUtil.toJsonString(mergedProcessVariables));
                
                log.info("流程定义参数提取完成，共提取{}个节点，{}个变量，合并后实际提交变量{}个", 
                    allProcessNodeConfigList.size(), allVariables.size(), mergedProcessVariables.size());
            } else {
                // 如果没有流程JSON，直接使用processVariables
//                record.setActualSubmitVariablesInfo(JacksonUtil.toJsonString(processVariables));
                log.info("无流程定义JSON，使用基础流程变量，共{}个", processVariables.size());
                throw new InvalidParamException("无流程定义JSON，请检查流程定义");
            }
            
            // 设置初始状态
            record.setStatus(Boolean.TRUE.equals(submitDTO.getIsDraft()) ?
                           ProcessApprovalStatusEnum.DRAFT : ProcessApprovalStatusEnum.STARTED);
            
            // 构建并存储卡片数据
            String cardDataInfo = buildCardDataInfo(record, processConfig, "PROCESS_STARTED", "流程已启动");
            record.setCardDataInfo(cardDataInfo);

            this.save(record);

            // 5. 如果不是草稿模式，使用事务同步在事务提交后启动Flowable流程
            try {
                if (!Boolean.TRUE.equals(submitDTO.getIsDraft())) {
                    // 使用事务同步，确保在业务事务提交后再启动Flowable流程
                    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            try {
                                log.info("事务提交后开始启动Flowable流程，审批记录ID：{}", record.getId());

                                // 启动Flowable流程
                                String processInstanceId = flowableProcessService.startProcess(
                                        record.getId(),
                                        submitDTO.getBusId(),  // 使用refId作为busId查询流程配置
                                        submitDTO.getBusType().getType(), // 添加busType参数，转换为Integer
                                        processVariables  // 使用提取的流程变量
                                );

                                // 更新流程实例ID
                                record.setProcessInstanceId(processInstanceId);
                                record.setStatus(ProcessApprovalStatusEnum.IN_PROGRESS);
                                BProcessApprovalRecordServiceImpl.this.updateById(record);

                                log.info("Flowable流程启动成功，审批记录ID：{}，流程实例ID：{}", record.getId(), processInstanceId);

                            } catch (Exception e) {
                                log.error("启动Flowable流程失败，审批记录ID：{}", record.getId(), e);
                                // 这里可以考虑记录失败状态或者发送告警
                                throw e;
                            }
                        }
                    });
                }
            } catch (Exception e) {
                log.error("事务同步失败，审批记录ID：{}", record.getId(), e);
                // 这里可以考虑记录失败状态或者发送告警
                // 删除数据
                this.removeById(record);
                return CommonResponse.error("提交审批流程失败: " + e.getMessage());
            }

            log.info("审批流程提交成功，记录ID：{}，流程实例ID：{}", record.getId(), record.getProcessInstanceId());
            return CommonResponse.success(record.getId());

        } catch (Exception e) {
            log.error("提交审批流程失败", e);
            return CommonResponse.error("提交审批流程失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean processApproval(ProcessApprovalOperateDTO operateDTO) {
        log.info("开始处理审批操作，记录ID：{}，操作类型：{}", 
                operateDTO.getApprovalRecordId(), operateDTO.getOperationType());

        try {
            // 1. 查询审批记录
            BProcessApprovalRecord record = this.getById(operateDTO.getApprovalRecordId());
            if (record == null) {
                throw new RuntimeException("审批记录不存在");
            }

            // 2. 验证操作权限和状态
            validateOperationPermission(record, operateDTO);

            // 3. 准备流程变量，添加busNodeApprovalStatus
            Map<String, Object> processVariables = operateDTO.getProcessVariables();
            if (processVariables == null) {
                processVariables = new HashMap<>();
            }
            
            // 根据操作类型设置busNodeApprovalStatus
            BusNodeApprovalStatusEnum busNodeApprovalStatus = determineBusNodeApprovalStatus(operateDTO.getOperationType());
            processVariables.put("busNodeApprovalStatus", busNodeApprovalStatus.getStatus());

            // 4. 记录节点审批状态
            recordNodeApprovalStatus(record, operateDTO, busNodeApprovalStatus);

            // 4. 执行Flowable操作
            boolean result = flowableProcessService.processTask(
                    record.getProcessInstanceId(),
                operateDTO.getTaskId(),
                operateDTO.getOperationType(),
                operateDTO.getComment(),
                processVariables
            );

            if (result) {
                
                // 5. 更新审批记录状态（Flowable回调会处理）
                
                // 6. 审批操作通知由 Flowable 监听器自动处理
                
                log.info("审批操作处理成功");
                return true;
            } else {
                log.warn("审批操作处理失败");
                return false;
            }

        } catch (Exception e) {
            log.error("处理审批操作失败", e);
            throw new RuntimeException("处理审批操作失败: " + e.getMessage(), e);
        }
    }

    /**
     * 根据操作类型确定业务节点审批状态
     * 
     * @param operationType 操作类型
     * @return 业务节点审批状态
     */
    private BusNodeApprovalStatusEnum determineBusNodeApprovalStatus(String operationType) {
        if (operationType == null) {
            return BusNodeApprovalStatusEnum.PENDING;
        }
        
        switch (operationType.toUpperCase()) {
            case "APPROVE":
                return BusNodeApprovalStatusEnum.APPROVED;
            case "REJECT":
                return BusNodeApprovalStatusEnum.REJECTED;
            case "ROLLBACK":
                return BusNodeApprovalStatusEnum.ROLLBACK;
            case "CANCEL":
                return BusNodeApprovalStatusEnum.CANCELLED;
            default:
                return BusNodeApprovalStatusEnum.PENDING;
        }
    }

    @Override
    public IPage<ProcessApprovalVO> queryApprovalPage(ProcessApprovalQueryDTO queryDTO) {
        log.info("开始分页查询审批记录，查询条件：{}", queryDTO);

        // 1. 构建查询条件
        LambdaQueryWrapper<BProcessApprovalRecord> wrapper = new LambdaQueryWrapper<>();
        
        if (queryDTO.getBusType() != null) {
            wrapper.eq(BProcessApprovalRecord::getBusType, queryDTO.getBusType());
        }
        
        if (queryDTO.getRefId() != null) {
            wrapper.eq(BProcessApprovalRecord::getRefId, queryDTO.getRefId());
        }
        
        if (StringUtils.hasText(queryDTO.getProcessInstanceId())) {
            wrapper.eq(BProcessApprovalRecord::getProcessInstanceId, queryDTO.getProcessInstanceId());
        }
        
        if (!CollectionUtils.isEmpty(queryDTO.getStatusList())) {
            wrapper.in(BProcessApprovalRecord::getStatus, queryDTO.getStatusList());
        }
        
        if (queryDTO.getCreateBy() != null) {
            wrapper.eq(BProcessApprovalRecord::getCreateBy, queryDTO.getCreateBy());
        }

        if (Boolean.TRUE.equals(queryDTO.getMyApplication())) {
            wrapper.eq(BProcessApprovalRecord::getCreateBy, SpaceFusionStpUtil.getLoginId());
        }

        // 新增：我的待办查询逻辑
        if (Boolean.TRUE.equals(queryDTO.getMyTasks())) {
            Long currentUserId = SpaceFusionStpUtil.getLoginId();
            log.info("查询当前用户的待办任务，用户ID：{}", currentUserId);
            
            try {
                // 1. 通过Flowable查询分配给当前用户的活动任务
                List<Task> tasks = taskService.createTaskQuery()
                        .taskAssignee(currentUserId.toString())
                        .active()
                        .list();
                
                if (tasks.isEmpty()) {
                    // 如果没有待办任务，返回空结果
                    Page<BProcessApprovalRecord> emptyPage = new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize());
                    return emptyPage.convert(this::convertToVO);
                }
                
                // 2. 提取流程实例ID列表
                List<String> processInstanceIds = tasks.stream()
                        .map(Task::getProcessInstanceId)
                        .distinct()
                        .collect(Collectors.toList());
                
                log.info("找到{}个待办任务，涉及{}个流程实例", tasks.size(), processInstanceIds.size());
                
                // 3. 根据流程实例ID查询审批记录（包含完整的refInfo业务上下文）
                wrapper.in(BProcessApprovalRecord::getProcessInstanceId, processInstanceIds);
                
            } catch (Exception e) {
                log.error("查询用户待办任务失败，用户ID：{}", currentUserId, e);
                // 查询失败时返回空结果
                Page<BProcessApprovalRecord> emptyPage = new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize());
                return emptyPage.convert(this::convertToVO);
            }
        }

        if (queryDTO.getCreateStartTime() != null) {
            wrapper.ge(BProcessApprovalRecord::getCreateAt, queryDTO.getCreateStartTime());
        }

        if (queryDTO.getCreateEndTime() != null) {
            wrapper.le(BProcessApprovalRecord::getCreateAt, queryDTO.getCreateEndTime());
        }

        // 排序
        wrapper.orderByDesc(BProcessApprovalRecord::getCreateAt);

        // 2. 执行分页查询
        Page<BProcessApprovalRecord> page = new Page<>(queryDTO.getPageNum(), queryDTO.getPageSize());
        IPage<BProcessApprovalRecord> recordPage = this.page(page, wrapper);

        // 3. 转换为VO
        IPage<ProcessApprovalVO> voPage = recordPage.convert(this::convertToVO);

        log.info("分页查询审批记录完成，总记录数：{}", voPage.getTotal());
        return voPage;
    }

    @Override
    public ProcessApprovalVO getApprovalDetail(ProcessApprovalDetailQueryDTO queryDTO) {
        log.info("开始获取审批详情，记录ID：{}", queryDTO);
        Long refId = queryDTO.getRefId();
        Long approvalRecordId = queryDTO.getApprovalRecordId();
        BProcessApprovalRecord record = null;
        if(Objects.nonNull(refId)){
            record = this.lambdaQuery().eq(BProcessApprovalRecord::getRefId, refId).one();
        }
        if(Objects.nonNull(approvalRecordId)){
            record = this.getById(approvalRecordId);
        }

        if (record == null) {
            throw new RuntimeException("审批记录不存在");
        }

        ProcessApprovalVO vo = convertToVO(record);
        
        // 获取审批历史记录
        if (StringUtils.hasText(record.getProcessInstanceId())) {
            vo.setApprovalHistory(flowableProcessService.getProcessHistory(record.getProcessInstanceId()));
            
            // 获取当前节点完整信息（优化：一次查询获取所有信息）
            Map<String, Object> currentNodeInfo = flowableProcessService.getCurrentNodeInfo(record.getProcessInstanceId());
            vo.setCurrentNodeName((String) currentNodeInfo.get("nodeName"));
            vo.setCurrentTaskId((String) currentNodeInfo.get("taskId"));
            vo.setCurrentBpmnNodeId((String) currentNodeInfo.get("bpmnNodeId"));
            vo.setCurrentApprovers((List<ProcessApprovalVO.UserSimpleInfo>) currentNodeInfo.get("approvers"));
            
            // 构建节点执行状态列表
//            List<ProcessApprovalVO.ProcessNodeExecutionVO> nodeExecutionList = buildNodeExecutionStatus(record);
//            List<ProcessNodeApprovalRecordVO>
            List<BProcessNodeApprovalRecord> bProcessNodeApprovalRecordList = processNodeApprovalRecordService.getNodeApprovalRecords(record.getProcessInstanceId());

            List<ProcessNodeApprovalRecordVO> processNodeApprovalRecordVoList = null;
            if(CollectionUtil.isNotEmpty(bProcessNodeApprovalRecordList)){
                // bProcessNodeApprovalRecordList copyBean 变成ProcessNodeApprovalRecordVOList
                processNodeApprovalRecordVoList = bProcessNodeApprovalRecordList.stream().map(bProcessNodeApprovalRecord -> {
                    ProcessNodeApprovalRecordVO processNodeApprovalRecordVO = new ProcessNodeApprovalRecordVO();
                    BeanUtil.copyProperties(bProcessNodeApprovalRecord, processNodeApprovalRecordVO);
                    return processNodeApprovalRecordVO;
                }).toList();
            } else {
                processNodeApprovalRecordVoList = new ArrayList<>();
            }
            vo.setProcessNodeApprovalRecordVoList(processNodeApprovalRecordVoList);
        }

        log.info("获取审批详情成功");
        return vo;
    }

    /**
     * 构建节点执行状态列表
     */
    private List<ProcessApprovalVO.ProcessNodeExecutionVO> buildNodeExecutionStatus(BProcessApprovalRecord record) {
        List<ProcessApprovalVO.ProcessNodeExecutionVO> nodeExecutionList = new ArrayList<>();
        
        if (!StringUtils.hasText(record.getSubmitProcessNodeInfo())) {
            return nodeExecutionList;
        }
        
        try {
            // 解析用户提交的节点信息
            List<DingTalkProcessNodeSubmitDTO> submittedNodes = parseSubmittedNodes(record.getSubmitProcessNodeInfo());
            
            // 获取节点审批记录
            List<BProcessNodeApprovalRecord> nodeApprovalRecords = 
                processNodeApprovalRecordService.getNodeApprovalRecords(record.getProcessInstanceId());
            
            // 构建审批记录映射
            Map<String, BProcessNodeApprovalRecord> approvalRecordMap = nodeApprovalRecords.stream()
                .collect(Collectors.toMap(
                    BProcessNodeApprovalRecord::getBpmnNodeId,
                    Function.identity(),
                    (existing, replacement) -> replacement
                ));
            
            // 获取当前活动节点
            String currentBpmnNodeId = null;
            Map<String, Object> currentNodeInfo = flowableProcessService.getCurrentNodeInfo(record.getProcessInstanceId());
            if (currentNodeInfo != null) {
                currentBpmnNodeId = (String) currentNodeInfo.get("bpmnNodeId");
            }
            
            // 遍历用户提交的节点，构建执行状态
            for (DingTalkProcessNodeSubmitDTO submittedNode : submittedNodes) {
                ProcessApprovalVO.ProcessNodeExecutionVO nodeExecution = new ProcessApprovalVO.ProcessNodeExecutionVO();
                
                // 设置钉钉节点信息
                nodeExecution.setDingTalkNodeId(submittedNode.getNodeId());
                nodeExecution.setDingTalkNodeName(submittedNode.getName());
                nodeExecution.setDingTalkNodeType(submittedNode.getType().name());
                
                // 根据节点类型生成BPMN节点ID
                String bpmnNodeId = generateBpmnNodeIdFromDingTalk(submittedNode);
                nodeExecution.setBpmnNodeId(bpmnNodeId);
                
                // 判断是否为当前节点
                nodeExecution.setIsCurrentNode(bpmnNodeId != null && bpmnNodeId.equals(currentBpmnNodeId));
                
                // 查找审批记录
                BProcessNodeApprovalRecord approvalRecord = approvalRecordMap.get(bpmnNodeId);
                if (approvalRecord != null) {
                    // 节点已处理
                    nodeExecution.setExecutionStatus(ProcessApprovalVO.ProcessNodeExecutionStatusEnum.COMPLETED);
//                    nodeExecution.setApprovalStatus(BusNodeApprovalStatusEnum.valueOf(approvalRecord.getApprovalStatus()));
                    nodeExecution.setHandler(approvalRecord.getApproverName());
                    nodeExecution.setHandleTime(approvalRecord.getApprovalTime());
                    nodeExecution.setComment(approvalRecord.getApprovalComment());
                } else if (nodeExecution.getIsCurrentNode()) {
                    // 当前节点
                    nodeExecution.setExecutionStatus(ProcessApprovalVO.ProcessNodeExecutionStatusEnum.PROCESSING);
                    nodeExecution.setApprovalStatus(BusNodeApprovalStatusEnum.PENDING);
                } else {
                    // 未到达的节点
                    nodeExecution.setExecutionStatus(ProcessApprovalVO.ProcessNodeExecutionStatusEnum.NOT_STARTED);
                    nodeExecution.setApprovalStatus(BusNodeApprovalStatusEnum.PENDING);
                }
                
                nodeExecutionList.add(nodeExecution);
            }
            
        } catch (Exception e) {
            log.warn("构建节点执行状态失败，流程实例ID：{}", record.getProcessInstanceId(), e);
        }
        
        return nodeExecutionList;
    }

    /**
     * 解析用户提交的节点信息
     */
    private List<DingTalkProcessNodeSubmitDTO> parseSubmittedNodes(String submitProcessNodeInfo) {
        if (!StringUtils.hasText(submitProcessNodeInfo)) {
            return new ArrayList<>();
        }
        
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            return objectMapper.readValue(submitProcessNodeInfo, 
                objectMapper.getTypeFactory().constructCollectionType(List.class, DingTalkProcessNodeSubmitDTO.class));
        } catch (Exception e) {
            log.warn("解析用户提交的节点信息失败：{}", e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * 根据钉钉节点信息生成BPMN节点ID
     * 规则：节点类型前缀 + 钉钉节点ID
     */
    private String generateBpmnNodeIdFromDingTalk(DingTalkProcessNodeSubmitDTO node) {
        String prefix = switch (node.getType()) {
            case START -> "StartEvent_";
            case APPROVER -> "UserTask_";
            case ROUTE -> "Gateway_";
            case NOTIFIER -> "ServiceTask_";
            case AUDIT -> "UserTask_";
            default -> "Task_";
        };
        
        return prefix + node.getNodeId().replaceAll("[^a-zA-Z0-9]", "_");
    }

    /**
     * 记录节点审批状态
     */
    private void recordNodeApprovalStatus(BProcessApprovalRecord record, ProcessApprovalOperateDTO operateDTO, 
                                        BusNodeApprovalStatusEnum busNodeApprovalStatus) {
        try {
            // 获取当前节点信息
            Map<String, Object> currentNodeInfo = flowableProcessService.getCurrentNodeInfo(record.getProcessInstanceId());
            if (currentNodeInfo == null) {
                log.warn("无法获取当前节点信息，跳过节点审批状态记录");
                return;
            }
            
            String bpmnNodeId = (String) currentNodeInfo.get("bpmnNodeId");
            String nodeName = (String) currentNodeInfo.get("nodeName");
            
            if (bpmnNodeId == null || nodeName == null) {
                log.warn("当前节点信息不完整，跳过节点审批状态记录");
                return;
            }
            
            // 解析钉钉节点ID（从BPMN节点ID中提取）
            String dingTalkNodeId = extractDingTalkNodeIdFromBpmn(bpmnNodeId);
            
            // 转换审批状态
            NodeApprovalRecordStatusEnum nodeApprovalStatus = convertToNodeApprovalStatus(busNodeApprovalStatus);
            
            // 获取审批人信息（从当前登录用户获取）
            Long currentUserId = SpaceFusionStpUtil.getLoginId();
            String approverId = currentUserId != null ? currentUserId.toString() : null;
            String approverName = getCurrentUserName();
            
            // 记录节点审批状态
            processNodeApprovalRecordService.recordNodeApproval(
                record.getProcessInstanceId(),
                bpmnNodeId,
                dingTalkNodeId,
                nodeName,
                "USER_TASK",
                nodeApprovalStatus,
                approverId,
                approverName,
                operateDTO.getComment()
            );
            
            log.info("节点审批状态记录成功 - 流程实例ID: {}, BPMN节点ID: {}, 审批状态: {}", 
                    record.getProcessInstanceId(), bpmnNodeId, nodeApprovalStatus.getStatus());
                    
        } catch (Exception e) {
            log.warn("记录节点审批状态失败，流程实例ID：{}", record.getProcessInstanceId(), e);
        }
    }

    /**
     * 从BPMN节点ID中提取钉钉节点ID
     */
    private String extractDingTalkNodeIdFromBpmn(String bpmnNodeId) {
        if (bpmnNodeId == null) {
            return null;
        }
        
        // 移除前缀，提取原始节点ID
        String[] prefixes = {"UserTask_", "ServiceTask_", "Gateway_", "StartEvent_", "Task_"};
        for (String prefix : prefixes) {
            if (bpmnNodeId.startsWith(prefix)) {
                return bpmnNodeId.substring(prefix.length());
            }
        }
        
        return bpmnNodeId;
    }

    /**
     * 转换业务节点审批状态为节点审批状态
     */
    private NodeApprovalRecordStatusEnum convertToNodeApprovalStatus(BusNodeApprovalStatusEnum busNodeApprovalStatus) {
        if (busNodeApprovalStatus == null) {
            return NodeApprovalRecordStatusEnum.PENDING;
        }
        
        switch (busNodeApprovalStatus) {
            case APPROVED:
                return NodeApprovalRecordStatusEnum.APPROVED;
            case REJECTED:
            case AUTO_REJECTED:
                return NodeApprovalRecordStatusEnum.REJECTED;
            case CANCELLED:
            case ROLLBACK:
                return NodeApprovalRecordStatusEnum.SKIPPED;
            default:
                return NodeApprovalRecordStatusEnum.PENDING;
        }
    }

    /**
     * 获取当前用户名
     */
    private String getCurrentUserName() {
        try {
            // 这里可以根据实际需求从用户服务获取用户名
            // 暂时返回默认值
            return "当前用户";
        } catch (Exception e) {
            log.warn("获取当前用户名失败", e);
            return "未知用户";
        }
    }

    @Override
    public BProcessApprovalRecord getByProcessInstanceId(String processInstanceId) {
        LambdaQueryWrapper<BProcessApprovalRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BProcessApprovalRecord::getProcessInstanceId, processInstanceId);
        return this.getOne(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatusByProcessInstanceId(String processInstanceId, ProcessApprovalStatusEnum status, Long operatorId) {
        log.info("Flowable回调更新审批状态，流程实例ID：{}，新状态：{}", processInstanceId, status);

        LambdaQueryWrapper<BProcessApprovalRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BProcessApprovalRecord::getProcessInstanceId, processInstanceId);
        
        BProcessApprovalRecord record = new BProcessApprovalRecord();
        record.setStatus(status);
        record.setUpdateBy(operatorId);
        record.setUpdateAt(LocalDateTime.now());
        
        this.update(record, wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean cancelApproval(Long id, String reason) {
        log.info("开始撤销审批流程，记录ID：{}，理由：{}", id, reason);

        BProcessApprovalRecord record = this.getById(id);
        if (record == null) {
            throw new RuntimeException("审批记录不存在");
        }

        if (!record.getStatus().canCancel()) {
            throw new RuntimeException("当前状态不允许撤销");
        }

        try {
            // 1. 取消Flowable流程
            if (StringUtils.hasText(record.getProcessInstanceId())) {
                flowableProcessService.cancelProcess(record.getProcessInstanceId(), reason);
            }

            // 2. 更新记录状态
            record.setStatus(ProcessApprovalStatusEnum.CANCELLED);
            record.setUpdateBy(SpaceFusionStpUtil.getLoginId());
            record.setUpdateAt(LocalDateTime.now());
            this.updateById(record);

            // 3. 流程取消通知由 Flowable 监听器自动处理

            log.info("撤销审批流程成功");
            return true;

        } catch (Exception e) {
            log.error("撤销审批流程失败", e);
            throw new RuntimeException("撤销审批流程失败: " + e.getMessage(), e);
        }
    }

    @Override
    public Boolean suspendApproval(Long id, String reason) {
        // TODO: 实现暂停逻辑
        return true;
    }

    @Override
    public Boolean resumeApproval(Long id, String reason) {
        // TODO: 实现恢复逻辑
        return true;
    }

    @Override
    public Long getMyPendingTaskCount(Long userId) {
        // TODO: 调用Flowable服务获取待办任务数量
        return flowableProcessService.getPendingTaskCount(userId);
    }

    @Override
    public Map<ProcessApprovalStatusEnum, Long> getMyApplicationStatistics(Long userId) {
        // TODO: 实现我的申请统计
        return new HashMap<>();
    }



    /**
     * 构建流程变量
     * 从流程配置中提取必要参数，并从主表子表数据中获取对应值
     * 支持钉钉流程节点配置的参数提取
     */
    private Map<String, Object> buildProcessVariables(ProcessApprovalSubmitDTO submitDTO, ProcessConfigInfo processConfig, BProcessApprovalRecord record) {
        Map<String, Object> variables = new HashMap<>();
        
        // 1. 添加基础流程变量
        variables.put("initiator", submitDTO.getCurrentUserId());
        variables.put("initiatorDept", getCurrentUserDept(submitDTO.getCurrentUserId()));
        variables.put("busType", submitDTO.getBusType().getType());
        variables.put("refId", submitDTO.getRefId());
        
        // 2. 添加审批记录ID作为流程变量（关键修改）
        variables.put("approvalRecordBusId", record.getId());
        
        // 3. 如果提供了钉钉流程节点配置，优先使用钉钉配置提取参数
        if (ProcessBusTypeEnum.LOW_CODE_BUSINESS.equals(submitDTO.getBusType())) {
            log.info("使用钉钉流程节点配置提取参数");
            
            // 合并主表和子表数据
            Map<String, Object> formData = buildFormData(submitDTO);
            
            // 使用节点列表配置
            if (CollectionUtil.isNotEmpty(submitDTO.getProcessNodeConfigList())) {
                log.info("使用钉钉流程节点列表配置，节点数量：{}", submitDTO.getProcessNodeConfigList().size());
                
                // 校验节点列表配置
                processNodeValidator.validateProcessNodeConfigList(submitDTO.getProcessNodeConfigList(), processConfig);
                log.info("钉钉流程节点列表配置校验通过");
                
                // 从节点列表提取流程变量
                Map<String, Object> dingTalkVariables = processNodeValidator.extractVariablesFromNodeList(
                    submitDTO.getProcessNodeConfigList(), formData);
                
                variables.putAll(dingTalkVariables);
                // 表的数据已经在buildFormData全都转换好了，所以这里不需要再处理，直接追加
                variables.putAll(formData);
                log.info("钉钉流程节点列表配置提取到{}个流程变量", dingTalkVariables.size());
            } else {
                throw new InvalidParamException("钉钉流程节点配置不能为空");
            }
        }
        
        // 4. 添加其他必要的流程变量
        if (StringUtils.hasText(submitDTO.getReason())) {
            variables.put("reason", submitDTO.getReason());
        }
        if (submitDTO.getUrgencyLevel() != null) {
            variables.put("urgencyLevel", submitDTO.getUrgencyLevel());
        }
        if (submitDTO.getCcUserIds() != null && !submitDTO.getCcUserIds().isEmpty()) {
            variables.put("ccUserIds", submitDTO.getCcUserIds());
        }
        
        // 5. 设置初始业务节点审批状态
        variables.put("busNodeApprovalStatus", BusNodeApprovalStatusEnum.PENDING.getStatus());
        
        log.info("构建流程变量完成，共{}个变量，包含审批记录ID：{}", variables.size(), record.getId());
        return variables;
    }

    /**
     * 获取当前用户部门ID
     * TODO: 实现获取用户部门信息的逻辑
     */
    private String getCurrentUserDept(Long userId) {
        // TODO: 调用用户服务获取用户部门信息
        // 暂时返回默认值
        return "default_dept";
    }

    /**
     * 判断是否为系统字段
     */
    private boolean isSystemField(String fieldName) {
        Set<String> systemFields = Set.of(
            "id", "main_id", "create_time", "update_time", "create_by", "update_by", 
            "del_flag", "user_id"
        );
        return systemFields.contains(fieldName);
    }

    /**
     * 构建表单数据
     */
    private Map<String, Object> buildFormData(ProcessApprovalSubmitDTO submitDTO) {
        Map<String, Object> formData = new HashMap<>();
        
        // 添加主表数据
        if (submitDTO.getMainTableData() != null) {
            formData.putAll(submitDTO.getMainTableData());
        }
        
        // 添加子表数据：将子表中的每个字段的值列表作为独立的流程变量
        // 例如：子表dyn_sub_1有字段field1、field2，则生成变量field1=[val1_1, val1_2]、field2=[val2_1, val2_2]
        if (submitDTO.getSubTableData() != null && !submitDTO.getSubTableData().isEmpty()) {
            for (Map.Entry<String, List<Map<String, Object>>> subTableEntry : submitDTO.getSubTableData().entrySet()) {
                List<Map<String, Object>> subTableRows = subTableEntry.getValue();
                
                if (!CollectionUtils.isEmpty(subTableRows)) {
                    // 获取子表中的所有字段名
                    Set<String> fieldNames = subTableRows.get(0).keySet();
                    
                    // 为每个字段创建一个值列表
                    for (String fieldName : fieldNames) {
                        // 跳过系统字段
                        if (isSystemField(fieldName)) {
                            continue;
                        }
                        
                        // 提取该字段在所有行中的值列表
                        List<Object> fieldValues = subTableRows.stream()
                            .map(row -> row.get(fieldName))
                            .collect(java.util.stream.Collectors.toList());
                        
                        // 将字段值列表作为流程变量
                        formData.put(fieldName, fieldValues);
                        log.debug("添加子表字段流程变量: {} = {}", fieldName, fieldValues);
                    }
                }
            }
        }
        
        return formData;
    }

    /**
     * 解析流程JSON配置
     */
    private DingTalkProcessNodeDTO parseProcessJson(String processJson) {
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            return objectMapper.readValue(processJson, DingTalkProcessNodeDTO.class);
        } catch (Exception e) {
            log.error("解析流程JSON配置失败", e);
            throw new RuntimeException("解析流程JSON配置失败: " + e.getMessage(), e);
        }
    }

    /**
     * 验证操作权限
     */
    private void validateOperationPermission(BProcessApprovalRecord record, ProcessApprovalOperateDTO operateDTO) {
        // TODO: 实现权限验证逻辑
        // 1. 验证操作人是否为当前任务的处理人
        // 2. 验证当前状态是否允许该操作
        // 3. 验证业务规则
    }

    /**
     * 转换为VO对象
     */
    private ProcessApprovalVO convertToVO(BProcessApprovalRecord record) {
        ProcessApprovalVO vo = new ProcessApprovalVO();
        vo.setId(record.getId());
        vo.setBusType(record.getBusType());
        vo.setBusTypeDesc(record.getBusType().getDesc());
        vo.setRefId(record.getRefId());
        vo.setProcessInstanceId(record.getProcessInstanceId());
        vo.setStatus(record.getStatus());
        vo.setStatusDesc(record.getStatus().getDesc());
        vo.setCreateAt(record.getCreateAt());
        vo.setUpdateAt(record.getUpdateAt());
        vo.setSubmitProcessNodeInfo(record.getSubmitProcessNodeInfo());

        // 解析refInfo
        if (StringUtils.hasText(record.getRefInfo())) {
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> refInfo = JacksonUtil.parseObject(record.getRefInfo(), Map.class);
                vo.setRefData(refInfo);
                
                // 提取表单设计JSON和数据JSON
                if (refInfo.containsKey("formDesignJson")) {
                    vo.setFormDesignJson((String) refInfo.get("formDesignJson"));
                }
                if (refInfo.containsKey("formDataJson")) {
                    vo.setFormDataJson((String) refInfo.get("formDataJson"));
                }
                if (refInfo.containsKey("reason")) {
                    vo.setReason((String) refInfo.get("reason"));
                }
                if (refInfo.containsKey("urgencyLevel")) {
                    vo.setUrgencyLevel((Integer) refInfo.get("urgencyLevel"));
                }
                
                // 设置紧急程度描述
                Integer urgencyLevel = vo.getUrgencyLevel();
                if (urgencyLevel != null) {
                    switch (urgencyLevel) {
                        case 1: vo.setUrgencyLevelDesc("普通"); break;
                        case 2: vo.setUrgencyLevelDesc("紧急"); break;
                        case 3: vo.setUrgencyLevelDesc("非常紧急"); break;
                        default: vo.setUrgencyLevelDesc("普通"); break;
                    }
                }
                
            } catch (Exception e) {
                log.warn("解析refInfo失败，记录ID：{}", record.getId(), e);
            }
        }

        // 设置业务节点审批状态
        vo.setBusNodeApprovalStatus(getBusNodeApprovalStatusFromProcess(record));

        // 设置操作权限
        vo.setCanCancel(record.getStatus().canCancel());
        vo.setCanOperate(isCurrentUserCanOperate(record));

        return vo;
    }

    /**
     * 从流程变量中获取业务节点审批状态
     * 
     * @param record 审批记录
     * @return 业务节点审批状态枚举
     */
    private BusNodeApprovalStatusEnum getBusNodeApprovalStatusFromProcess(BProcessApprovalRecord record) {
        try {
            // 1. 优先从流程实例变量中获取
            if (StringUtils.hasText(record.getProcessInstanceId())) {
                Map<String, Object> processVariables = runtimeService.getVariables(record.getProcessInstanceId());
                if (processVariables != null && processVariables.containsKey("busNodeApprovalStatus")) {
                    String statusStr = (String) processVariables.get("busNodeApprovalStatus");
                    if (StringUtils.hasText(statusStr)) {
                        return BusNodeApprovalStatusEnum.fromStatus(statusStr);
                    }
                }
            }
            
/*            // 2. 从提交的流程变量中获取（兜底方案）
            if (StringUtils.hasText(record.getActualSubmitVariablesInfo())) {
                @SuppressWarnings("unchecked")
                Map<String, Object> submitVariables = JacksonUtil.parseObject(record.getActualSubmitVariablesInfo(), Map.class);
                if (submitVariables != null && submitVariables.containsKey("busNodeApprovalStatus")) {
                    String statusStr = (String) submitVariables.get("busNodeApprovalStatus");
                    if (StringUtils.hasText(statusStr)) {
                        return BusNodeApprovalStatusEnum.fromStatus(statusStr);
                    }
                }
            }
            
            // 3. 根据审批记录状态推断（最后兜底）
            return inferBusNodeApprovalStatusFromRecordStatus(record.getStatus());*/
            return null;
            
        } catch (Exception e) {
            log.warn("获取业务节点审批状态失败，记录ID：{}，使用默认状态", record.getId(), e);
            return BusNodeApprovalStatusEnum.PENDING;
        }
    }

    /**
     * 根据审批记录状态推断业务节点审批状态
     * 
     * @param status 审批记录状态
     * @return 业务节点审批状态
     */
    private BusNodeApprovalStatusEnum inferBusNodeApprovalStatusFromRecordStatus(ProcessApprovalStatusEnum status) {
        if (status == null) {
            return BusNodeApprovalStatusEnum.PENDING;
        }
        
        switch (status) {
            case STARTED:
            case IN_PROGRESS:
                return BusNodeApprovalStatusEnum.PENDING;
            case COMPLETED:
                return BusNodeApprovalStatusEnum.APPROVED;
            case REJECTED:
                return BusNodeApprovalStatusEnum.REJECTED;
            case CANCELLED:
                return BusNodeApprovalStatusEnum.CANCELLED;
            case ROLLBACK:
                return BusNodeApprovalStatusEnum.ROLLBACK;
            case DRAFT:
                return BusNodeApprovalStatusEnum.PENDING;
            default:
                return BusNodeApprovalStatusEnum.PENDING;
        }
    }

    /**
     * 判断当前用户是否可以操作
     */
    private Boolean isCurrentUserCanOperate(BProcessApprovalRecord record) {
        // TODO: 实现权限判断逻辑
        return false;
    }

    /**
     * 获取当前用户ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateProcessInfo(String processInstanceId, String currentNode, String currentAssignee, String historicalAssignees) {
        log.info("更新审批记录流程信息，流程实例ID：{}，当前节点：{}", processInstanceId, currentNode);

        LambdaQueryWrapper<BProcessApprovalRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BProcessApprovalRecord::getProcessInstanceId, processInstanceId);
        
        BProcessApprovalRecord record = new BProcessApprovalRecord();
        record.setCurrentNode(currentNode);
        record.setCurrentAssignee(currentAssignee);
        record.setHistoricalAssignees(historicalAssignees);
        record.setUpdateAt(LocalDateTime.now());
        
        this.update(record, wrapper);
        
        log.info("更新审批记录流程信息成功");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateFinishTime(String processInstanceId, LocalDateTime finishTime) {
        log.info("更新审批完成时间，流程实例ID：{}，完成时间：{}", processInstanceId, finishTime);

        LambdaQueryWrapper<BProcessApprovalRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BProcessApprovalRecord::getProcessInstanceId, processInstanceId);
        
        BProcessApprovalRecord record = new BProcessApprovalRecord();
        record.setFinishTime(finishTime);
        record.setUpdateAt(LocalDateTime.now());
        
        this.update(record, wrapper);
        
        log.info("更新审批完成时间成功");
    }

    @Override
    public String generateApprovalNumber(com.sf.form.model.enums.ProcessBusTypeEnum busType) {
        // 生成格式：业务类型前缀 + 年月日 + 6位序号
        // 例如：LC20250101000001 (LC=LowCode, 20250101=日期, 000001=序号)
        String prefix = getBusTypePrefix(busType);
        String dateStr = LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"));
        
        // 查询当天该业务类型的最大序号
        LambdaQueryWrapper<BProcessApprovalRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BProcessApprovalRecord::getBusType, busType);
        wrapper.like(BProcessApprovalRecord::getApprovalNo, prefix + dateStr);
        wrapper.orderByDesc(BProcessApprovalRecord::getApprovalNo);
        wrapper.last("LIMIT 1");
        
        BProcessApprovalRecord lastRecord = this.getOne(wrapper);
        int nextSequence = 1;
        
        if (lastRecord != null && StringUtils.hasText(lastRecord.getApprovalNo())) {
            String lastApprovalNo = lastRecord.getApprovalNo();
            if (lastApprovalNo.length() >= 14) { // 前缀(2) + 日期(8) + 序号(6) = 16位
                try {
                    String sequenceStr = lastApprovalNo.substring(10); // 取最后6位
                    nextSequence = Integer.parseInt(sequenceStr) + 1;
                } catch (NumberFormatException e) {
                    log.warn("解析审批编号序号失败，使用默认序号1，审批编号：{}", lastApprovalNo);
                    nextSequence = 1;
                }
            }
        }
        
        String approvalNumber = String.format("%s%s%06d", prefix, dateStr, nextSequence);
        log.info("生成审批编号：{}，业务类型：{}", approvalNumber, busType);
        
        return approvalNumber;
    }

    /**
     * 获取业务类型前缀
     */
    private String getBusTypePrefix(com.sf.form.model.enums.ProcessBusTypeEnum busType) {
        switch (busType) {
            case LOW_CODE_BUSINESS:
                return "LC"; // Low Code
            default:
                return "AP"; // Approval Process
        }
    }

    /**
     * 构建卡片数据信息
     * 基于ProcessCardMessageService的buildProcessCardInfoMap方法构建基础卡片数据
     */
    private String buildCardDataInfo(BProcessApprovalRecord approvalRecord, 
                                   ProcessConfigInfo processConfig, 
                                   String eventType, 
                                   String message) {
        try {
            Map<String, String> cardInfoMap = new HashMap<>();
            
            // 基础信息
            cardInfoMap.put("审批记录ID", approvalRecord.getId().toString());
            cardInfoMap.put("系统", "低代码流程系统");
            
            // 流程名称
            String processName = getProcessName(processConfig);
            cardInfoMap.put("通知类型", processName);
            
            // 状态信息 - 使用英文key，通过SfProcessStatusEnum映射
            com.sf.core.model.enums.SfProcessStatusEnum processStatus = approvalRecord.getStatus().toProcessStatus();
            cardInfoMap.put("status", processStatus.getDesc());
            cardInfoMap.put("status_image", processStatus.imageName());
            
            // 其他信息
            cardInfoMap.put("事件类型", eventType);
            cardInfoMap.put("流程实例ID", approvalRecord.getProcessInstanceId());
            cardInfoMap.put("流程名称", processName);
            cardInfoMap.put("业务类型", getBusTypeDesc(processConfig.getProcessDefinition().getBusType()));
            cardInfoMap.put("申请时间", LocalDateTimeUtil.formatNormal(approvalRecord.getCreateAt()));
            cardInfoMap.put("消息内容", message);
            
            return JSONUtil.toJsonStr(cardInfoMap);
            
        } catch (Exception e) {
            log.error("构建卡片数据信息失败，审批记录ID：{}", approvalRecord.getId(), e);
            return null;
        }
    }

    /**
     * 获取流程名称
     */
    private String getProcessName(ProcessConfigInfo processConfig) {
        if (processConfig == null) {
            return "未知流程";
        }
        
        // 优先使用最新已发布版本的流程定义名称
        if (processConfig.getLatestPublishedVersion() != null 
            && processConfig.getLatestPublishedVersion().getProcessDefinitionName() != null) {
            return processConfig.getLatestPublishedVersion().getProcessDefinitionName();
        }
        
        // 如果没有已发布版本，使用默认名称
        return "流程_" + processConfig.getProcessDefinition().getBusId() + "_" + processConfig.getProcessDefinition().getBusType();
    }

    /**
     * 获取业务类型描述
     */
    private String getBusTypeDesc(Integer busType) {
        if (busType == null) {
            return "未知业务";
        }
        
        // 根据业务类型值获取描述
        com.sf.form.model.enums.ProcessBusTypeEnum busTypeEnum = com.sf.form.model.enums.ProcessBusTypeEnum.getEnum(busType);
        if (busTypeEnum == null) {
            return "未知业务";
        }
        
        switch (busTypeEnum) {
            case LOW_CODE_BUSINESS:
                return "低代码业务";
            default:
                return "未知业务";
        }
    }

    /**
     * 将DingTalkProcessNodeDTO转换为DingTalkProcessNodeSubmitDTO列表
     * 排除condition类型的节点
     */
    private List<DingTalkProcessNodeSubmitDTO> convertToSubmitDtoList(DingTalkProcessNodeDTO processNodeConfig) {
        List<DingTalkProcessNodeSubmitDTO> result = new ArrayList<>();
        
        if (processNodeConfig == null) {
            return result;
        }
        
        // 递归收集所有非condition类型的节点
        collectNonConditionNodes(processNodeConfig, result);
        
        return result;
    }

    /**
     * 递归收集所有非condition类型的节点
     */
    private void collectNonConditionNodes(DingTalkProcessNodeDTO node, List<DingTalkProcessNodeSubmitDTO> result) {
        if (node == null) {
            return;
        }
        
        // 如果不是condition类型，则转换为SubmitDTO并添加到结果列表
        if (node.getType() != com.sf.form.model.enums.DingTalkNodeTypeEnum.CONDITION) {
            DingTalkProcessNodeSubmitDTO submitDto = convertToSubmitDto(node);
            if (submitDto != null) {
                result.add(submitDto);
            }
        }
        
        // 递归处理子节点
        if (node.getChildNode() != null) {
            collectNonConditionNodes(node.getChildNode(), result);
        }
        
        // 递归处理条件节点列表（但跳过condition类型本身）
        if (node.getConditionNodes() != null && !node.getConditionNodes().isEmpty()) {
            for (DingTalkProcessNodeDTO conditionNode : node.getConditionNodes()) {
                collectNonConditionNodes(conditionNode, result);
            }
        }
    }

    /**
     * 将单个DingTalkProcessNodeDTO转换为DingTalkProcessNodeSubmitDTO
     */
    private DingTalkProcessNodeSubmitDTO convertToSubmitDto(DingTalkProcessNodeDTO node) {
        if (node == null) {
            return null;
        }
        
        DingTalkProcessNodeSubmitDTO submitDto = new DingTalkProcessNodeSubmitDTO();
        submitDto.setType(node.getType());
        submitDto.setName(node.getName());
        submitDto.setNodeId(node.getNodeId());
        submitDto.setPrevId(node.getPrevId());
        
        // 转换properties
        if (node.getProperties() != null) {
            DingTalkProcessNodeSubmitPropertiesDTO properties = convertProperties(node.getProperties());
            submitDto.setProperties(properties);
        }
        
        return submitDto;
    }

    /**
     * 转换节点属性
     */
    private DingTalkProcessNodeSubmitPropertiesDTO convertProperties(Map<String, Object> properties) {
        if (properties == null || properties.isEmpty()) {
            return null;
        }
        
        DingTalkProcessNodeSubmitPropertiesDTO submitProps = new DingTalkProcessNodeSubmitPropertiesDTO();
        
        // 转换审批人类型
        if (properties.containsKey("commonApprover")) {
            Object commonApprover = properties.get("commonApprover");
            if (commonApprover instanceof String) {
                try {
                    submitProps.setCommonApprover(
                        com.sf.form.model.enums.DingTalkCommonApproverEnum.getEnum((String) commonApprover));
                } catch (IllegalArgumentException e) {
                    log.warn("无法解析commonApprover: {}", commonApprover);
                }
            }
        }
        
        // 转换用户列表
        if (properties.containsKey("userList")) {
            Object userList = properties.get("userList");
            if (userList instanceof List) {
                @SuppressWarnings("unchecked")
                List<String> users = (List<String>) userList;
                submitProps.setUserList(users);
            }
        }
        
        // 转换角色列表
        if (properties.containsKey("roleList")) {
            Object roleList = properties.get("roleList");
            if (roleList instanceof List) {
                @SuppressWarnings("unchecked")
                List<String> roles = (List<String>) roleList;
                submitProps.setRoleList(roles);
            }
        }
        
        // 转换审批方式
        if (properties.containsKey("actType")) {
            Object actType = properties.get("actType");
            if (actType instanceof String) {
                try {
                    submitProps.setActType(
                        com.sf.form.model.enums.DingTalkActTypeEnum.getEnum((String) actType));
                } catch (IllegalArgumentException e) {
                    log.warn("无法解析actType: {}", actType);
                }
            }
        }
        
        // 转换审批类型
        if (properties.containsKey("approvalType")) {
            Object approvalType = properties.get("approvalType");
            if (approvalType instanceof String) {
                try {
                    submitProps.setApprovalType(
                        com.sf.form.model.enums.DingTalkApprovalTypeEnum.getEnum((String) approvalType));
                } catch (IllegalArgumentException e) {
                    log.warn("无法解析approvalType: {}", approvalType);
                }
            }
        }
        
        return submitProps;
    }

/*    private Long getCurrentUserId() {
        try {
            // 使用SpaceFusionStpUtil获取当前登录用户ID（推荐方式）
            // return SpaceFusionStpUtil.getLoginId();
            
            // 暂时返回模拟用户ID，实际项目中应该使用上述方式
            return 1L;
            
        } catch (Exception e) {
            log.error("获取当前用户ID失败", e);
            return 1L; // 返回默认用户ID
        }
    }*/
}
