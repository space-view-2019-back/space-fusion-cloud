package com.sf.form.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.form.model.dto.DingTalkProcessNodeDTO;
import com.sf.form.model.dto.DingTalkProcessNodeSubmitDTO;
import com.sf.form.model.dto.DingTalkProcessNodeSubmitPropertiesDTO;
import com.sf.form.model.enums.DingTalkNodeTypeEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 钉钉流程节点参数解析器
 * 用于解析钉钉流程节点配置，提取流程引擎需要的参数
 * 
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DingTalkProcessNodeParameterExtractor {

    private final DingTalkConditionConverter conditionConverter;
    private final ObjectMapper objectMapper;

    /**
     * 从钉钉流程节点配置中提取流程变量
     * 使用节点前缀方式，避免多节点参数冲突
     * 
     * @param processNodeDTO 钉钉流程节点配置
     * @param formData 表单数据（主表和子表数据）
     * @return 流程变量Map
     */
    public Map<String, Object> extractProcessVariables(DingTalkProcessNodeDTO processNodeDTO, 
                                                       Map<String, Object> formData) {
        Map<String, Object> variables = new HashMap<>();
        
        if (processNodeDTO == null) {
            log.warn("钉钉流程节点配置为空");
            return variables;
        }

        try {
            // 1. 提取基础流程变量
            extractBasicVariables(variables, processNodeDTO, formData);
            
            // 2. 使用节点前缀方式提取所有节点参数
            extractNodeVariablesWithPrefix(processNodeDTO, variables, formData);
            
            // 3. 提取表单数据变量
            extractFormDataVariables(variables, formData);
            
            log.debug("提取的流程变量: {}", variables);
            return variables;
            
        } catch (Exception e) {
            log.error("提取钉钉流程节点参数失败", e);
            throw new RuntimeException("提取流程参数失败: " + e.getMessage(), e);
        }
    }

    /**
     * 从提交用的钉钉流程节点配置中提取流程变量（SubmitDTO 版本）
     */
    public Map<String, Object> extractProcessVariables(DingTalkProcessNodeSubmitDTO submitNode,
                                                       Map<String, Object> formData) {
        Map<String, Object> variables = new HashMap<>();

        if (submitNode == null) {
            log.warn("钉钉流程提交节点配置为空");
            return variables;
        }

        try {
            // 1. 提取基础流程变量
            extractBasicVariables(variables, submitNode, formData);

            // 2. 使用节点前缀方式提取所有节点参数
            extractNodeVariablesWithPrefix(submitNode, variables, formData);

            // 3. 提取表单数据变量
            extractFormDataVariables(variables, formData);

            log.debug("提取的流程变量(SubmitDTO): {}", variables);
            return variables;

        } catch (Exception e) {
            log.error("提取钉钉流程提交节点参数失败", e);
            throw new RuntimeException("提取流程参数失败: " + e.getMessage(), e);
        }
    }

    /**
     * 使用节点前缀方式提取所有节点参数
     */
    private void extractNodeVariablesWithPrefix(DingTalkProcessNodeDTO processNodeDTO, 
                                               Map<String, Object> variables, 
                                               Map<String, Object> formData) {
        // 递归处理所有节点
        extractNodeVariablesRecursive(processNodeDTO, variables, formData);
    }

    private void extractNodeVariablesWithPrefix(DingTalkProcessNodeSubmitDTO submitNode,
                                               Map<String, Object> variables,
                                               Map<String, Object> formData) {
        // 对于单个节点，直接处理
        extractNodeVariablesRecursive(submitNode, variables, formData);
    }

    /**
     * 从节点列表中提取流程变量
     */
    public Map<String, Object> extractProcessVariablesFromNodeList(List<DingTalkProcessNodeSubmitDTO> nodeList,
                                                                  Map<String, Object> formData) {
        Map<String, Object> variables = new HashMap<>();

        if (CollectionUtils.isEmpty(nodeList)) {
            log.warn("节点列表为空");
            return variables;
        }

        try {
            // 1. 提取基础流程变量（从第一个节点）
            DingTalkProcessNodeSubmitDTO firstNode = nodeList.get(0);
            extractBasicVariables(variables, firstNode, formData);

            // 2. 遍历所有节点提取参数
            for (DingTalkProcessNodeSubmitDTO node : nodeList) {
                extractNodeVariablesRecursive(node, variables, formData);
            }

            // 3. 提取表单数据变量
            extractFormDataVariables(variables, formData);

            log.debug("从节点列表提取的流程变量: {}", variables);
            return variables;

        } catch (Exception e) {
            log.error("从节点列表提取钉钉流程节点参数失败", e);
            throw new RuntimeException("提取流程参数失败: " + e.getMessage(), e);
        }
    }

    /**
     * 递归提取节点变量
     */
    private void extractNodeVariablesRecursive(DingTalkProcessNodeDTO node, 
                                             Map<String, Object> variables, 
                                             Map<String, Object> formData) {
        if (node == null) {
            return;
        }
        
        // 生成节点前缀
        String nodePrefix = generateNodePrefix(node);
        
        // 根据节点类型提取参数
        switch (node.getType()) {
            case APPROVER -> extractApproverNodeVariables(node, nodePrefix, variables);
            case ROUTE -> extractRouteNodeVariables(node, nodePrefix, variables, formData);
            case NOTIFIER -> extractNotifierNodeVariables(node, nodePrefix, variables);
            case AUDIT -> extractAuditNodeVariables(node, nodePrefix, variables);
            case START -> {
                // 开始节点无需提取额外变量
            }
            case CONDITION -> {
                // 条件节点作为 ROUTE 的子分支处理，这里不单独处理
            }
        }
        
        // 递归处理子节点
        if (node.getChildNode() != null) {
            extractNodeVariablesRecursive(node.getChildNode(), variables, formData);
        }
        
        // 递归处理条件节点
        if (node.getConditionNodes() != null) {
            for (DingTalkProcessNodeDTO conditionNode : node.getConditionNodes()) {
                extractNodeVariablesRecursive(conditionNode, variables, formData);
            }
        }
    }

    private void extractNodeVariablesRecursive(DingTalkProcessNodeSubmitDTO node,
                                               Map<String, Object> variables,
                                               Map<String, Object> formData) {
        if (node == null) {
            return;
        }

        // 生成节点前缀
        String nodePrefix = generateNodePrefix(node);

        if (node.getType() != null) {
            switch (node.getType()) {
                case APPROVER -> extractApproverNodeVariables(node, nodePrefix, variables);
                case ROUTE -> extractRouteNodeVariables(node, nodePrefix, variables, formData);
                case NOTIFIER -> extractNotifierNodeVariables(node, nodePrefix, variables);
                case AUDIT -> extractAuditNodeVariables(node, nodePrefix, variables);
                default -> {}
            }
        }

        // 注意：DingTalkProcessNodeSubmitDTO 是扁平结构，不包含子节点关系
        // 子节点的处理由调用方通过节点列表来完成
    }

    /**
     * 生成节点前缀
     */
    private String generateNodePrefix(DingTalkProcessNodeDTO node) {
        String nodeType = node.getType().getType().toLowerCase();
        String nodeId = node.getNodeId().replaceAll("[^a-zA-Z0-9]", "_");
        return nodeType + "_" + nodeId + "_";
    }

    private String generateNodePrefix(DingTalkProcessNodeSubmitDTO node) {
        String nodeType = node.getType() == null ? "node" : node.getType().getType().toLowerCase();
        String nodeId = node.getNodeId() == null ? "unknown" : node.getNodeId().replaceAll("[^a-zA-Z0-9]", "_");
        return nodeType + "_" + nodeId + "_";
    }

    /**
     * 提取审批节点变量
     */
    private void extractApproverNodeVariables(DingTalkProcessNodeDTO node, 
                                            String nodePrefix, 
                                            Map<String, Object> variables) {
        Map<String, Object> properties = node.getProperties();
        if (properties == null) {
            return;
        }
        
        // 处理新的格式：commonApprover + userList/roleList
        String commonApprover = (String) properties.get("commonApprover");
        if (StringUtils.hasText(commonApprover)) {
            switch (commonApprover) {
                case "SPECIFIED_MEMBER" -> {
                    @SuppressWarnings("unchecked")
                    List<String> userList = (List<String>) properties.get("userList");
                    if (!CollectionUtils.isEmpty(userList)) {
                        if (userList.size() == 1) {
                            variables.put(nodePrefix + "assignee", userList.get(0));
                        } else {
                            variables.put(nodePrefix + "candidateUsers", String.join(",", userList));
                        }
                    }
                }
                case "SELF" -> {
                    variables.put(nodePrefix + "assignee", "${initiator}");
                }
                case "ROLE" -> {
                    @SuppressWarnings("unchecked")
                    List<String> roleList = (List<String>) properties.get("roleList");
                    if (!CollectionUtils.isEmpty(roleList)) {
                        variables.put(nodePrefix + "candidateGroups", String.join(",", roleList));
                    }
                }
            }
        }
        
        // 处理审批方式 (actType)
        String actType = (String) properties.get("actType");
        if (StringUtils.hasText(actType)) {
            switch (actType) {
                case "AND" -> {
                    variables.put(nodePrefix + "completionCondition", "${nrOfCompletedInstances == nrOfActiveInstances}");
                }
                case "OR" -> {
                    variables.put(nodePrefix + "completionCondition", "${nrOfCompletedInstances >= 1}");
                }
            }
        }
        
        // 处理审批类型 (approvalType)
        String approvalType = (String) properties.get("approvalType");
        if (StringUtils.hasText(approvalType) && "MANUAL".equals(approvalType)) {
            variables.put(nodePrefix + "formKey", "manual");
        }
        
        // 兼容旧格式：actionerRules
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> actionerRules = (List<Map<String, Object>>) properties.get("actionerRules");
        if (!CollectionUtils.isEmpty(actionerRules)) {
            String assignee = extractAssigneeFromActionerRules(actionerRules);
            String candidateUsers = extractCandidateUsersFromActionerRules(actionerRules);
            String candidateGroups = extractCandidateGroupsFromActionerRules(actionerRules);
            
            if (StringUtils.hasText(assignee)) {
                variables.put(nodePrefix + "assignee", assignee);
            } else if (StringUtils.hasText(candidateUsers)) {
                variables.put(nodePrefix + "candidateUsers", candidateUsers);
            } else if (StringUtils.hasText(candidateGroups)) {
                variables.put(nodePrefix + "candidateGroups", candidateGroups);
            }
        }
        
        // 兼容旧格式：activateType
        String activateType = (String) properties.get("activateType");
        if ("ALL".equals(activateType)) {
            variables.put(nodePrefix + "completionCondition", "${nrOfCompletedInstances == nrOfActiveInstances}");
        }
    }

    private void extractApproverNodeVariables(DingTalkProcessNodeSubmitDTO node,
                                            String nodePrefix,
                                            Map<String, Object> variables) {
        DingTalkProcessNodeSubmitPropertiesDTO props = node.getProperties();
        if (props == null) {
            return;
        }

        if (props.getCommonApprover() != null) {
            switch (props.getCommonApprover()) {
                case SPECIFIED_MEMBER -> {
                    List<String> userList = props.getUserList();
                    if (!CollectionUtils.isEmpty(userList)) {
                        if (userList.size() == 1) {
                            variables.put(nodePrefix + "assignee", userList.get(0));
                        } else {
                            variables.put(nodePrefix + "candidateUsers", String.join(",", userList));
                        }
                    }
                }
                case SELF -> variables.put(nodePrefix + "assignee", "${initiator}");
                case ROLE -> {
                    List<String> roleList = props.getRoleList();
                    if (!CollectionUtils.isEmpty(roleList)) {
                        variables.put(nodePrefix + "candidateGroups", String.join(",", roleList));
                    }
                }
                default -> {}
            }
        }

        if (props.getActType() != null) {
            switch (props.getActType()) {
                case AND -> variables.put(nodePrefix + "completionCondition", "${nrOfCompletedInstances == nrOfActiveInstances}");
                case OR -> variables.put(nodePrefix + "completionCondition", "${nrOfCompletedInstances >= 1}");
                default -> {}
            }
        }

        if (props.getApprovalType() != null && props.getApprovalType() == com.sf.form.model.enums.DingTalkApprovalTypeEnum.MANUAL) {
            variables.put(nodePrefix + "formKey", "manual");
        }

        // 旧格式已移除：不再处理 actionerRules 与 activateType
    }

    /**
     * 提取条件节点变量
     */
    private void extractRouteNodeVariables(DingTalkProcessNodeDTO node, 
                                         String nodePrefix, 
                                         Map<String, Object> variables, 
                                         Map<String, Object> formData) {
        if (node.getConditionNodes() != null) {
            for (DingTalkProcessNodeDTO conditionNode : node.getConditionNodes()) {
                String conditionPrefix = "condition_" + conditionNode.getNodeId() + "_";
                
                if (Boolean.TRUE.equals(conditionNode.getIsdefault())) {
                    variables.put(conditionPrefix + "expression", "${true}");
                } else {
                    Map<String, Object> properties = conditionNode.getProperties();
                    if (properties != null) {
                        @SuppressWarnings("unchecked")
                        List<List<Map<String, Object>>> conditions = (List<List<Map<String, Object>>>) properties.get("conditions");
                        if (!CollectionUtils.isEmpty(conditions)) {
                            try {
                                String expression = conditionConverter.convertConditions(conditions);
                                variables.put(conditionPrefix + "expression", expression);
                            } catch (Exception e) {
                                log.warn("转换条件表达式失败，使用默认条件: {}", e.getMessage());
                                variables.put(conditionPrefix + "expression", "${true}");
                            }
                        } else {
                            variables.put(conditionPrefix + "expression", "${true}");
                        }
                    } else {
                        variables.put(conditionPrefix + "expression", "${true}");
                    }
                }
            }
        }
    }

    private void extractRouteNodeVariables(DingTalkProcessNodeSubmitDTO node,
                                         String nodePrefix,
                                         Map<String, Object> variables,
                                         Map<String, Object> formData) {
        // 提交时不再传条件分支，条件已在流程配置阶段固化
    }

    /**
     * 提取通知节点变量
     */
    private void extractNotifierNodeVariables(DingTalkProcessNodeDTO node, 
                                            String nodePrefix, 
                                            Map<String, Object> variables) {
        Map<String, Object> properties = node.getProperties();
        if (properties != null) {
            // 提取通知人配置
            @SuppressWarnings("unchecked")
            List<String> notifierList = (List<String>) properties.get("notifierList");
            if (!CollectionUtils.isEmpty(notifierList)) {
                variables.put(nodePrefix + "notifierList", notifierList);
            }
            
            // 提取通知方式
            String notifyType = (String) properties.get("notifyType");
            if (StringUtils.hasText(notifyType)) {
                variables.put(nodePrefix + "notifyType", notifyType);
            }
        }
    }

    private void extractNotifierNodeVariables(DingTalkProcessNodeSubmitDTO node,
                                            String nodePrefix,
                                            Map<String, Object> variables) {
        DingTalkProcessNodeSubmitPropertiesDTO props = node.getProperties();
        if (props != null) {
            // 如后续有通知配置，按 props 字段扩展
        }
    }

    /**
     * 提取审计节点变量
     */
    private void extractAuditNodeVariables(DingTalkProcessNodeDTO node, 
                                         String nodePrefix, 
                                         Map<String, Object> variables) {
        Map<String, Object> properties = node.getProperties();
        if (properties != null) {
            @SuppressWarnings("unchecked")
            List<String> auditorList = (List<String>) properties.get("auditorList");
            if (!CollectionUtils.isEmpty(auditorList)) {
                if (auditorList.size() == 1) {
                    variables.put(nodePrefix + "assignee", auditorList.get(0));
                } else {
                    variables.put(nodePrefix + "candidateUsers", String.join(",", auditorList));
                }
            }
            String auditType = (String) properties.get("auditType");
            if (StringUtils.hasText(auditType)) {
                variables.put(nodePrefix + "auditType", auditType);
            }
        }
    }

    private void extractAuditNodeVariables(DingTalkProcessNodeSubmitDTO node,
                                         String nodePrefix,
                                         Map<String, Object> variables) {
        DingTalkProcessNodeSubmitPropertiesDTO props = node.getProperties();
        if (props != null) {
            // 如后续有审计配置，按 props 字段扩展
        }
    }

    /**
     * 提取基础流程变量
     */
    private void extractBasicVariables(Map<String, Object> variables, 
                                      DingTalkProcessNodeDTO processNodeDTO, 
                                      Map<String, Object> formData) {
        // 流程名称
        if (StringUtils.hasText(processNodeDTO.getName())) {
            variables.put("processName", processNodeDTO.getName());
        }
        
        // 流程类型
        if (processNodeDTO.getType() != null) {
            variables.put("processType", processNodeDTO.getType().getType());
        }
        
        // 发起人信息（从表单数据中获取）
        if (formData != null) {
            Object initiator = formData.get("initiator");
            if (initiator != null) {
                variables.put("initiator", initiator);
            }
            
            Object initiatorName = formData.get("initiatorName");
            if (initiatorName != null) {
                variables.put("initiatorName", initiatorName);
            }
        }
    }

    private void extractBasicVariables(Map<String, Object> variables,
                                      DingTalkProcessNodeSubmitDTO submitNode,
                                      Map<String, Object> formData) {
        if (submitNode == null) {
            return;
        }
        if (StringUtils.hasText(submitNode.getName())) {
            variables.put("processName", submitNode.getName());
        }
        if (submitNode.getType() != null) {
            variables.put("processType", submitNode.getType().getType());
        }
        if (formData != null) {
            Object initiator = formData.get("initiator");
            if (initiator != null) {
                variables.put("initiator", initiator);
            }
            Object initiatorName = formData.get("initiatorName");
            if (initiatorName != null) {
                variables.put("initiatorName", initiatorName);
            }
        }
    }

    /**
     * 提取审批人配置
     * 严格按照DingTalkToBpmnConverter的逻辑处理
     */
    private void extractApproverConfig(Map<String, Object> variables, DingTalkProcessNodeDTO processNodeDTO) {
        if (processNodeDTO.getType() != DingTalkNodeTypeEnum.APPROVER) {
            return;
        }

        Map<String, Object> properties = processNodeDTO.getProperties();
        if (properties == null) {
            return;
        }

        // 1. 优先处理新格式：commonApprover + userList/roleList
        String commonApprover = (String) properties.get("commonApprover");
        if (StringUtils.hasText(commonApprover)) {
            variables.put("commonApprover", commonApprover);
            
            // 根据commonApprover类型提取对应的配置
            switch (commonApprover) {
                case "SPECIFIED_MEMBER" -> {
                    // 指定成员：提取userList
                    @SuppressWarnings("unchecked")
                    List<String> userList = (List<String>) properties.get("userList");
                    if (!CollectionUtils.isEmpty(userList)) {
                        variables.put("userList", userList);
                        // 为了兼容BPMN表达式，也设置candidateUsers
                        variables.put("candidateUsers", String.join(",", userList));
                    }
                }
                case "SELF" -> {
                    // 发起人：设置assignee
                    variables.put("assignee", "${initiator}");
                }
                case "ROLE" -> {
                    // 角色：提取roleList
                    @SuppressWarnings("unchecked")
                    List<String> roleList = (List<String>) properties.get("roleList");
                    if (!CollectionUtils.isEmpty(roleList)) {
                        variables.put("roleList", roleList);
                        // 为了兼容BPMN表达式，也设置candidateGroups
                        variables.put("candidateGroups", String.join(",", roleList));
                    }
                }
            }
        }

        // 2. 处理审批方式 (actType) - 仅记录类型，不设置completionCondition（已在BPMN中固定）
        String actType = (String) properties.get("actType");
        if (StringUtils.hasText(actType)) {
            variables.put("actType", actType);
            // completionCondition 现在是固定的BPMN表达式，不需要作为变量设置
        }

        // 3. 处理审批类型 (approvalType)
        String approvalType = (String) properties.get("approvalType");
        if (StringUtils.hasText(approvalType)) {
            variables.put("approvalType", approvalType);
            
            // 根据approvalType设置formKey
            if ("MANUAL".equals(approvalType)) {
                // 人工审批，设置表单键
                variables.put("formKey", "manual");
            }
        }

        // 4. 兼容旧格式：actionerRules
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> actionerRules = (List<Map<String, Object>>) properties.get("actionerRules");
        if (!CollectionUtils.isEmpty(actionerRules)) {
            // 提取审批人信息
            String assignee = extractAssigneeFromActionerRules(actionerRules);
            String candidateUsers = extractCandidateUsersFromActionerRules(actionerRules);
            String candidateGroups = extractCandidateGroupsFromActionerRules(actionerRules);
            
            if (StringUtils.hasText(assignee)) {
                variables.put("assignee", assignee);
            } else if (StringUtils.hasText(candidateUsers)) {
                variables.put("candidateUsers", candidateUsers);
            } else if (StringUtils.hasText(candidateGroups)) {
                variables.put("candidateGroups", candidateGroups);
            }
        }

        // 5. 兼容旧格式：activateType
        String activateType = (String) properties.get("activateType");
        if ("ALL".equals(activateType)) {
            variables.put("completionCondition", "${nrOfCompletedInstances == nrOfActiveInstances}");
        }

        // 6. 兼容旧格式：approvers数组
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> approvers = (List<Map<String, Object>>) properties.get("approvers");
        if (!CollectionUtils.isEmpty(approvers)) {
            List<Map<String, Object>> processedApprovers = new ArrayList<>();
            
            for (Map<String, Object> approver : approvers) {
                Map<String, Object> processedApprover = processApproverConfig(approver);
                if (processedApprover != null) {
                    processedApprovers.add(processedApprover);
                }
            }
            
            variables.put("approvers", processedApprovers);
        }

        // 7. 多人审批时的处理方式
        String multiApprovalType = (String) properties.get("multiApprovalType");
        if (StringUtils.hasText(multiApprovalType)) {
            variables.put("multiApprovalType", multiApprovalType);
        }
    }

    /**
     * 处理单个审批人配置
     */
    private Map<String, Object> processApproverConfig(Map<String, Object> approver) {
        if (approver == null) {
            return null;
        }

        Map<String, Object> processedApprover = new HashMap<>();
        
        // 审批人类型
        String approverType = (String) approver.get("approverType");
        if (StringUtils.hasText(approverType)) {
            processedApprover.put("approverType", approverType);
            
            // 根据审批人类型提取不同的配置
            switch (approverType) {
                case "user":
                    processUserApprover(processedApprover, approver);
                    break;
                case "role":
                    processRoleApprover(processedApprover, approver);
                    break;
                case "department":
                    processDepartmentApprover(processedApprover, approver);
                    break;
                case "common":
                    processCommonApprover(processedApprover, approver);
                    break;
                default:
                    log.warn("未知的审批人类型: {}", approverType);
                    break;
            }
        }
        
        return processedApprover;
    }

    /**
     * 处理用户审批人
     */
    private void processUserApprover(Map<String, Object> processedApprover, Map<String, Object> approver) {
        @SuppressWarnings("unchecked")
        List<String> userIds = (List<String>) approver.get("userIds");
        if (!CollectionUtils.isEmpty(userIds)) {
            processedApprover.put("userIds", userIds);
        }
    }

    /**
     * 处理角色审批人
     */
    private void processRoleApprover(Map<String, Object> processedApprover, Map<String, Object> approver) {
        @SuppressWarnings("unchecked")
        List<String> roleIds = (List<String>) approver.get("roleIds");
        if (!CollectionUtils.isEmpty(roleIds)) {
            processedApprover.put("roleIds", roleIds);
        }
    }

    /**
     * 处理部门审批人
     */
    private void processDepartmentApprover(Map<String, Object> processedApprover, Map<String, Object> approver) {
        @SuppressWarnings("unchecked")
        List<String> departmentIds = (List<String>) approver.get("departmentIds");
        if (!CollectionUtils.isEmpty(departmentIds)) {
            processedApprover.put("departmentIds", departmentIds);
        }
        
        String departmentApprovalType = (String) approver.get("departmentApprovalType");
        if (StringUtils.hasText(departmentApprovalType)) {
            processedApprover.put("departmentApprovalType", departmentApprovalType);
        }
    }

    /**
     * 处理通用审批人
     */
    private void processCommonApprover(Map<String, Object> processedApprover, Map<String, Object> approver) {
        String commonApproverType = (String) approver.get("commonApproverType");
        if (StringUtils.hasText(commonApproverType)) {
            processedApprover.put("commonApproverType", commonApproverType);
        }
    }

    /**
     * 提取条件配置
     */
    private void extractConditionConfig(Map<String, Object> variables, 
                                       DingTalkProcessNodeDTO processNodeDTO, 
                                       Map<String, Object> formData) {
        if (processNodeDTO.getType() != DingTalkNodeTypeEnum.ROUTE) {
            return;
        }

        List<DingTalkProcessNodeDTO> conditionNodes = processNodeDTO.getConditionNodes();
        if (CollectionUtils.isEmpty(conditionNodes)) {
            return;
        }

        List<Map<String, Object>> conditions = new ArrayList<>();
        
        for (DingTalkProcessNodeDTO conditionNode : conditionNodes) {
            Map<String, Object> condition = new HashMap<>();
            
            // 条件名称
            if (StringUtils.hasText(conditionNode.getName())) {
                condition.put("name", conditionNode.getName());
            }
            
            // 条件表达式
            Map<String, Object> properties = conditionNode.getProperties();
            if (properties != null) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> conditionList = (List<Map<String, Object>>) properties.get("conditions");
                if (!CollectionUtils.isEmpty(conditionList)) {
                    // 将条件列表包装为条件组（外层List表示OR关系，内层List表示AND关系）
                    List<List<Map<String, Object>>> conditionGroups = Arrays.asList(conditionList);
                    // 使用条件转换器转换条件表达式
                    String conditionExpression = conditionConverter.convertConditions(conditionGroups);
                    condition.put("expression", conditionExpression);
                }
            }
            
            conditions.add(condition);
        }
        
        variables.put("conditions", conditions);
    }

    /**
     * 提取通知配置
     */
    private void extractNotificationConfig(Map<String, Object> variables, DingTalkProcessNodeDTO processNodeDTO) {
        if (processNodeDTO.getType() != DingTalkNodeTypeEnum.NOTIFIER) {
            return;
        }

        Map<String, Object> properties = processNodeDTO.getProperties();
        if (properties == null) {
            return;
        }

        // 通知人配置
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> notifiers = (List<Map<String, Object>>) properties.get("notifiers");
        if (!CollectionUtils.isEmpty(notifiers)) {
            List<Map<String, Object>> processedNotifiers = new ArrayList<>();
            
            for (Map<String, Object> notifier : notifiers) {
                Map<String, Object> processedNotifier = new HashMap<>();
                
                String notifierType = (String) notifier.get("notifierType");
                if (StringUtils.hasText(notifierType)) {
                    processedNotifier.put("notifierType", notifierType);
                    
                    switch (notifierType) {
                        case "user":
                            @SuppressWarnings("unchecked")
                            List<String> userIds = (List<String>) notifier.get("userIds");
                            if (!CollectionUtils.isEmpty(userIds)) {
                                processedNotifier.put("userIds", userIds);
                            }
                            break;
                        case "role":
                            @SuppressWarnings("unchecked")
                            List<String> roleIds = (List<String>) notifier.get("roleIds");
                            if (!CollectionUtils.isEmpty(roleIds)) {
                                processedNotifier.put("roleIds", roleIds);
                            }
                            break;
                        case "department":
                            @SuppressWarnings("unchecked")
                            List<String> departmentIds = (List<String>) notifier.get("departmentIds");
                            if (!CollectionUtils.isEmpty(departmentIds)) {
                                processedNotifier.put("departmentIds", departmentIds);
                            }
                            break;
                    }
                }
                
                processedNotifiers.add(processedNotifier);
            }
            
            variables.put("notifiers", processedNotifiers);
        }
    }

    /**
     * 提取表单数据变量
     */
    private void extractFormDataVariables(Map<String, Object> variables, Map<String, Object> formData) {
        if (formData == null) {
            return;
        }

        // 将表单数据作为流程变量
        for (Map.Entry<String, Object> entry : formData.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            
            // 跳过系统字段
            if (isSystemField(key)) {
                continue;
            }
            
            // 处理特殊字段类型
            if (value instanceof Map) {
                // 复杂对象转换为JSON字符串
                try {
                    String jsonValue = objectMapper.writeValueAsString(value);
                    variables.put(key, jsonValue);
                } catch (Exception e) {
                    log.warn("转换字段 {} 为JSON失败: {}", key, e.getMessage());
                    variables.put(key, value.toString());
                }
            } else if (value instanceof List) {
                // 列表类型转换为JSON字符串
                try {
                    String jsonValue = objectMapper.writeValueAsString(value);
                    variables.put(key, jsonValue);
                } catch (Exception e) {
                    log.warn("转换字段 {} 为JSON失败: {}", key, e.getMessage());
                    variables.put(key, value.toString());
                }
            } else {
                variables.put(key, value);
            }
        }
    }

    /**
     * 判断是否为系统字段
     */
    private boolean isSystemField(String fieldName) {
        Set<String> systemFields = Set.of(
            "id", "create_time", "update_time", "create_by", "update_by", 
            "del_flag", "user_id", "main_id"
        );
        return systemFields.contains(fieldName);
    }

    /**
     * 从流程节点配置中提取审批人ID列表
     * 用于快速获取所有审批人ID
     */
    public List<String> extractApproverIds(DingTalkProcessNodeDTO processNodeDTO) {
        List<String> approverIds = new ArrayList<>();
        
        if (processNodeDTO == null) {
            return approverIds;
        }

        // 递归遍历所有节点
        extractApproverIdsRecursive(processNodeDTO, approverIds);
        
        return approverIds.stream().distinct().collect(Collectors.toList());
    }

    /**
     * 递归提取审批人ID
     */
    private void extractApproverIdsRecursive(DingTalkProcessNodeDTO node, List<String> approverIds) {
        if (node == null) {
            return;
        }

        // 处理当前节点
        if (node.getType() == DingTalkNodeTypeEnum.APPROVER) {
            Map<String, Object> properties = node.getProperties();
            if (properties != null) {
                // 优先处理新格式：userList
                @SuppressWarnings("unchecked")
                List<String> userList = (List<String>) properties.get("userList");
                if (!CollectionUtils.isEmpty(userList)) {
                    approverIds.addAll(userList);
                }
                
                // 兼容旧格式：approvers数组
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> approvers = (List<Map<String, Object>>) properties.get("approvers");
                if (!CollectionUtils.isEmpty(approvers)) {
                    for (Map<String, Object> approver : approvers) {
                        String approverType = (String) approver.get("approverType");
                        if ("user".equals(approverType)) {
                            @SuppressWarnings("unchecked")
                            List<String> userIds = (List<String>) approver.get("userIds");
                            if (!CollectionUtils.isEmpty(userIds)) {
                                approverIds.addAll(userIds);
                            }
                        }
                    }
                }
            }
        }

        // 处理子节点
        if (node.getChildNode() != null) {
            extractApproverIdsRecursive(node.getChildNode(), approverIds);
        }

        // 处理条件节点
        if (!CollectionUtils.isEmpty(node.getConditionNodes())) {
            for (DingTalkProcessNodeDTO conditionNode : node.getConditionNodes()) {
                extractApproverIdsRecursive(conditionNode, approverIds);
            }
        }
    }

    /**
     * 从actionerRules中提取审批人信息
     * 严格按照DingTalkToBpmnConverter的逻辑
     */
    private String extractAssigneeFromActionerRules(List<Map<String, Object>> actionerRules) {
        for (Map<String, Object> rule : actionerRules) {
            String type = (String) rule.get("type");
            if ("target_approval".equals(type)) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> approvals = (List<Map<String, Object>>) rule.get("approvals");
                if (approvals != null && !approvals.isEmpty()) {
                    Map<String, Object> approval = approvals.get(0);
                    return (String) approval.get("value");
                }
            } else if ("target_originator".equals(type)) {
                return "${initiator}"; // 发起人
            }
        }
        return null; // 如果没有找到单一审批人，返回null让后续处理候选人
    }

    /**
     * 从actionerRules中提取候选用户列表
     * 严格按照DingTalkToBpmnConverter的逻辑
     */
    private String extractCandidateUsersFromActionerRules(List<Map<String, Object>> actionerRules) {
        List<String> users = new ArrayList<>();
        
        for (Map<String, Object> rule : actionerRules) {
            String type = (String) rule.get("type");
            if ("target_approval".equals(type)) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> approvals = (List<Map<String, Object>>) rule.get("approvals");
                if (approvals != null && approvals.size() > 1) {
                    // 多个审批人时作为候选用户
                    for (Map<String, Object> approval : approvals) {
                        String userId = (String) approval.get("value");
                        if (StringUtils.hasText(userId)) {
                            users.add(userId);
                        }
                    }
                }
            } else if ("target_select".equals(type)) {
                @SuppressWarnings("unchecked")
                List<String> select = (List<String>) rule.get("select");
                if (select != null && select.contains("allStaff")) {
                    return "${allStaff}"; // 所有员工
                }
            }
        }
        
        return users.isEmpty() ? null : String.join(",", users);
    }

    /**
     * 从actionerRules中提取候选组列表
     * 严格按照DingTalkToBpmnConverter的逻辑
     */
    private String extractCandidateGroupsFromActionerRules(List<Map<String, Object>> actionerRules) {
        List<String> groups = new ArrayList<>();
        
        for (Map<String, Object> rule : actionerRules) {
            String type = (String) rule.get("type");
            if ("target_label".equals(type)) {
                String labels = (String) rule.get("labels");
                if (StringUtils.hasText(labels)) {
                    groups.add(labels);
                }
            }
        }
        
        return groups.isEmpty() ? null : String.join(",", groups);
    }
}
