package com.sf.form.utils;

import cn.hutool.core.util.IdUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.core.exception.InvalidParamException;
import com.sf.form.model.bo.DingTalkProcessNode;
import com.sf.form.model.dto.DingTalkProcessNodeDTO;
import com.sf.form.model.enums.DingTalkNodeTypeEnum;
import com.sf.form.model.enums.DingTalkApprovalTypeEnum;
import com.sf.form.model.enums.DingTalkCommonApproverEnum;
import com.sf.form.model.enums.DingTalkActTypeEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 钉钉流程转BPMN转换器
 * 使用hutool雪花ID生成BPMN中的各种ID，保证全局唯一性和性能
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DingTalkToBpmnConverter {

    private final DingTalkConditionConverter conditionConverter;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Set<String> processedNodes = new HashSet<>();
    private final Map<String, String> nodeIdMapping = new HashMap<>();
    private final Set<String> nodesNeedingEndConnection = new HashSet<>();

    /**
     * 将钉钉流程DTO转换为BPMN XML
     *
     * @param processNodeDTO 钉钉流程节点DTO
     * @return BPMN XML字符串
     */
    public String convertToBpmn(DingTalkProcessNodeDTO processNodeDTO) {
        try {
            // 清空缓存
            processedNodes.clear();
            nodeIdMapping.clear();
            nodesNeedingEndConnection.clear();

            // 转换DTO为BO
            DingTalkProcessNode rootNode = convertDtoToBo(processNodeDTO);
            
            // 构建BPMN XML
            StringBuilder bpmnXml = new StringBuilder();
            buildBpmnXml(bpmnXml, rootNode);
            
            return bpmnXml.toString();
        } catch (Exception e) {
            log.error("转换钉钉流程到BPMN失败", e);
            throw new InvalidParamException("流程转换失败：" + e.getMessage());
        }
    }

    /**
     * 将DTO转换为BO
     */
    private DingTalkProcessNode convertDtoToBo(DingTalkProcessNodeDTO dto) {
        if (dto == null) {
            return null;
        }
        
        DingTalkProcessNode node = new DingTalkProcessNode();
        
        node.setType(dto.getType());
        node.setName(dto.getName());
        node.setNodeId(dto.getNodeId());
        node.setPrevId(dto.getPrevId());
        node.setIsDefaultName(dto.getIsDefaultName());
        node.setIsdefault(dto.getIsdefault());
        node.setProperties(dto.getProperties() != null ? dto.getProperties() : new HashMap<>());

        // 转换子节点
        if (dto.getChildNode() != null) {
            node.setChildNode(convertDtoToBo(dto.getChildNode()));
        }

        // 转换条件节点列表
        if (dto.getConditionNodes() != null && !dto.getConditionNodes().isEmpty()) {
            List<DingTalkProcessNode> conditionNodes = new ArrayList<>();
            for (DingTalkProcessNodeDTO conditionNodeDto : dto.getConditionNodes()) {
                conditionNodes.add(convertDtoToBo(conditionNodeDto));
            }
            node.setConditionNodes(conditionNodes);
        }

        return node;
    }

    /**
     * 构建BPMN XML
     */
    private void buildBpmnXml(StringBuilder bpmnXml, DingTalkProcessNode rootNode) {
        // BPMN XML头部
        bpmnXml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        bpmnXml.append("<bpmn:definitions xmlns:bpmn=\"http://www.omg.org/spec/BPMN/20100524/MODEL\" ");
        bpmnXml.append("xmlns:bpmndi=\"http://www.omg.org/spec/BPMN/20100524/DI\" ");
        bpmnXml.append("xmlns:dc=\"http://www.omg.org/spec/DD/20100524/DC\" ");
        bpmnXml.append("xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" ");
        bpmnXml.append("xmlns:flowable=\"http://flowable.org/bpmn\" ");
        bpmnXml.append("id=\"Definitions_").append(IdUtil.getSnowflakeNextIdStr()).append("\" ");
        bpmnXml.append("targetNamespace=\"http://bpmn.io/schema/bpmn\">\n");
        
        // 流程定义开始
        String processId = "Process_" + IdUtil.getSnowflakeNextIdStr();
        bpmnXml.append("  <bpmn:process id=\"").append(processId).append("\" isExecutable=\"true\">\n");
        
        // 处理节点
        processNode(bpmnXml, rootNode, null);
        
        // 添加结束事件
        String endEventId = "EndEvent_" + IdUtil.getSnowflakeNextIdStr();
        bpmnXml.append("    <bpmn:endEvent id=\"").append(endEventId).append("\" name=\"结束\"/>\n");
        
        // 为需要连接到结束事件的节点添加序列流
        log.error("=== 需要连接到结束事件的节点数量 === {}", nodesNeedingEndConnection.size());
        for (String nodeId : nodesNeedingEndConnection) {
            log.error("=== 添加序列流 === {} -> {}", nodeId, endEventId);
            String flowId = "SequenceFlow_" + IdUtil.getSnowflakeNextIdStr();
            bpmnXml.append("    <bpmn:sequenceFlow id=\"").append(flowId)
                   .append("\" sourceRef=\"").append(nodeId)
                   .append("\" targetRef=\"").append(endEventId).append("\"/>\n");
        }
        
        // 流程定义结束
        bpmnXml.append("  </bpmn:process>\n");
        bpmnXml.append("</bpmn:definitions>\n");
    }

    /**
     * 处理单个节点
     */
    private void processNode(StringBuilder bpmnXml, DingTalkProcessNode node, String previousNodeId) {
        if (node == null || processedNodes.contains(node.getNodeId())) {
            return;
        }

        processedNodes.add(node.getNodeId());
        String currentNodeId = generateBpmnNodeId(node);
        nodeIdMapping.put(node.getNodeId(), currentNodeId);

        switch (node.getType()) {
            case START:
                buildStartEvent(bpmnXml, node, currentNodeId);
                break;
            case APPROVER:
                // 检查是否为自动审批或自动拒绝
                if (isAutoApprovalNode(node)) {
                    buildAutoApprovalTask(bpmnXml, node, currentNodeId);
                } else {
                    buildUserTask(bpmnXml, node, currentNodeId);
                }
                break;
            case ROUTE:
                buildExclusiveGateway(bpmnXml, node, currentNodeId);
                break;
            case CONDITION:
                // 条件节点不需要独立的BPMN元素，只需要处理条件表达式
                break;
            case NOTIFIER:
                buildServiceTask(bpmnXml, node, currentNodeId);
                break;
            case AUDIT:
                buildUserTask(bpmnXml, node, currentNodeId);
                break;
            default:
                log.warn("未知节点类型: {}", node.getType());
                break;
        }

        // 添加从上一个节点到当前节点的序列流
        if (previousNodeId != null && DingTalkNodeTypeEnum.CONDITION != node.getType()) {
            buildSequenceFlow(bpmnXml, previousNodeId, currentNodeId, null);
        }

        // 处理子节点和条件节点
        processChildNodes(bpmnXml, node, currentNodeId);
    }

    /**
     * 处理子节点和条件节点
     */
    private void processChildNodes(StringBuilder bpmnXml, DingTalkProcessNode node, String currentNodeId) {
        log.error("=== 处理子节点开始 === nodeId={}, type={}, conditionNodes={}, childNode={}", 
                 currentNodeId, node.getType(), 
                 node.getConditionNodes() != null ? node.getConditionNodes().size() : "null",
                 node.getChildNode() != null ? "exists" : "null");
        
        // 处理route节点的条件分支
        if (DingTalkNodeTypeEnum.ROUTE == node.getType()) {
            log.error("=== 进入ROUTE节点处理逻辑 === nodeId={}", currentNodeId);
            boolean hasDefault = false;
            final String[] defaultConditionNodeId = {null};
            boolean hasAnyChild = false;
            
            // 如果conditionNodes为null或空，直接连接到结束事件
            if (node.getConditionNodes() == null || node.getConditionNodes().isEmpty()) {
                log.error("=== 网关没有条件节点，添加到结束连接列表 === {}", currentNodeId);
                nodesNeedingEndConnection.add(currentNodeId);
                return;
            }
            
            for (DingTalkProcessNode conditionNode : node.getConditionNodes()) {
                if (Boolean.TRUE.equals(conditionNode.getIsdefault())) {
                    hasDefault = true;
                    defaultConditionNodeId[0] = conditionNode.getNodeId();
                }
                
                // 处理条件节点的子节点
                if (conditionNode.getChildNode() != null) {
                    hasAnyChild = true;
                    String conditionExpression = buildConditionExpression(conditionNode);
                    processNode(bpmnXml, conditionNode.getChildNode(), null);
                    
                    String childNodeId = nodeIdMapping.get(conditionNode.getChildNode().getNodeId());
                    if (childNodeId != null) {
                        buildSequenceFlow(bpmnXml, currentNodeId, childNodeId, conditionExpression);
                    }
                } else {
                    // 条件节点没有子节点，需要连接到结束事件
                    nodesNeedingEndConnection.add(currentNodeId);
                }
            }
            
            // 如果有默认条件，设置默认流
            if (hasDefault && defaultConditionNodeId[0] != null) {
                DingTalkProcessNode defaultNode = node.getConditionNodes().stream()
                    .filter(cn -> defaultConditionNodeId[0].equals(cn.getNodeId()))
                    .findFirst().orElse(null);
                
                if (defaultNode != null && defaultNode.getChildNode() != null) {
                    String defaultChildId = nodeIdMapping.get(defaultNode.getChildNode().getNodeId());
                    if (defaultChildId != null) {
                        // 设置网关的默认流
                        String flowId = "SequenceFlow_" + IdUtil.getSnowflakeNextIdStr();
                        bpmnXml.append("    <bpmn:sequenceFlow id=\"").append(flowId)
                               .append("\" sourceRef=\"").append(currentNodeId)
                               .append("\" targetRef=\"").append(defaultChildId).append("\"/>\n");
                    }
                } else if (defaultNode != null && defaultNode.getChildNode() == null) {
                    // 默认条件也没有子节点，需要连接到结束事件
                    nodesNeedingEndConnection.add(currentNodeId);
                }
            }
            
            // 如果没有任何子节点，整个网关需要连接到结束事件
            if (!hasAnyChild) {
                log.error("=== 网关没有任何子节点，添加到结束连接列表 === {}", currentNodeId);
                nodesNeedingEndConnection.add(currentNodeId);
            }
        } else if (node.getChildNode() != null) {
            // 处理普通子节点
            processNode(bpmnXml, node.getChildNode(), currentNodeId);
        } else {
            // 普通节点没有子节点，需要连接到结束事件
            log.error("=== 普通节点没有子节点，添加到结束连接列表 === {}", currentNodeId);
            nodesNeedingEndConnection.add(currentNodeId);
        }
    }

    /**
     * 构建开始事件
     */
    private void buildStartEvent(StringBuilder bpmnXml, DingTalkProcessNode node, String nodeId) {
        bpmnXml.append("    <bpmn:startEvent id=\"").append(nodeId)
               .append("\" name=\"").append(StringUtils.hasText(node.getName()) ? node.getName() : "开始")
               .append("\"/>\n");
    }

    /**
     * 构建用户任务
     */
    private void buildUserTask(StringBuilder bpmnXml, DingTalkProcessNode node, String nodeId) {
        bpmnXml.append("    <bpmn:userTask id=\"").append(nodeId)
               .append("\" name=\"").append(StringUtils.hasText(node.getName()) ? node.getName() : "审批任务")
               .append("\"");
        
        // 处理审批人配置
        if (node.getProperties() != null) {
            Map<String, Object> properties = node.getProperties();
            
            // 处理新的格式：commonApprover + userList/roleList
            String commonApprover = (String) properties.get("commonApprover");
            if (StringUtils.hasText(commonApprover)) {
                DingTalkCommonApproverEnum approverType = DingTalkCommonApproverEnum.fromType(commonApprover);
                if (approverType != null) {
                    switch (approverType) {
                        case SPECIFIED_MEMBER -> {
/*                            @SuppressWarnings("unchecked")
                            List<String> userList = (List<String>) properties.get("userList");
                            if (userList != null && !userList.isEmpty()) {
                                if (userList.size() == 1) {
                                    bpmnXml.append(" flowable:assignee=\"").append(userList.get(0)).append("\"");
                                } else {
                                    bpmnXml.append(" flowable:candidateUsers=\"").append(String.join(",", userList)).append("\"");
                                }
                            }*/
                            bpmnXml.append(" flowable:candidateUsers=\"${userList}\"");
                        }
                        case SELF -> {
                            bpmnXml.append(" flowable:assignee=\"${initiator}\"");
                        }
                        case ROLE -> {
                            @SuppressWarnings("unchecked")
                            List<String> roleList = (List<String>) properties.get("roleList");
                            if (roleList != null && !roleList.isEmpty()) {
                                bpmnXml.append(" flowable:candidateGroups=\"").append(String.join(",", roleList)).append("\"");
                            }
                        }
                    }
                }
            }
            
            // 处理审批方式 (actType)
            String actType = (String) properties.get("actType");
            if (StringUtils.hasText(actType)) {
                DingTalkActTypeEnum actTypeEnum = DingTalkActTypeEnum.fromType(actType);
                if (actTypeEnum != null) {
                    switch (actTypeEnum) {
                        case AND -> {
                            // 会签：所有人都需要审批
                            bpmnXml.append(" flowable:completionCondition=\"${nrOfCompletedInstances == nrOfActiveInstances}\"");
                        }
                        case OR -> {
                            // 或签：任意一人审批即可
                            bpmnXml.append(" flowable:completionCondition=\"${nrOfCompletedInstances >= 1}\"");
                        }
                        case DEFAULT -> {
                            // 依次审批：按顺序，默认行为，不需要特殊配置
                        }
                    }
                }
            }
            
            // 处理审批类型 (approvalType)
            String approvalType = (String) properties.get("approvalType");
            if (StringUtils.hasText(approvalType)) {
                DingTalkApprovalTypeEnum approvalTypeEnum = DingTalkApprovalTypeEnum.fromType(approvalType);
                if (approvalTypeEnum == DingTalkApprovalTypeEnum.MANUAL) {
                    // 人工审批，设置表单键
                    bpmnXml.append(" flowable:formKey=\"manual\"");
                }
            }
            
            // 兼容旧格式：actionerRules
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> actionerRules = (List<Map<String, Object>>) properties.get("actionerRules");
            if (actionerRules != null && !actionerRules.isEmpty()) {
                String assignee = extractAssignee(actionerRules);
                String candidateUsers = extractCandidateUsers(actionerRules);
                String candidateGroups = extractCandidateGroups(actionerRules);
                
                if (StringUtils.hasText(assignee)) {
                    bpmnXml.append(" flowable:assignee=\"").append(assignee).append("\"");
                } else if (StringUtils.hasText(candidateUsers)) {
                    bpmnXml.append(" flowable:candidateUsers=\"").append(candidateUsers).append("\"");
                } else if (StringUtils.hasText(candidateGroups)) {
                    bpmnXml.append(" flowable:candidateGroups=\"").append(candidateGroups).append("\"");
                }
            }
            
            // 兼容旧格式：activateType
            String activateType = (String) properties.get("activateType");
            if ("ALL".equals(activateType)) {
                bpmnXml.append(" flowable:completionCondition=\"${nrOfCompletedInstances == nrOfActiveInstances}\"");
            }
        }
        
        bpmnXml.append("/>\n");
    }

    /**
     * 构建排他网关
     */
    private void buildExclusiveGateway(StringBuilder bpmnXml, DingTalkProcessNode node, String nodeId) {
        bpmnXml.append("    <bpmn:exclusiveGateway id=\"").append(nodeId)
               .append("\" name=\"").append(StringUtils.hasText(node.getName()) ? node.getName() : "条件分支")
               .append("\"/>\n");
    }

    /**
     * 构建服务任务
     */
    private void buildServiceTask(StringBuilder bpmnXml, DingTalkProcessNode node, String nodeId) {
        bpmnXml.append("    <bpmn:serviceTask id=\"").append(nodeId)
               .append("\" name=\"").append(StringUtils.hasText(node.getName()) ? node.getName() : "抄送通知")
               .append("\" flowable:class=\"com.sf.form.service.NotificationService\"/>\n");
    }

    /**
     * 检查是否为自动审批节点
     */
    private boolean isAutoApprovalNode(DingTalkProcessNode node) {
        if (node.getProperties() == null) {
            return false;
        }
        
        String approvalType = (String) node.getProperties().get("approvalType");
        if (StringUtils.hasText(approvalType)) {
            DingTalkApprovalTypeEnum approvalTypeEnum = DingTalkApprovalTypeEnum.fromType(approvalType);
            return approvalTypeEnum == DingTalkApprovalTypeEnum.AUTO_AGREE || 
                   approvalTypeEnum == DingTalkApprovalTypeEnum.AUTO_REFUSE;
        }
        
        return false;
    }

    /**
     * 构建自动审批任务
     */
    private void buildAutoApprovalTask(StringBuilder bpmnXml, DingTalkProcessNode node, String nodeId) {
        String approvalType = (String) node.getProperties().get("approvalType");
        DingTalkApprovalTypeEnum approvalTypeEnum = DingTalkApprovalTypeEnum.fromType(approvalType);
        
        String serviceClass;
        String taskName;
        
        if (approvalTypeEnum == DingTalkApprovalTypeEnum.AUTO_AGREE) {
            serviceClass = "com.sf.form.service.AutoApproveService";
            taskName = StringUtils.hasText(node.getName()) ? node.getName() : "自动通过";
        } else if (approvalTypeEnum == DingTalkApprovalTypeEnum.AUTO_REFUSE) {
            serviceClass = "com.sf.form.service.AutoRejectService";
            taskName = StringUtils.hasText(node.getName()) ? node.getName() : "自动拒绝";
        } else {
            // 默认情况，不应该到达这里
            serviceClass = "com.sf.form.service.AutoApproveService";
            taskName = StringUtils.hasText(node.getName()) ? node.getName() : "自动审批";
        }
        
        bpmnXml.append("    <bpmn:serviceTask id=\"").append(nodeId)
               .append("\" name=\"").append(taskName)
               .append("\" flowable:class=\"").append(serviceClass).append("\"/>\n");
    }

    /**
     * 构建序列流
     */
    private void buildSequenceFlow(StringBuilder bpmnXml, String sourceRef, String targetRef, String conditionExpression) {
        String flowId = "SequenceFlow_" + IdUtil.getSnowflakeNextIdStr();
        bpmnXml.append("    <bpmn:sequenceFlow id=\"").append(flowId)
               .append("\" sourceRef=\"").append(sourceRef)
               .append("\" targetRef=\"").append(targetRef).append("\"");
        
        if (StringUtils.hasText(conditionExpression)) {
            bpmnXml.append(">\n      <bpmn:conditionExpression xsi:type=\"bpmn:tFormalExpression\">")
                   .append(conditionExpression)
                   .append("</bpmn:conditionExpression>\n    </bpmn:sequenceFlow>\n");
        } else {
            bpmnXml.append("/>\n");
        }
    }

    /**
     * 生成BPMN节点ID
     */
    private String generateBpmnNodeId(DingTalkProcessNode node) {
        String prefix = switch (node.getType()) {
            case START -> "StartEvent_";
            case APPROVER -> {
                // 检查是否为自动审批节点
                if (isAutoApprovalNode(node)) {
                    yield "ServiceTask_";
                } else {
                    yield "UserTask_";
                }
            }
            case ROUTE -> "Gateway_";
            case NOTIFIER -> "ServiceTask_";
            case AUDIT -> "UserTask_";
            default -> "Task_";
        };
        
        return prefix + node.getNodeId().replaceAll("[^a-zA-Z0-9]", "_");
    }

    /**
     * 构建条件表达式
     */
    private String buildConditionExpression(DingTalkProcessNode conditionNode) {
        if (Boolean.TRUE.equals(conditionNode.getIsdefault())) {
            return null; // 默认条件不需要表达式
        }

        Map<String, Object> properties = conditionNode.getProperties();
        if (properties == null) {
            return "${true}"; // 默认为真
        }

        @SuppressWarnings("unchecked")
        List<List<Map<String, Object>>> conditions = (List<List<Map<String, Object>>>) properties.get("conditions");
        if (conditions == null || conditions.isEmpty()) {
            return "${true}"; // 默认为真
        }

        try {
            // 使用条件转换器转换复杂条件
            String expression = conditionConverter.convertConditions(conditions);
            String description = conditionConverter.getConditionDescription(conditions);
            
            log.debug("节点 {} 的条件描述: {}", conditionNode.getNodeId(), description);
            log.debug("节点 {} 的条件表达式: {}", conditionNode.getNodeId(), expression);
            
            return expression;
        } catch (Exception e) {
            log.warn("转换条件表达式失败，使用默认条件: {}", e.getMessage());
            return "${true}";
        }
    }

    /**
     * 提取审批人信息
     */
    private String extractAssignee(List<Map<String, Object>> actionerRules) {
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
     * 提取候选用户列表
     */
    private String extractCandidateUsers(List<Map<String, Object>> actionerRules) {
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
     * 提取候选组列表
     */
    private String extractCandidateGroups(List<Map<String, Object>> actionerRules) {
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