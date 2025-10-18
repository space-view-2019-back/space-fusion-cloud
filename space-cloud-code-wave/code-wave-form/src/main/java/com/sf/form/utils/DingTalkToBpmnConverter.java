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
    private final Map<String, String> conditionNodeExpressions = new HashMap<>();
    private final Map<String, Boolean> conditionNodeIsDefault = new HashMap<>();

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
            conditionNodeExpressions.clear();
            conditionNodeIsDefault.clear();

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
        
        // 打印调试信息
        log.info("=== nodesNeedingEndConnection 集合内容: {}", nodesNeedingEndConnection);
        
        // 检查是否需要创建主结束事件
        boolean needsMainEndEvent = false;
        String mainEndEventId = null;
        
        // 检查是否有普通节点需要连接到主结束事件（非条件分支）
        for (String nodeId : nodesNeedingEndConnection) {
            if (!nodeId.contains("_") || !nodeId.startsWith("Gateway_")) {
                needsMainEndEvent = true;
                break;
            }
        }
        
        // 只有当确实需要时才创建主结束事件
        if (needsMainEndEvent) {
            mainEndEventId = "EndEvent_" + IdUtil.getSnowflakeNextIdStr();
            bpmnXml.append("    <bpmn:endEvent id=\"").append(mainEndEventId).append("\" name=\"结束\"/>\n");
            log.info("=== 创建主结束事件 === {}", mainEndEventId);
        } else {
            log.info("=== 所有节点都有独立结束事件，跳过主结束事件创建 ===");
        }
        
        // 为需要连接到结束事件的节点添加序列流
        for (String nodeId : nodesNeedingEndConnection) {
            log.info("=== 处理需要连接到结束事件的节点: {}", nodeId);
            
            // 现在只处理普通节点，条件分支已经在processChildNodes中处理了
            if (mainEndEventId != null) {
                String flowId = "SequenceFlow_" + IdUtil.getSnowflakeNextIdStr();
                bpmnXml.append("    <bpmn:sequenceFlow id=\"").append(flowId)
                       .append("\" sourceRef=\"").append(nodeId)
                       .append("\" targetRef=\"").append(mainEndEventId).append("\"/>\n");
            } else {
                log.warn("=== 节点需要连接到结束事件，但主结束事件未创建 === {}", nodeId);
            }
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
            // 检查上一个节点是否是排他网关（审批任务的通过分支）
            if (previousNodeId.startsWith("Gateway_")) {
                log.info("=== 添加审批通过分支序列流 === SourceRef: {}, TargetRef: {}", previousNodeId, currentNodeId);
                buildApprovalPassSequenceFlow(bpmnXml, previousNodeId, currentNodeId);
            } else {
                log.error("=== 添加普通序列流 === SourceRef: {}, TargetRef: {}", previousNodeId, currentNodeId);
                buildSequenceFlow(bpmnXml, previousNodeId, currentNodeId, null);
            }
        }

        // 处理子节点和条件节点
        processChildNodes(bpmnXml, node, currentNodeId);
    }

    /**
     * 处理节点但不创建序列流（用于条件分支的子节点）
     */
    private void processNodeWithoutSequenceFlow(StringBuilder bpmnXml, DingTalkProcessNode node) {
        if (node == null) {
            return;
        }
        
        String nodeId = generateBpmnNodeId(node);
        log.info("=== 处理节点（不创建序列流）=== nodeId={}, type={}", nodeId, node.getType());
        
        // 将节点ID映射添加到映射表中
        nodeIdMapping.put(node.getNodeId(), nodeId);
        
        // 根据节点类型构建对应的BPMN元素
        switch (node.getType()) {
            case START:
                buildStartEvent(bpmnXml, node, nodeId);
                break;
            case APPROVER:
                buildUserTask(bpmnXml, node, nodeId);
                break;
            case ROUTE:
                buildExclusiveGateway(bpmnXml, node, nodeId);
                break;
            case CONDITION:
                // 条件节点不需要独立的BPMN元素，只需要处理条件表达式
                break;
            case NOTIFIER:
                buildServiceTask(bpmnXml, node, nodeId);
                break;
            case AUDIT:
                buildUserTask(bpmnXml, node, nodeId);
                break;
            default:
                log.warn("未知节点类型: {}", node.getType());
                break;
        }
        
        // 处理子节点（递归调用，但不创建序列流）
        if (node.getChildNode() != null) {
            processNodeWithoutSequenceFlow(bpmnXml, node.getChildNode());
        }
    }

    /**
     * 处理子节点和条件节点
     */
    private void processChildNodes(StringBuilder bpmnXml, DingTalkProcessNode node, String currentNodeId) {
        log.info("=== 处理子节点开始 === nodeId={}, type={}, conditionNodes={}, childNode={}", 
                 currentNodeId, node.getType(), 
                 node.getConditionNodes() != null ? node.getConditionNodes().size() : "null",
                 node.getChildNode() != null ? "exists" : "null");
        
        // 处理route节点的条件分支
        if (DingTalkNodeTypeEnum.ROUTE == node.getType()) {
            log.info("=== 进入ROUTE节点处理逻辑 === nodeId={}", currentNodeId);
            
            // 处理ROUTE节点的直接子节点（如抄送节点）
            if (node.getChildNode() != null) {
                log.info("=== ROUTE节点有直接子节点，处理抄送节点 === childNodeId: {}", node.getChildNode().getNodeId());
                // 处理子节点，但不创建序列流（序列流在下面单独创建）
                processNodeWithoutSequenceFlow(bpmnXml, node.getChildNode());
                
                String childNodeId = nodeIdMapping.get(node.getChildNode().getNodeId());
                if (childNodeId != null) {
                    // 创建从ROUTE节点到子节点的序列流（无条件表达式）
                    log.info("=== 添加ROUTE到子节点的序列流 === SourceRef: {}, TargetRef: {}", currentNodeId, childNodeId);
                    buildSequenceFlow(bpmnXml, currentNodeId, childNodeId, null);
                    
                    // 从结束连接列表中移除子节点，避免重复创建序列流
                    nodesNeedingEndConnection.remove(childNodeId);
                    log.info("=== 从结束连接列表中移除ROUTE子节点 === {}", childNodeId);
                }
            }
            
            // 如果conditionNodes为null或空，直接连接到结束事件
            if (node.getConditionNodes() == null || node.getConditionNodes().isEmpty()) {
                log.info("=== 网关没有条件节点，添加到结束连接列表 === {}", currentNodeId);
                nodesNeedingEndConnection.add(currentNodeId);
                return;
            }
            
            // 处理每个条件分支
            log.info("=== 处理条件节点开始 === 条件节点数量: {}", node.getConditionNodes().size());
            Set<String> processedConditionNodes = new HashSet<>();
            for (int i = 0; i < node.getConditionNodes().size(); i++) {
                DingTalkProcessNode conditionNode = node.getConditionNodes().get(i);
                log.info("=== 条件节点[{}] === nodeId: {}, isDefault: {}, childNode: {}", 
                        i, conditionNode.getNodeId(), conditionNode.getIsdefault(), 
                        conditionNode.getChildNode() != null ? conditionNode.getChildNode().getNodeId() : "null");
                
                // 检查是否已经处理过相同的条件节点
                if (processedConditionNodes.contains(conditionNode.getNodeId())) {
                    log.warn("=== 发现重复的条件节点，跳过 === {}", conditionNode.getNodeId());
                    continue;
                }
                processedConditionNodes.add(conditionNode.getNodeId());
                
                // 缓存条件节点信息，用于后续查找
                cacheConditionNodeIsDefault(conditionNode.getNodeId(), conditionNode.getIsdefault());
                
                // 处理条件节点的子节点
                if (conditionNode.getChildNode() != null) {
                    // 直接处理子节点，但不创建序列流（序列流在下面单独创建）
                    processNodeWithoutSequenceFlow(bpmnXml, conditionNode.getChildNode());
                    
                    String childNodeId = nodeIdMapping.get(conditionNode.getChildNode().getNodeId());
                    if (childNodeId != null) {
                        // 根据是否为默认分支来决定是否创建条件表达式
                        String conditionExpression = null;
                        if (!Boolean.TRUE.equals(conditionNode.getIsdefault())) {
                            // 非默认分支才构建条件表达式
                            conditionExpression = buildConditionExpression(conditionNode);
                            log.info("=== 构建条件表达式 === conditionNodeId: {}, isDefault: {}, expression: {}", 
                                    conditionNode.getNodeId(), conditionNode.getIsdefault(), conditionExpression);
                            // 缓存条件表达式
                            cacheConditionExpression(conditionNode.getNodeId(), conditionExpression);
                        } else {
                            log.info("=== 默认分支，不创建条件表达式 === conditionNodeId: {}, isDefault: {}", 
                                    conditionNode.getNodeId(), conditionNode.getIsdefault());
                        }
                        
                        // 创建序列流
                        log.info("=== 添加条件序列流 === SourceRef: {}, TargetRef: {}, Condition: {}", currentNodeId, childNodeId, conditionExpression);
                        buildSequenceFlow(bpmnXml, currentNodeId, childNodeId, conditionExpression);
                        
                        // 从结束连接列表中移除子节点，避免重复创建序列流
                        nodesNeedingEndConnection.remove(childNodeId);
                        log.info("=== 从结束连接列表中移除条件分支子节点 === {}", childNodeId);
                    }
                } else {
                    // 条件节点没有子节点时，直接创建到结束事件的序列流
                    // 根据是否为默认分支来决定是否创建条件表达式
                    String conditionExpression = null;
                    if (!Boolean.TRUE.equals(conditionNode.getIsdefault())) {
                        // 非默认分支才构建条件表达式
                        conditionExpression = buildConditionExpression(conditionNode);
                        log.info("=== 条件分支无子节点，构建条件表达式 === conditionNodeId: {}, isDefault: {}, expression: {}", 
                                conditionNode.getNodeId(), conditionNode.getIsdefault(), conditionExpression);
                        // 缓存条件表达式
                        cacheConditionExpression(conditionNode.getNodeId(), conditionExpression);
                    } else {
                        log.info("=== 默认分支无子节点，不创建条件表达式 === conditionNodeId: {}, isDefault: {}", 
                                conditionNode.getNodeId(), conditionNode.getIsdefault());
                    }
                    
                    log.info("条件分支 {} 没有子节点，将直接创建到结束事件的序列流", conditionNode.getNodeId());
                    
                    // 直接在这里创建到结束事件的序列流，而不是添加到列表中
                    // 这样避免在结束连接处理时重复创建
                }
            }
        } else if (node.getChildNode() != null) {
            // 处理普通子节点
            // 如果是审批任务，子节点应该连接到排他网关而不是审批任务本身
            if (node.getType() == DingTalkNodeTypeEnum.APPROVER && !isAutoApprovalNode(node)) {
                // 审批任务有子节点，需要连接到排他网关
                String gatewayId = nodeIdMapping.get(node.getNodeId() + "_gateway");
                if (gatewayId != null) {
                    log.info("=== 审批任务子节点连接到排他网关 === 审批任务: {}, 排他网关: {}", currentNodeId, gatewayId);
                    // 处理子节点，通过分支的序列流将在processNode方法中创建
                    processNode(bpmnXml, node.getChildNode(), gatewayId);
                } else {
                    log.warn("=== 审批任务未找到对应的排他网关 === {}", currentNodeId);
                    processNode(bpmnXml, node.getChildNode(), currentNodeId);
                }
            } else {
                // 其他类型的节点，子节点直接连接到当前节点
                processNode(bpmnXml, node.getChildNode(), currentNodeId);
            }
        } else {
            // 普通节点没有子节点，需要连接到结束事件
            if (node.getType() == DingTalkNodeTypeEnum.APPROVER && !isAutoApprovalNode(node)) {
                // 审批任务没有子节点，排他网关需要连接到结束事件
                String gatewayId = nodeIdMapping.get(node.getNodeId() + "_gateway");
                if (gatewayId != null) {
                    log.info("=== 审批任务没有子节点，排他网关添加到结束连接列表 === 审批任务: {}, 排他网关: {}", currentNodeId, gatewayId);
                    nodesNeedingEndConnection.add(gatewayId);
                } else {
                    log.warn("=== 审批任务未找到对应的排他网关，使用原节点ID === {}", currentNodeId);
                    nodesNeedingEndConnection.add(currentNodeId);
                }
            } else {
                log.info("=== 普通节点没有子节点，添加到结束连接列表 === {}", currentNodeId);
                nodesNeedingEndConnection.add(currentNodeId);
            }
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
     * 构建用户任务 - 使用节点前缀方式
     */
    private void buildUserTask(StringBuilder bpmnXml, DingTalkProcessNode node, String nodeId) {
        bpmnXml.append("    <bpmn:userTask id=\"").append(nodeId)
               .append("\" name=\"").append(StringUtils.hasText(node.getName()) ? node.getName() : "审批任务")
               .append("\"");
        
        // 生成节点前缀
        String nodePrefix = generateNodePrefix(node);
        
        // 处理审批人配置 - 使用节点前缀变量
        if (node.getProperties() != null) {
            Map<String, Object> properties = node.getProperties();
            
            // 处理新的格式：commonApprover + userList/roleList
            String commonApprover = (String) properties.get("commonApprover");
            if (StringUtils.hasText(commonApprover)) {
                DingTalkCommonApproverEnum approverType = DingTalkCommonApproverEnum.fromType(commonApprover);
                if (approverType != null) {
                    switch (approverType) {
                        case SPECIFIED_MEMBER -> {
                            @SuppressWarnings("unchecked")
                            List<String> userList = (List<String>) properties.get("userList");
                            if (userList != null && !userList.isEmpty()) {
                                if (userList.size() == 1) {
                                    bpmnXml.append(" flowable:assignee=\"${").append(nodePrefix).append("assignee}\"");
                                } else {
                                    bpmnXml.append(" flowable:candidateUsers=\"${").append(nodePrefix).append("candidateUsers}\"");
                                }
                            }
                        }
                        case SELF -> {
                            bpmnXml.append(" flowable:assignee=\"${initiator}\"");
                        }
                        case ROLE -> {
                            bpmnXml.append(" flowable:candidateGroups=\"${").append(nodePrefix).append("candidateGroups}\"");
                        }
                    }
                }
            }
            
            // 处理审批方式 (actType) - 使用固定的BPMN表达式
            String actType = (String) properties.get("actType");
            if (StringUtils.hasText(actType)) {
                DingTalkActTypeEnum actTypeEnum = DingTalkActTypeEnum.fromType(actType);
                if (actTypeEnum != null) {
                    switch (actTypeEnum) {
                        case AND -> {
                            // 会签：所有人都需要审批 - 固定表达式
                            bpmnXml.append(" flowable:completionCondition=\"${nrOfCompletedInstances == nrOfActiveInstances}\"");
                        }
                        case OR -> {
                            // 或签：任意一人审批即可 - 固定表达式
                            bpmnXml.append(" flowable:completionCondition=\"${nrOfCompletedInstances >= 1}\"");
                        }
/*                        case DEFAULT -> {
                            // 依次审批：按顺序，默认行为，不需要特殊配置
                        }*/
                    }
                }
            }
            
            // 处理审批类型 (approvalType) - 使用节点前缀
            String approvalType = (String) properties.get("approvalType");
            if (StringUtils.hasText(approvalType)) {
                DingTalkApprovalTypeEnum approvalTypeEnum = DingTalkApprovalTypeEnum.fromType(approvalType);
                if (approvalTypeEnum == DingTalkApprovalTypeEnum.MANUAL) {
                    // 人工审批，设置表单键
                    bpmnXml.append(" flowable:formKey=\"${").append(nodePrefix).append("formKey}\"");
                }
            }
            
            // 旧格式已移除：不再处理 actionerRules 与 activateType
        }
        
        bpmnXml.append("/>\n");
        
        // 为审批任务添加拒绝处理逻辑
        buildApprovalRejectionLogic(bpmnXml, node, nodeId);
    }

    /**
     * 构建审批拒绝处理逻辑
     * 在审批任务后添加排他网关，根据审批结果决定流程走向
     */
    private void buildApprovalRejectionLogic(StringBuilder bpmnXml, DingTalkProcessNode node, String userTaskId) {
        // 生成排他网关ID
        String gatewayId = "Gateway_" + IdUtil.getSnowflakeNextIdStr();
        
        // 生成拒绝结束事件ID
        String rejectEndEventId = "EndEvent_Reject_" + IdUtil.getSnowflakeNextIdStr();
        
        // 创建排他网关
        bpmnXml.append("    <bpmn:exclusiveGateway id=\"").append(gatewayId)
               .append("\" name=\"审批结果判断\"/>\n");
        
        // 创建拒绝结束事件
        bpmnXml.append("    <bpmn:endEvent id=\"").append(rejectEndEventId)
               .append("\" name=\"审批拒绝\"/>\n");
        
        // 从审批任务到排他网关的序列流
        String flow1Id = "SequenceFlow_" + IdUtil.getSnowflakeNextIdStr();
        bpmnXml.append("    <bpmn:sequenceFlow id=\"").append(flow1Id)
               .append("\" sourceRef=\"").append(userTaskId)
               .append("\" targetRef=\"").append(gatewayId).append("\"/>\n");
        
        // 从排他网关到拒绝结束事件的序列流（拒绝分支）
        String flow2Id = "SequenceFlow_" + IdUtil.getSnowflakeNextIdStr();
        bpmnXml.append("    <bpmn:sequenceFlow id=\"").append(flow2Id)
               .append("\" sourceRef=\"").append(gatewayId)
               .append("\" targetRef=\"").append(rejectEndEventId)
               .append("\" name=\"拒绝\">\n");
        bpmnXml.append("      <bpmn:conditionExpression xsi:type=\"bpmn:tFormalExpression\">")
               .append("${approved == false}</bpmn:conditionExpression>\n");
        bpmnXml.append("    </bpmn:sequenceFlow>\n");
        
        // 检查审批任务是否有子节点
        boolean hasChildNode = node.getChildNode() != null;
        
        if (!hasChildNode) {
            // 如果没有子节点，创建一个默认的通过分支到主结束事件
            String passEndEventId = "EndEvent_" + IdUtil.getSnowflakeNextIdStr();
            bpmnXml.append("    <bpmn:endEvent id=\"").append(passEndEventId)
                   .append("\" name=\"结束\"/>\n");
            
            // 从排他网关到主结束事件的序列流（通过分支）
            String flow3Id = "SequenceFlow_" + IdUtil.getSnowflakeNextIdStr();
            bpmnXml.append("    <bpmn:sequenceFlow id=\"").append(flow3Id)
                   .append("\" sourceRef=\"").append(gatewayId)
                   .append("\" targetRef=\"").append(passEndEventId)
                   .append("\" name=\"通过\">\n");
            bpmnXml.append("      <bpmn:conditionExpression xsi:type=\"bpmn:tFormalExpression\">")
                   .append("${approved == true}</bpmn:conditionExpression>\n");
            bpmnXml.append("    </bpmn:sequenceFlow>\n");
            
            // 将主结束事件添加到结束连接列表
            nodesNeedingEndConnection.add(passEndEventId);
        }
        
        // 将排他网关添加到节点映射中，以便后续处理子节点时使用
        String originalNodeId = node.getNodeId();
        nodeIdMapping.put(originalNodeId + "_gateway", gatewayId);
        
        log.info("=== 为审批任务 {} 添加拒绝处理逻辑，排他网关: {}, 拒绝结束事件: {}, 有子节点: {} ===", 
                userTaskId, gatewayId, rejectEndEventId, hasChildNode);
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
        log.error("=== buildSequenceFlow === FlowID: {}, SourceRef: {}, TargetRef: {}, Condition: {}", flowId, sourceRef, targetRef, conditionExpression);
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
     * 构建带变量表达式的序列流
     */
    private void buildSequenceFlowWithVariable(StringBuilder bpmnXml, String sourceRef, String targetRef, String variableName) {
        String flowId = "SequenceFlow_" + IdUtil.getSnowflakeNextIdStr();
        log.error("=== buildSequenceFlowWithVariable === FlowID: {}, SourceRef: {}, TargetRef: {}, Variable: {}", flowId, sourceRef, targetRef, variableName);
        bpmnXml.append("    <bpmn:sequenceFlow id=\"").append(flowId)
               .append("\" sourceRef=\"").append(sourceRef)
               .append("\" targetRef=\"").append(targetRef).append("\"");
        
        if (StringUtils.hasText(variableName)) {
            bpmnXml.append(">\n      <bpmn:conditionExpression xsi:type=\"bpmn:tFormalExpression\">")
                   .append("${").append(variableName).append("}")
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
     * 生成节点前缀（用于变量名）
     * 格式：节点类型_节点ID_
     */
    private String generateNodePrefix(DingTalkProcessNode node) {
        String nodeType = node.getType().getType().toLowerCase();
        String nodeId = node.getNodeId().replaceAll("[^a-zA-Z0-9]", "_");
        return nodeType + "_" + nodeId + "_";
    }

    /**
     * 构建条件表达式
     */
    private String buildConditionExpression(DingTalkProcessNode conditionNode) {
        // 注意：默认分支不应该调用此方法，应该在调用前检查isdefault
        if (Boolean.TRUE.equals(conditionNode.getIsdefault())) {
            log.warn("默认分支不应该构建条件表达式，节点ID: {}", conditionNode.getNodeId());
            return null; // 返回null表示不需要条件表达式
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
            
            log.info("节点 {} 的条件描述: {}", conditionNode.getNodeId(), description);
            log.info("节点 {} 的条件表达式: {}", conditionNode.getNodeId(), expression);
            
            return expression;
        } catch (Exception e) {
            log.warn("转换条件表达式失败，使用默认条件: {}", e.getMessage());
            return "${true}";
        }
    }

    /**
     * 提取审批人信息
     */
    // 旧格式已移除：不再支持从 actionerRules 提取审批人
    // 保留空实现位置以避免误调用（当前代码不再调用）
    // private String extractAssignee(...) { }

    /**
     * 提取候选用户列表
     */
    // 旧格式已移除：不再支持从 actionerRules 提取候选用户
    // private String extractCandidateUsers(...) { }

    /**
     * 提取候选组列表
     */
    // 旧格式已移除：不再支持从 actionerRules 提取候选组
    // private String extractCandidateGroups(...) { }

    /**
     * 缓存条件节点表达式
     */
    private void cacheConditionExpression(String conditionNodeId, String expression) {
        conditionNodeExpressions.put(conditionNodeId, expression);
        log.info("=== 缓存条件表达式 === conditionNodeId: {}, expression: {}", conditionNodeId, expression);
    }
    
    /**
     * 查找条件节点表达式
     */
    private String findConditionExpression(String conditionNodeId) {
        String expression = conditionNodeExpressions.getOrDefault(conditionNodeId, "${true}");
        log.info("=== 查找条件表达式 === conditionNodeId: {}, found: {}, expression: {}", 
                conditionNodeId, conditionNodeExpressions.containsKey(conditionNodeId), expression);
        return expression;
    }
    
    /**
     * 缓存条件节点默认状态
     */
    private void cacheConditionNodeIsDefault(String conditionNodeId, Boolean isDefault) {
        conditionNodeIsDefault.put(conditionNodeId, isDefault);
        log.info("=== 缓存条件节点默认状态 === conditionNodeId: {}, isDefault: {}", conditionNodeId, isDefault);
    }
    
    /**
     * 查找条件节点默认状态
     */
    private Boolean findConditionNodeIsDefault(String conditionNodeId) {
        Boolean isDefault = conditionNodeIsDefault.getOrDefault(conditionNodeId, false);
        log.info("=== 查找条件节点默认状态 === conditionNodeId: {}, isDefault: {}", conditionNodeId, isDefault);
        return isDefault;
    }
    
    /**
     * 创建审批通过分支的序列流
     * 这个方法会在处理审批任务的子节点时被调用
     */
    private void createApprovalPassSequenceFlow(StringBuilder bpmnXml, String gatewayId) {
        // 注意：这个方法只创建序列流的开始部分，targetRef会在后续处理子节点时确定
        // 这里我们创建一个占位符，实际的targetRef会在processNode方法中设置
        log.info("=== 创建审批通过分支序列流占位符 === 排他网关: {}", gatewayId);
        // 实际的序列流创建将在processNode方法中完成
    }
    
    /**
     * 构建审批通过分支的序列流
     * 注意：只有当审批任务有子节点时才调用此方法
     */
    private void buildApprovalPassSequenceFlow(StringBuilder bpmnXml, String sourceRef, String targetRef) {
        String flowId = "SequenceFlow_" + IdUtil.getSnowflakeNextIdStr();
        log.info("=== buildApprovalPassSequenceFlow === FlowID: {}, SourceRef: {}, TargetRef: {}", flowId, sourceRef, targetRef);
        bpmnXml.append("    <bpmn:sequenceFlow id=\"").append(flowId)
               .append("\" sourceRef=\"").append(sourceRef)
               .append("\" targetRef=\"").append(targetRef)
               .append("\" name=\"通过\">\n");
        bpmnXml.append("      <bpmn:conditionExpression xsi:type=\"bpmn:tFormalExpression\">")
               .append("${approved == true}</bpmn:conditionExpression>\n");
        bpmnXml.append("    </bpmn:sequenceFlow>\n");
    }
} 