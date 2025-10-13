package com.sf.form.validator;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.core.exception.InvalidParamException;
import com.sf.form.model.dto.DingTalkProcessNodeDTO;
import com.sf.form.model.dto.DingTalkProcessNodeSubmitDTO;
import com.sf.form.model.dto.DingTalkProcessNodeSubmitPropertiesDTO;
import com.sf.form.model.enums.DingTalkNodeTypeEnum;
import com.sf.form.model.vo.ProcessConfigInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 钉钉流程节点配置校验器
 * 用于校验前端传入的钉钉流程节点配置与低代码定义的流程配置是否一致
 *
 * @author system
 * @since 2025-01-15
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DingTalkProcessNodeValidator {

    private final ObjectMapper objectMapper;

    /**
     * 校验钉钉流程节点配置
     *
     * @param processNodeConfig 前端传入的钉钉流程节点配置
     * @param processConfig     低代码定义的流程配置
     */
    public void validateProcessNodeConfig(DingTalkProcessNodeDTO processNodeConfig, ProcessConfigInfo processConfig) {
        log.info("开始校验钉钉流程节点配置");

        if (processNodeConfig == null) {
            throw new InvalidParamException("钉钉流程节点配置不能为空");
        }

        if (processConfig == null || !StringUtils.hasText(processConfig.getProcessJson())) {
            throw new InvalidParamException("流程配置信息不完整，无法进行校验");
        }

        try {
            // 1. 解析低代码定义的流程配置
            DingTalkProcessNodeDTO definedProcessConfig = parseProcessJson(processConfig.getProcessJson());
            
            // 2. 校验流程结构
            validateProcessStructure(processNodeConfig, definedProcessConfig);
            
            // 3. 校验节点配置
            validateNodeConfigurations(processNodeConfig, definedProcessConfig);
            
            // 4. 校验审批人范围
            validateApproverRanges(processNodeConfig, definedProcessConfig);
            
            // 5. 校验条件表达式
            validateConditionExpressions(processNodeConfig, definedProcessConfig);
            
            log.info("钉钉流程节点配置校验通过");
            
        } catch (Exception e) {
            log.error("钉钉流程节点配置校验失败", e);
            if (e instanceof InvalidParamException) {
                throw e;
            }
            throw new InvalidParamException("流程节点配置校验失败: " + e.getMessage());
        }
    }

    /**
     * 校验提交结构版本的流程节点配置
     */
    public void validateProcessNodeConfig(DingTalkProcessNodeSubmitDTO processNodeConfig, ProcessConfigInfo processConfig) {
        log.info("开始校验钉钉流程提交节点配置");

        if (processNodeConfig == null) {
            throw new InvalidParamException("钉钉流程节点配置不能为空");
        }

        if (processConfig == null || !StringUtils.hasText(processConfig.getProcessJson())) {
            throw new InvalidParamException("流程配置信息不完整，无法进行校验");
        }

        try {
            // 1. 解析低代码定义的流程配置（定义侧仍为完整DTO）
            DingTalkProcessNodeDTO definedProcessConfig = parseProcessJson(processConfig.getProcessJson());

            // 2. 校验流程结构（基于节点id和type）
            validateProcessStructureSubmit(processNodeConfig, definedProcessConfig);

            // 3. 校验节点配置存在性与基本范围（基于 propertiesDTO 的关键字段）
            validateNodeConfigurationsSubmit(processNodeConfig, definedProcessConfig);

            // 4. 提交不校验条件表达式（提交侧不再传条件与条件分支）

            log.info("钉钉流程提交节点配置校验通过");
        } catch (Exception e) {
            log.error("钉钉流程提交节点配置校验失败", e);
            if (e instanceof InvalidParamException) {
                throw e;
            }
            throw new InvalidParamException("流程节点配置校验失败: " + e.getMessage());
        }
    }

    private void validateProcessStructureSubmit(DingTalkProcessNodeSubmitDTO submittedConfig, DingTalkProcessNodeDTO definedConfig) {
        Set<String> submittedNodeIds = collectAllNodeIdsSubmit(submittedConfig);
        Set<String> definedNodeIds = collectAllNodeIds(definedConfig);

        if (!submittedNodeIds.equals(definedNodeIds)) {
            Set<String> missingNodes = new HashSet<>(definedNodeIds);
            missingNodes.removeAll(submittedNodeIds);

            Set<String> extraNodes = new HashSet<>(submittedNodeIds);
            extraNodes.removeAll(definedNodeIds);

            StringBuilder errorMsg = new StringBuilder("流程节点结构不匹配：");
            if (!missingNodes.isEmpty()) {
                errorMsg.append("缺少节点：").append(missingNodes);
            }
            if (!extraNodes.isEmpty()) {
                errorMsg.append("多余节点：").append(extraNodes);
            }

            throw new InvalidParamException(errorMsg.toString());
        }

        // 校验节点类型匹配
        Map<String, DingTalkNodeTypeEnum> submittedTypes = collectNodeTypesSubmit(submittedConfig);
        Map<String, DingTalkNodeTypeEnum> definedTypes = collectNodeTypes(definedConfig);
        for (String nodeId : submittedTypes.keySet()) {
            DingTalkNodeTypeEnum st = submittedTypes.get(nodeId);
            DingTalkNodeTypeEnum dt = definedTypes.get(nodeId);
            if (!Objects.equals(st, dt)) {
                throw new InvalidParamException(String.format("节点[%s]类型不匹配，期望：%s，实际：%s", nodeId, dt, st));
            }
        }
    }

    private Set<String> collectAllNodeIdsSubmit(DingTalkProcessNodeSubmitDTO node) {
        Set<String> ids = new HashSet<>();
        if (node == null) {
            return ids;
        }
        if (StringUtils.hasText(node.getNodeId())) {
            ids.add(node.getNodeId());
        }
        if (node.getChildNode() != null) {
            ids.addAll(collectAllNodeIdsSubmit(node.getChildNode()));
        }
        // 提交侧不再包含条件分支
        return ids;
    }

    private Map<String, DingTalkNodeTypeEnum> collectNodeTypesSubmit(DingTalkProcessNodeSubmitDTO node) {
        Map<String, DingTalkNodeTypeEnum> types = new HashMap<>();
        if (node == null) {
            return types;
        }
        if (StringUtils.hasText(node.getNodeId()) && node.getType() != null) {
            types.put(node.getNodeId(), node.getType());
        }
        if (node.getChildNode() != null) {
            types.putAll(collectNodeTypesSubmit(node.getChildNode()));
        }
        // 提交侧不再包含条件分支
        return types;
    }

    private void validateNodeConfigurationsSubmit(DingTalkProcessNodeSubmitDTO submittedConfig, DingTalkProcessNodeDTO definedConfig) {
        Map<String, DingTalkProcessNodeSubmitDTO> submittedNodes = collectAllNodesSubmit(submittedConfig);
        Map<String, DingTalkProcessNodeDTO> definedNodes = collectAllNodes(definedConfig);

        for (String nodeId : submittedNodes.keySet()) {
            DingTalkProcessNodeSubmitDTO submittedNode = submittedNodes.get(nodeId);
            DingTalkProcessNodeDTO definedNode = definedNodes.get(nodeId);

            // 名称校验（若定义有名称则需匹配）
            if (StringUtils.hasText(definedNode.getName()) && !definedNode.getName().equals(submittedNode.getName())) {
                throw new InvalidParamException(String.format("节点[%s]名称不匹配，期望：%s，实际：%s",
                        submittedNode.getNodeId(), definedNode.getName(), submittedNode.getName()));
            }

            // 必需属性校验（根据定义侧类型提取所需键名，检查提交的 propertiesDTO）
            validateRequiredPropertiesSubmit(submittedNode, definedNode);
        }
    }

    private Map<String, DingTalkProcessNodeSubmitDTO> collectAllNodesSubmit(DingTalkProcessNodeSubmitDTO node) {
        Map<String, DingTalkProcessNodeSubmitDTO> nodes = new HashMap<>();
        if (node == null) {
            return nodes;
        }
        if (StringUtils.hasText(node.getNodeId())) {
            nodes.put(node.getNodeId(), node);
        }
        if (node.getChildNode() != null) {
            nodes.putAll(collectAllNodesSubmit(node.getChildNode()));
        }
        // 提交侧不再包含条件分支
        return nodes;
    }

    private void validateRequiredPropertiesSubmit(DingTalkProcessNodeSubmitDTO submittedNode, DingTalkProcessNodeDTO definedNode) {
        Set<String> required = getRequiredProperties(definedNode.getType());
        DingTalkProcessNodeSubmitPropertiesDTO props = submittedNode.getProperties();
        if (CollectionUtils.isEmpty(required)) {
            return;
        }
        if (props == null) {
            throw new InvalidParamException(String.format("节点[%s]缺少必需属性：%s", submittedNode.getNodeId(), required));
        }
        
        // 基础属性校验
        for (String key : required) {
            boolean present = switch (key) {
                case "approvalType" -> props.getApprovalType() != null;
                case "actType" -> props.getActType() != null;
                case "conditions" -> true; // 提交侧不再要求
                case "notifyType" -> false; // 如有通知类型字段时补充
                default -> true; // 其他先放过
            };
            if (!present) {
                throw new InvalidParamException(String.format("节点[%s]缺少必需属性：%s", submittedNode.getNodeId(), key));
            }
        }
        
        // 针对审批节点的特殊校验
        if (submittedNode.getType() == DingTalkNodeTypeEnum.APPROVER) {
            validateApproverRequiredFields(submittedNode, props);
        }
    }

    /**
     * 校验审批节点的必填字段
     */
    private void validateApproverRequiredFields(DingTalkProcessNodeSubmitDTO submittedNode, DingTalkProcessNodeSubmitPropertiesDTO props) {
        // 校验审批人配置
        if (props.getCommonApprover() == null) {
            throw new InvalidParamException(String.format("节点[%s]缺少审批人配置", submittedNode.getNodeId()));
        }
        
        // 根据审批人类型校验对应的必填字段
        switch (props.getCommonApprover()) {
            case SPECIFIED_MEMBER -> {
                if (CollectionUtils.isEmpty(props.getUserList())) {
                    throw new InvalidParamException(String.format("节点[%s]选择指定成员审批时，用户列表不能为空", submittedNode.getNodeId()));
                }
            }
            case ROLE -> {
                if (CollectionUtils.isEmpty(props.getRoleList())) {
                    throw new InvalidParamException(String.format("节点[%s]选择角色审批时，角色列表不能为空", submittedNode.getNodeId()));
                }
            }
            case SELF -> {
                // 自己审批不需要额外配置
            }
            default -> {
                throw new InvalidParamException(String.format("节点[%s]审批人类型无效：%s", submittedNode.getNodeId(), props.getCommonApprover()));
            }
        }
        
        // 校验审批方式
        if (props.getActType() == null) {
            throw new InvalidParamException(String.format("节点[%s]缺少审批方式配置", submittedNode.getNodeId()));
        }
        
        // 校验审批类型
        if (props.getApprovalType() == null) {
            throw new InvalidParamException(String.format("节点[%s]缺少审批类型配置", submittedNode.getNodeId()));
        }
    }

    @SuppressWarnings("unused")
    private void validateConditionExpressionsSubmit(DingTalkProcessNodeSubmitDTO submittedConfig, DingTalkProcessNodeDTO definedConfig) {
        Map<String, DingTalkProcessNodeSubmitDTO> submittedNodes = collectAllNodesSubmit(submittedConfig);
        Map<String, DingTalkProcessNodeDTO> definedNodes = collectAllNodes(definedConfig);

        for (String nodeId : submittedNodes.keySet()) {
            DingTalkProcessNodeSubmitDTO submittedNode = submittedNodes.get(nodeId);
            // 提交侧不再包含条件分支，此方法暂时保留为占位
            if (submittedNode.getType() == DingTalkNodeTypeEnum.ROUTE || submittedNode.getType() == DingTalkNodeTypeEnum.CONDITION) {
                // 字段范围校验：仅校验字段是否存在于定义侧允许字段集合
                // 简化：现阶段依旧交由流程引擎表达式校验，必要时可在此解析
                // 占位，后续可补充更细的字段值校验
            }
        }
    }

    /**
     * 解析流程JSON配置
     */
    private DingTalkProcessNodeDTO parseProcessJson(String processJson) {
        try {
            return objectMapper.readValue(processJson, DingTalkProcessNodeDTO.class);
        } catch (Exception e) {
            log.error("解析流程JSON配置失败", e);
            throw new InvalidParamException("流程配置格式错误，无法解析");
        }
    }

    /**
     * 校验流程结构
     */
    private void validateProcessStructure(DingTalkProcessNodeDTO submittedConfig, DingTalkProcessNodeDTO definedConfig) {
        log.info("校验流程结构");
        
        // 收集所有节点ID
        Set<String> submittedNodeIds = collectAllNodeIds(submittedConfig);
        Set<String> definedNodeIds = collectAllNodeIds(definedConfig);
        
        // 检查节点ID是否匹配
        if (!submittedNodeIds.equals(definedNodeIds)) {
            Set<String> missingNodes = new HashSet<>(definedNodeIds);
            missingNodes.removeAll(submittedNodeIds);
            
            Set<String> extraNodes = new HashSet<>(submittedNodeIds);
            extraNodes.removeAll(definedNodeIds);
            
            StringBuilder errorMsg = new StringBuilder("流程节点结构不匹配：");
            if (!missingNodes.isEmpty()) {
                errorMsg.append("缺少节点：").append(missingNodes);
            }
            if (!extraNodes.isEmpty()) {
                errorMsg.append("多余节点：").append(extraNodes);
            }
            
            throw new InvalidParamException(errorMsg.toString());
        }
        
        // 校验节点类型是否匹配
        validateNodeTypes(submittedConfig, definedConfig);
    }

    /**
     * 收集所有节点ID
     */
    private Set<String> collectAllNodeIds(DingTalkProcessNodeDTO node) {
        Set<String> nodeIds = new HashSet<>();
        if (node == null) {
            return nodeIds;
        }
        
        if (StringUtils.hasText(node.getNodeId())) {
            nodeIds.add(node.getNodeId());
        }
        
        // 递归收集子节点ID
        if (node.getChildNode() != null) {
            nodeIds.addAll(collectAllNodeIds(node.getChildNode()));
        }
        
        // 收集条件节点ID
        if (!CollectionUtils.isEmpty(node.getConditionNodes())) {
            for (DingTalkProcessNodeDTO conditionNode : node.getConditionNodes()) {
                nodeIds.addAll(collectAllNodeIds(conditionNode));
            }
        }
        
        return nodeIds;
    }

    /**
     * 校验节点类型
     */
    private void validateNodeTypes(DingTalkProcessNodeDTO submittedConfig, DingTalkProcessNodeDTO definedConfig) {
        Map<String, DingTalkNodeTypeEnum> submittedNodeTypes = collectNodeTypes(submittedConfig);
        Map<String, DingTalkNodeTypeEnum> definedNodeTypes = collectNodeTypes(definedConfig);
        
        for (String nodeId : submittedNodeTypes.keySet()) {
            DingTalkNodeTypeEnum submittedType = submittedNodeTypes.get(nodeId);
            DingTalkNodeTypeEnum definedType = definedNodeTypes.get(nodeId);
            
            if (!submittedType.equals(definedType)) {
                throw new InvalidParamException(
                    String.format("节点[%s]类型不匹配，期望：%s，实际：%s", 
                        nodeId, definedType, submittedType));
            }
        }
    }

    /**
     * 收集节点类型映射
     */
    private Map<String, DingTalkNodeTypeEnum> collectNodeTypes(DingTalkProcessNodeDTO node) {
        Map<String, DingTalkNodeTypeEnum> nodeTypes = new HashMap<>();
        if (node == null) {
            return nodeTypes;
        }
        
        if (StringUtils.hasText(node.getNodeId()) && node.getType() != null) {
            nodeTypes.put(node.getNodeId(), node.getType());
        }
        
        // 递归收集子节点类型
        if (node.getChildNode() != null) {
            nodeTypes.putAll(collectNodeTypes(node.getChildNode()));
        }
        
        // 收集条件节点类型
        if (!CollectionUtils.isEmpty(node.getConditionNodes())) {
            for (DingTalkProcessNodeDTO conditionNode : node.getConditionNodes()) {
                nodeTypes.putAll(collectNodeTypes(conditionNode));
            }
        }
        
        return nodeTypes;
    }

    /**
     * 校验节点配置
     */
    private void validateNodeConfigurations(DingTalkProcessNodeDTO submittedConfig, DingTalkProcessNodeDTO definedConfig) {
        log.info("校验节点配置");
        
        Map<String, DingTalkProcessNodeDTO> submittedNodes = collectAllNodes(submittedConfig);
        Map<String, DingTalkProcessNodeDTO> definedNodes = collectAllNodes(definedConfig);
        
        for (String nodeId : submittedNodes.keySet()) {
            DingTalkProcessNodeDTO submittedNode = submittedNodes.get(nodeId);
            DingTalkProcessNodeDTO definedNode = definedNodes.get(nodeId);
            
            // 校验节点名称
            validateNodeName(submittedNode, definedNode);
            
            // 校验节点属性
            validateNodeProperties(submittedNode, definedNode);
        }
    }

    /**
     * 收集所有节点
     */
    private Map<String, DingTalkProcessNodeDTO> collectAllNodes(DingTalkProcessNodeDTO node) {
        Map<String, DingTalkProcessNodeDTO> nodes = new HashMap<>();
        if (node == null) {
            return nodes;
        }
        
        if (StringUtils.hasText(node.getNodeId())) {
            nodes.put(node.getNodeId(), node);
        }
        
        // 递归收集子节点
        if (node.getChildNode() != null) {
            nodes.putAll(collectAllNodes(node.getChildNode()));
        }
        
        // 收集条件节点
        if (!CollectionUtils.isEmpty(node.getConditionNodes())) {
            for (DingTalkProcessNodeDTO conditionNode : node.getConditionNodes()) {
                nodes.putAll(collectAllNodes(conditionNode));
            }
        }
        
        return nodes;
    }

    /**
     * 校验节点名称
     */
    private void validateNodeName(DingTalkProcessNodeDTO submittedNode, DingTalkProcessNodeDTO definedNode) {
        // 如果定义的节点名称不为空，则提交的节点名称必须匹配
        if (StringUtils.hasText(definedNode.getName()) && 
            !definedNode.getName().equals(submittedNode.getName())) {
            throw new InvalidParamException(
                String.format("节点[%s]名称不匹配，期望：%s，实际：%s", 
                    submittedNode.getNodeId(), definedNode.getName(), submittedNode.getName()));
        }
    }

    /**
     * 校验节点属性
     */
    private void validateNodeProperties(DingTalkProcessNodeDTO submittedNode, DingTalkProcessNodeDTO definedNode) {
        if (submittedNode.getProperties() == null || definedNode.getProperties() == null) {
            return;
        }
        
        // 校验关键属性是否存在
        validateRequiredProperties(submittedNode, definedNode);
        
        // 校验属性值范围
        validatePropertyRanges(submittedNode, definedNode);
    }

    /**
     * 校验必需属性
     */
    private void validateRequiredProperties(DingTalkProcessNodeDTO submittedNode, DingTalkProcessNodeDTO definedNode) {
        Set<String> requiredProperties = getRequiredProperties(definedNode.getType());
        
        for (String requiredProp : requiredProperties) {
            if (!submittedNode.getProperties().containsKey(requiredProp)) {
                throw new InvalidParamException(
                    String.format("节点[%s]缺少必需属性：%s", 
                        submittedNode.getNodeId(), requiredProp));
            }
        }
    }

    /**
     * 获取节点类型的必需属性
     */
    private Set<String> getRequiredProperties(DingTalkNodeTypeEnum nodeType) {
        Set<String> requiredProps = new HashSet<>();
        
        switch (nodeType) {
            case APPROVER:
                requiredProps.add("approvalType");
                requiredProps.add("actType");
                break;
            case ROUTE:
                requiredProps.add("conditions");
                break;
            case NOTIFIER:
                requiredProps.add("notifyType");
                break;
            case CONDITION:
                requiredProps.add("conditions");
                break;
            default:
                // 其他节点类型暂时不校验必需属性
                break;
        }
        
        return requiredProps;
    }

    /**
     * 校验属性值范围
     */
    private void validatePropertyRanges(DingTalkProcessNodeDTO submittedNode, DingTalkProcessNodeDTO definedNode) {
        // 校验审批类型
        if (submittedNode.getType() == DingTalkNodeTypeEnum.APPROVER) {
            validateApprovalType(submittedNode);
        }
        
        // 校验条件表达式
        if (submittedNode.getType() == DingTalkNodeTypeEnum.ROUTE || 
            submittedNode.getType() == DingTalkNodeTypeEnum.CONDITION) {
            validateConditionStructure(submittedNode);
        }
    }

    /**
     * 校验审批类型
     */
    private void validateApprovalType(DingTalkProcessNodeDTO node) {
        Object approvalType = node.getProperties().get("approvalType");
        if (approvalType == null) {
            return;
        }
        
        String[] validApprovalTypes = {"user", "role", "department", "common"};
        if (!Arrays.asList(validApprovalTypes).contains(approvalType.toString())) {
            throw new InvalidParamException(
                String.format("节点[%s]审批类型无效：%s，有效值：%s", 
                    node.getNodeId(), approvalType, Arrays.toString(validApprovalTypes)));
        }
    }

    /**
     * 校验条件结构
     */
    private void validateConditionStructure(DingTalkProcessNodeDTO node) {
        Object conditions = node.getProperties().get("conditions");
        if (conditions == null) {
            return;
        }
        
        try {
            List<Map<String, Object>> conditionList = objectMapper.convertValue(conditions, 
                new TypeReference<List<Map<String, Object>>>() {});
            
            for (Map<String, Object> condition : conditionList) {
                validateSingleCondition(condition, node.getNodeId());
            }
        } catch (Exception e) {
            throw new InvalidParamException(
                String.format("节点[%s]条件配置格式错误", node.getNodeId()));
        }
    }

    /**
     * 校验单个条件
     */
    private void validateSingleCondition(Map<String, Object> condition, String nodeId) {
        // 校验必需字段
        String[] requiredFields = {"type", "key", "logic"};
        for (String field : requiredFields) {
            if (!condition.containsKey(field) || condition.get(field) == null) {
                throw new InvalidParamException(
                    String.format("节点[%s]条件缺少必需字段：%s", nodeId, field));
            }
        }
        
        // 校验逻辑操作符
        String logic = condition.get("logic").toString();
        String[] validLogics = {"eq", "ne", "gt", "ge", "lt", "le", "in", "notIn", "like", "notLike"};
        if (!Arrays.asList(validLogics).contains(logic)) {
            throw new InvalidParamException(
                String.format("节点[%s]条件逻辑操作符无效：%s，有效值：%s", 
                    nodeId, logic, Arrays.toString(validLogics)));
        }
    }

    /**
     * 校验审批人范围
     */
    private void validateApproverRanges(DingTalkProcessNodeDTO submittedConfig, DingTalkProcessNodeDTO definedConfig) {
        log.info("校验审批人范围");
        
        Map<String, DingTalkProcessNodeDTO> submittedNodes = collectAllNodes(submittedConfig);
        Map<String, DingTalkProcessNodeDTO> definedNodes = collectAllNodes(definedConfig);
        
        for (String nodeId : submittedNodes.keySet()) {
            DingTalkProcessNodeDTO submittedNode = submittedNodes.get(nodeId);
            DingTalkProcessNodeDTO definedNode = definedNodes.get(nodeId);
            
            if (submittedNode.getType() == DingTalkNodeTypeEnum.APPROVER) {
                validateApproverConfiguration(submittedNode, definedNode);
            }
        }
    }

    /**
     * 校验审批人配置
     */
    private void validateApproverConfiguration(DingTalkProcessNodeDTO submittedNode, DingTalkProcessNodeDTO definedNode) {
        // 校验审批人类型是否匹配
        String submittedApprovalType = getPropertyValue(submittedNode, "approvalType");
        String definedApprovalType = getPropertyValue(definedNode, "approvalType");
        
        if (StringUtils.hasText(definedApprovalType) && 
            !definedApprovalType.equals(submittedApprovalType)) {
            throw new InvalidParamException(
                String.format("节点[%s]审批人类型不匹配，期望：%s，实际：%s", 
                    submittedNode.getNodeId(), definedApprovalType, submittedApprovalType));
        }
        
        // 校验审批人范围（如果定义了范围限制）
        validateApproverRange(submittedNode, definedNode);
    }

    /**
     * 获取属性值
     */
    private String getPropertyValue(DingTalkProcessNodeDTO node, String key) {
        if (node.getProperties() == null || node.getProperties().get(key) == null) {
            return null;
        }
        return node.getProperties().get(key).toString();
    }

    /**
     * 校验审批人范围
     */
    private void validateApproverRange(DingTalkProcessNodeDTO submittedNode, DingTalkProcessNodeDTO definedNode) {
        // 如果定义了审批人范围限制，则校验提交的审批人是否在允许范围内
        List<String> definedApprovers = extractApproverIds(definedNode);
        List<String> submittedApprovers = extractApproverIds(submittedNode);
        
        if (!CollectionUtils.isEmpty(definedApprovers)) {
            for (String submittedApprover : submittedApprovers) {
                if (!definedApprovers.contains(submittedApprover)) {
                    throw new InvalidParamException(
                        String.format("节点[%s]审批人[%s]不在允许范围内，允许的审批人：%s", 
                            submittedNode.getNodeId(), submittedApprover, definedApprovers));
                }
            }
        }
    }

    /**
     * 提取审批人ID列表
     */
    private List<String> extractApproverIds(DingTalkProcessNodeDTO node) {
        List<String> approverIds = new ArrayList<>();
        
        if (node.getProperties() == null) {
            return approverIds;
        }
        
        Object approvers = node.getProperties().get("approvers");
        if (approvers == null) {
            return approverIds;
        }
        
        try {
            List<Map<String, Object>> approverList = objectMapper.convertValue(approvers, 
                new TypeReference<List<Map<String, Object>>>() {});
            
            for (Map<String, Object> approver : approverList) {
                Object userIds = approver.get("userIds");
                if (userIds instanceof List) {
                    @SuppressWarnings("unchecked")
                    List<String> ids = (List<String>) userIds;
                    approverIds.addAll(ids);
                }
            }
        } catch (Exception e) {
            log.warn("解析审批人配置失败", e);
        }
        
        return approverIds;
    }

    /**
     * 校验条件表达式
     */
    private void validateConditionExpressions(DingTalkProcessNodeDTO submittedConfig, DingTalkProcessNodeDTO definedConfig) {
        log.info("校验条件表达式");
        
        Map<String, DingTalkProcessNodeDTO> submittedNodes = collectAllNodes(submittedConfig);
        Map<String, DingTalkProcessNodeDTO> definedNodes = collectAllNodes(definedConfig);
        
        for (String nodeId : submittedNodes.keySet()) {
            DingTalkProcessNodeDTO submittedNode = submittedNodes.get(nodeId);
            DingTalkProcessNodeDTO definedNode = definedNodes.get(nodeId);
            
            if (submittedNode.getType() == DingTalkNodeTypeEnum.ROUTE || 
                submittedNode.getType() == DingTalkNodeTypeEnum.CONDITION) {
                validateConditionExpression(submittedNode, definedNode);
            }
        }
    }

    /**
     * 校验条件表达式
     */
    private void validateConditionExpression(DingTalkProcessNodeDTO submittedNode, DingTalkProcessNodeDTO definedNode) {
        // 校验条件字段是否在允许范围内
        List<String> definedConditionFields = extractConditionFields(definedNode);
        List<String> submittedConditionFields = extractConditionFields(submittedNode);
        
        if (!CollectionUtils.isEmpty(definedConditionFields)) {
            for (String submittedField : submittedConditionFields) {
                if (!definedConditionFields.contains(submittedField)) {
                    throw new InvalidParamException(
                        String.format("节点[%s]条件字段[%s]不在允许范围内，允许的字段：%s", 
                            submittedNode.getNodeId(), submittedField, definedConditionFields));
                }
            }
        }
        
        // 校验条件值范围（如果定义了值范围限制）
        validateConditionValueRanges(submittedNode, definedNode);
    }

    /**
     * 提取条件字段
     */
    private List<String> extractConditionFields(DingTalkProcessNodeDTO node) {
        List<String> fields = new ArrayList<>();
        
        if (node.getProperties() == null) {
            return fields;
        }
        
        Object conditions = node.getProperties().get("conditions");
        if (conditions == null) {
            return fields;
        }
        
        try {
            List<Map<String, Object>> conditionList = objectMapper.convertValue(conditions, 
                new TypeReference<List<Map<String, Object>>>() {});
            
            for (Map<String, Object> condition : conditionList) {
                Object key = condition.get("key");
                if (key != null) {
                    fields.add(key.toString());
                }
            }
        } catch (Exception e) {
            log.warn("解析条件字段失败", e);
        }
        
        return fields.stream().distinct().collect(Collectors.toList());
    }

    /**
     * 校验条件值范围
     */
    private void validateConditionValueRanges(DingTalkProcessNodeDTO submittedNode, DingTalkProcessNodeDTO definedNode) {
        // 这里可以根据业务需求实现更复杂的值范围校验
        // 例如：数值范围、枚举值、正则表达式等
        
        // 示例：校验数值范围
        validateNumericRanges(submittedNode, definedNode);
        
        // 示例：校验枚举值
        validateEnumValues(submittedNode, definedNode);
    }

    /**
     * 校验数值范围
     */
    private void validateNumericRanges(DingTalkProcessNodeDTO submittedNode, DingTalkProcessNodeDTO definedNode) {
        // 如果定义了数值范围限制，则校验提交的值是否在范围内
        // 这里需要根据具体的业务规则来实现
        // 例如：金额范围、数量范围等
    }

    /**
     * 校验枚举值
     */
    private void validateEnumValues(DingTalkProcessNodeDTO submittedNode, DingTalkProcessNodeDTO definedNode) {
        // 如果定义了枚举值限制，则校验提交的值是否在允许的枚举值范围内
        // 这里需要根据具体的业务规则来实现
        // 例如：状态枚举、类型枚举等
    }
}
