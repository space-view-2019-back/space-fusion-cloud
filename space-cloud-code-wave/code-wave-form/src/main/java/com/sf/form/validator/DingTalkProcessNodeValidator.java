package com.sf.form.validator;

import cn.hutool.core.collection.CollectionUtil;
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

    public void validateProcessStructureSubmit(DingTalkProcessNodeSubmitDTO submittedConfig, DingTalkProcessNodeDTO definedConfig) {
        // 过滤掉条件节点，只校验非条件节点
        Set<String> submittedNodeIds = filterNonConditionNodesSubmit(submittedConfig);
        Set<String> definedNodeIds = filterNonConditionNodes(definedConfig);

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

        // 校验节点类型匹配（只校验非条件节点）
        Map<String, DingTalkNodeTypeEnum> submittedTypes = collectNonConditionNodeTypesSubmit(submittedConfig);
        Map<String, DingTalkNodeTypeEnum> definedTypes = collectNonConditionNodeTypes(definedConfig);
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
        // 提交侧不再包含条件分支，不再使用childNode字段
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
        // 提交侧不再包含条件分支，不再使用childNode字段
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
        // 提交侧不再包含条件分支，不再使用childNode字段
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
/*        for (String key : required) {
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
        }*/
        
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
/*        if (props.getActType() == null) {
            throw new InvalidParamException(String.format("节点[%s]缺少审批方式配置", submittedNode.getNodeId()));
        }*/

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
    
    /**
     * 过滤掉条件节点，只返回非条件节点的ID集合（提交侧）
     * 注意：ROUTE节点本身会被忽略，但其子节点仍会被收集
     * CONDITION节点本身会被忽略，但其子节点仍会被收集
     */
    private Set<String> filterNonConditionNodesSubmit(DingTalkProcessNodeSubmitDTO node) {
        Set<String> nodeIds = new HashSet<>();
        if (node == null) {
            return nodeIds;
        }
        
        // 如果是CONDITION节点，不收集自身
        if (node.getType() == DingTalkNodeTypeEnum.CONDITION) {
            return nodeIds;
        }
        
        // 只收集非条件节点和非路由节点的ID
        if (StringUtils.hasText(node.getNodeId()) && 
            node.getType() != DingTalkNodeTypeEnum.CONDITION && 
            node.getType() != DingTalkNodeTypeEnum.ROUTE) {
            nodeIds.add(node.getNodeId());
        }
        
        // 提交侧不再使用childNode字段
        return nodeIds;
    }
    
    /**
     * 过滤掉条件节点，只返回非条件节点的ID集合（定义侧）
     * 注意：ROUTE节点本身会被忽略，但其子节点仍会被收集
     * CONDITION节点本身会被忽略，但其子节点仍会被收集
     * conditionNodes中的所有节点（包括其子节点）会被完全忽略，不参与校验
     */
    private Set<String> filterNonConditionNodes(DingTalkProcessNodeDTO node) {
        Set<String> nodeIds = new HashSet<>();
        if (node == null) {
            return nodeIds;
        }
        
        // 如果是CONDITION节点，不收集自身，但收集子节点
        if (node.getType() == DingTalkNodeTypeEnum.CONDITION) {
            // 收集子节点
            if (node.getChildNode() != null) {
                nodeIds.addAll(filterNonConditionNodes(node.getChildNode()));
            }
            return nodeIds;
        }
        
        // 只收集非条件节点和非路由节点的ID
        if (StringUtils.hasText(node.getNodeId()) && 
            node.getType() != DingTalkNodeTypeEnum.CONDITION && 
            node.getType() != DingTalkNodeTypeEnum.ROUTE) {
            nodeIds.add(node.getNodeId());
        }
        
        // 递归收集子节点（包括ROUTE节点的子节点）
        if (node.getChildNode() != null) {
            nodeIds.addAll(filterNonConditionNodes(node.getChildNode()));
        }
        
        // 完全忽略conditionNodes中的所有节点（包括其子节点）
        // conditionNodes中的节点不参与任何校验
        
        return nodeIds;
    }
    
    /**
     * 收集非条件节点的类型映射（提交侧）
     * 注意：ROUTE节点本身会被忽略，但其子节点的类型仍会被收集
     * CONDITION节点本身会被忽略，但其子节点的类型仍会被收集
     */
    private Map<String, DingTalkNodeTypeEnum> collectNonConditionNodeTypesSubmit(DingTalkProcessNodeSubmitDTO node) {
        Map<String, DingTalkNodeTypeEnum> types = new HashMap<>();
        if (node == null) {
            return types;
        }
        
        // 如果是CONDITION节点，不收集自身
        if (node.getType() == DingTalkNodeTypeEnum.CONDITION) {
            return types;
        }
        
        // 只收集非条件节点和非路由节点的类型
        if (StringUtils.hasText(node.getNodeId()) && 
            node.getType() != DingTalkNodeTypeEnum.CONDITION && 
            node.getType() != DingTalkNodeTypeEnum.ROUTE) {
            types.put(node.getNodeId(), node.getType());
        }
        
        // 提交侧不再使用childNode字段
        return types;
    }
    
    /**
     * 收集非条件节点的类型映射（定义侧）
     * 注意：ROUTE节点本身会被忽略，但其子节点的类型仍会被收集
     * CONDITION节点本身会被忽略，但其子节点的类型仍会被收集
     * conditionNodes中的所有节点（包括其子节点）会被完全忽略，不参与校验
     */
    private Map<String, DingTalkNodeTypeEnum> collectNonConditionNodeTypes(DingTalkProcessNodeDTO node) {
        Map<String, DingTalkNodeTypeEnum> types = new HashMap<>();
        if (node == null) {
            return types;
        }
        
        // 如果是CONDITION节点，不收集自身，但收集子节点的类型
        if (node.getType() == DingTalkNodeTypeEnum.CONDITION) {
            // 收集子节点的类型
            if (node.getChildNode() != null) {
                types.putAll(collectNonConditionNodeTypes(node.getChildNode()));
            }
            return types;
        }
        
        // 只收集非条件节点和非路由节点的类型
        if (StringUtils.hasText(node.getNodeId()) && 
            node.getType() != DingTalkNodeTypeEnum.CONDITION && 
            node.getType() != DingTalkNodeTypeEnum.ROUTE) {
            types.put(node.getNodeId(), node.getType());
        }
        
        // 递归收集子节点的类型（包括ROUTE节点的子节点）
        if (node.getChildNode() != null) {
            types.putAll(collectNonConditionNodeTypes(node.getChildNode()));
        }
        
        // 完全忽略conditionNodes中的所有节点（包括其子节点）
        // conditionNodes中的节点不参与任何校验
        
        return types;
    }

    /**
     * 校验节点列表配置
     *
     * @param nodeList 节点列表
     * @param definedConfig 低代码定义的流程配置
     */
    public void validateProcessNodeConfigList(List<DingTalkProcessNodeSubmitDTO> nodeList, ProcessConfigInfo processConfig) {
        log.info("开始校验钉钉流程节点列表配置");

        if (CollectionUtil.isEmpty(nodeList)) {
            throw new InvalidParamException("钉钉流程节点列表不能为空");
        }

        if (processConfig == null || !StringUtils.hasText(processConfig.getProcessJson())) {
            throw new InvalidParamException("流程配置信息不完整，无法进行校验");
        }

        try {
            // 1. 解析低代码定义的流程配置
            DingTalkProcessNodeDTO definedProcessConfig = parseProcessJson(processConfig.getProcessJson());
            
            // 2. 校验节点列表结构
            validateNodeListStructure(nodeList, definedProcessConfig);
            
            // 3. 校验节点配置
            validateNodeListConfigurations(nodeList, definedProcessConfig);
            
            log.info("钉钉流程节点列表配置校验通过");
            
        } catch (Exception e) {
            log.error("钉钉流程节点列表配置校验失败", e);
            if (e instanceof InvalidParamException) {
                throw e;
            }
            throw new InvalidParamException("流程节点列表配置校验失败: " + e.getMessage());
        }
    }

    /**
     * 校验节点列表结构
     * 对于条件节点，根据实际提交的节点确定匹配的条件分支进行校验
     */
    private void validateNodeListStructure(List<DingTalkProcessNodeSubmitDTO> nodeList, DingTalkProcessNodeDTO definedConfig) {
        log.info("校验节点列表结构，共{}个节点", nodeList.size());
        
        if (CollectionUtils.isEmpty(nodeList)) {
            throw new InvalidParamException("节点列表不能为空");
        }
        
        // 1. 校验节点ID唯一性
        validateNodeIdUniqueness(nodeList);
        
        // 2. 逐个校验每个节点
        for (int i = 0; i < nodeList.size(); i++) {
            DingTalkProcessNodeSubmitDTO node = nodeList.get(i);
            log.debug("校验第{}个节点: {}[{}]", i + 1, node.getName(), node.getNodeId());
            
            // 校验单个节点结构
            validateSingleNodeStructure(node, i, nodeList, definedConfig);
        }
        
        // 3. 校验节点连接关系
        validateNodeConnections(nodeList, definedConfig);
        
        // 4. 校验节点类型是否匹配
        validateNodeListTypes(nodeList, definedConfig);
        
        log.info("节点列表结构校验通过");
    }

    /**
     * 校验节点ID唯一性
     */
    private void validateNodeIdUniqueness(List<DingTalkProcessNodeSubmitDTO> nodeList) {
        Set<String> nodeIds = new HashSet<>();
        for (int i = 0; i < nodeList.size(); i++) {
            DingTalkProcessNodeSubmitDTO node = nodeList.get(i);
            if (StringUtils.hasText(node.getNodeId())) {
                if (nodeIds.contains(node.getNodeId())) {
                    throw new InvalidParamException(String.format("节点ID重复：%s (位置：%d)", node.getNodeId(), i + 1));
                }
                nodeIds.add(node.getNodeId());
            } else {
                throw new InvalidParamException(String.format("第%d个节点缺少nodeId", i + 1));
            }
        }
    }
    
    /**
     * 校验单个节点结构
     */
    private void validateSingleNodeStructure(DingTalkProcessNodeSubmitDTO node, int index, 
                                           List<DingTalkProcessNodeSubmitDTO> nodeList, 
                                           DingTalkProcessNodeDTO definedConfig) {
        // 1. 校验节点基本信息
        if (node == null) {
            throw new InvalidParamException(String.format("第%d个节点为null", index + 1));
        }
        
        if (!StringUtils.hasText(node.getNodeId())) {
            throw new InvalidParamException(String.format("第%d个节点缺少nodeId", index + 1));
        }

        if(!DingTalkNodeTypeEnum.ROUTE.equals(node.getType())) {
            if (!StringUtils.hasText(node.getName())) {
                throw new InvalidParamException(String.format("节点[%s]缺少name", node.getNodeId()));
            }
        }
        
        if (node.getType() == null) {
            throw new InvalidParamException(String.format("节点[%s]缺少type", node.getNodeId()));
        }
        
        // 2. 校验节点在定义配置中是否存在
        DingTalkProcessNodeDTO definedNode = findNodeById(node.getNodeId(), definedConfig);
        if (definedNode == null) {
            throw new InvalidParamException(String.format("节点[%s]在流程定义中不存在", node.getNodeId()));
        }
        
        // 3. 校验节点类型是否匹配
        if (definedNode.getType() != node.getType()) {
            throw new InvalidParamException(String.format("节点[%s]类型不匹配，期望：%s，实际：%s", 
                node.getNodeId(), definedNode.getType(), node.getType()));
        }
        
        // 4. 校验特殊节点类型
        validateSpecialNodeTypes(node, index, definedNode);
    }
    
    /**
     * 校验特殊节点类型
     */
    private void validateSpecialNodeTypes(DingTalkProcessNodeSubmitDTO node, int index, DingTalkProcessNodeDTO definedNode) {
        switch (node.getType()) {
            case START:
                // 开始节点应该是第一个节点
                if (index != 0) {
                    throw new InvalidParamException(String.format("开始节点[%s]必须是第一个节点，当前位置：%d", 
                        node.getNodeId(), index + 1));
                }
                break;
                
            case AUDIT:
                // 办理节点（结束节点）应该是最后一个节点
                // 注意：这里需要传入nodeList来检查，但当前方法签名不支持
                // 这个校验会在validateNodeConnections中进行
                break;
                
            case CONDITION:
                // 条件节点必须有properties
                if (node.getProperties() == null) {
                    throw new InvalidParamException(String.format("条件节点[%s]缺少properties", node.getNodeId()));
                }
                break;
                
            case APPROVER:
                // 审批节点必须有properties
                if (node.getProperties() == null) {
                    throw new InvalidParamException(String.format("审批节点[%s]缺少properties", node.getNodeId()));
                }
                break;
                
            case NOTIFIER:
                // 通知节点必须有properties
                if (node.getProperties() == null) {
                    throw new InvalidParamException(String.format("通知节点[%s]缺少properties", node.getNodeId()));
                }
                break;
                
            default:
                // 其他节点类型
                break;
        }
    }
    
    /**
     * 校验节点连接关系
     */
    private void validateNodeConnections(List<DingTalkProcessNodeSubmitDTO> nodeList, DingTalkProcessNodeDTO definedConfig) {
        log.debug("校验节点连接关系");
        
        // 1. 校验开始节点
        DingTalkProcessNodeSubmitDTO startNode = nodeList.get(0);
        if (startNode.getType() != DingTalkNodeTypeEnum.START) {
            throw new InvalidParamException("第一个节点必须是开始节点");
        }
        
        // 2. 校验结束节点（办理节点）
/*        DingTalkProcessNodeSubmitDTO endNode = nodeList.get(nodeList.size() - 1);
        if (endNode.getType() != DingTalkNodeTypeEnum.AUDIT) {
            throw new InvalidParamException("最后一个节点必须是办理节点（结束节点）");
        }*/
        
        // 3. 校验节点链
        Map<String, DingTalkProcessNodeSubmitDTO> nodeMap = new HashMap<>();
        for (DingTalkProcessNodeSubmitDTO node : nodeList) {
            nodeMap.put(node.getNodeId(), node);
        }
        
        // 从第二个节点开始校验连接关系
        for (int i = 1; i < nodeList.size(); i++) {
            DingTalkProcessNodeSubmitDTO currentNode = nodeList.get(i);
            String prevId = currentNode.getPrevId();
            
            if (StringUtils.hasText(prevId)) {
                // 检查前一个节点是否存在
                DingTalkProcessNodeSubmitDTO prevNode = nodeMap.get(prevId);
                if (prevNode == null) {
                    throw new InvalidParamException(String.format("节点[%s]的前置节点[%s]不存在", 
                        currentNode.getNodeId(), prevId));
                }
                
                // 检查前一个节点是否在当前节点之前
                int prevIndex = nodeList.indexOf(prevNode);
                if (prevIndex >= i) {
                    throw new InvalidParamException(String.format("节点[%s]的前置节点[%s]位置错误，应该在当前节点之前", 
                        currentNode.getNodeId(), prevId));
                }
            } else if (i > 0) {
                // 非开始节点必须有前置节点
                throw new InvalidParamException(String.format("节点[%s]缺少前置节点ID", currentNode.getNodeId()));
            }
        }
        
        // 4. 校验与定义配置的连接关系是否匹配
        validateConnectionWithDefinedConfig(nodeList, definedConfig);
    }
    
    /**
     * 校验与定义配置的连接关系是否匹配
     */
    private void validateConnectionWithDefinedConfig(List<DingTalkProcessNodeSubmitDTO> nodeList, DingTalkProcessNodeDTO definedConfig) {
        Map<String, DingTalkProcessNodeDTO> definedNodeMap = new HashMap<>();
        collectDefinedNodeMap(definedConfig, definedNodeMap);
        
        for (DingTalkProcessNodeSubmitDTO node : nodeList) {
            DingTalkProcessNodeDTO definedNode = definedNodeMap.get(node.getNodeId());
            if (definedNode != null) {
                // 校验前置节点是否匹配
                String expectedPrevId = definedNode.getPrevId();
                String actualPrevId = node.getPrevId();
                
                if (StringUtils.hasText(expectedPrevId) && !expectedPrevId.equals(actualPrevId)) {
                    log.warn("节点[%s]前置节点不匹配，期望：%s，实际：%s", 
                        node.getNodeId(), expectedPrevId, actualPrevId);
                }
            }
        }
    }
    
    /**
     * 收集定义配置中的节点映射
     */
    private void collectDefinedNodeMap(DingTalkProcessNodeDTO node, Map<String, DingTalkProcessNodeDTO> nodeMap) {
        if (node == null) {
            return;
        }
        
        if (StringUtils.hasText(node.getNodeId())) {
            nodeMap.put(node.getNodeId(), node);
        }
        
        // 递归收集子节点
        if (node.getChildNode() != null) {
            collectDefinedNodeMap(node.getChildNode(), nodeMap);
        }
        
        // 递归收集条件节点
        if (!CollectionUtils.isEmpty(node.getConditionNodes())) {
            for (DingTalkProcessNodeDTO conditionNode : node.getConditionNodes()) {
                collectDefinedNodeMap(conditionNode, nodeMap);
            }
        }
    }
    
    
    /**
     * 递归查找指定ID的节点
     */
    private DingTalkProcessNodeDTO findNodeById(String nodeId, DingTalkProcessNodeDTO node) {
        if (node == null) {
            return null;
        }
        
        if (nodeId.equals(node.getNodeId())) {
            return node;
        }
        
        // 在子节点中查找
        if (node.getChildNode() != null) {
            DingTalkProcessNodeDTO found = findNodeById(nodeId, node.getChildNode());
            if (found != null) {
                return found;
            }
        }
        
        // 在条件节点中查找
        if (!CollectionUtils.isEmpty(node.getConditionNodes())) {
            for (DingTalkProcessNodeDTO conditionNode : node.getConditionNodes()) {
                DingTalkProcessNodeDTO found = findNodeById(nodeId, conditionNode);
                if (found != null) {
                    return found;
                }
            }
        }
        
        return null;
    }
    

    /**
     * 校验节点列表类型
     */
    private void validateNodeListTypes(List<DingTalkProcessNodeSubmitDTO> nodeList, DingTalkProcessNodeDTO definedConfig) {
        // 这个校验已经在 validateSingleNodeStructure 中进行了
        // 这里可以添加额外的类型校验逻辑，如果需要的话
        log.debug("节点类型校验已在单个节点校验中完成");
    }
    

    /**
     * 校验节点列表配置
     */
    private void validateNodeListConfigurations(List<DingTalkProcessNodeSubmitDTO> nodeList, DingTalkProcessNodeDTO definedConfig) {
        log.info("校验节点列表配置");
        
        // 逐个校验每个节点的配置
        for (DingTalkProcessNodeSubmitDTO node : nodeList) {
            DingTalkProcessNodeDTO definedNode = findNodeById(node.getNodeId(), definedConfig);
            if (definedNode != null) {
                // 校验节点名称
                validateNodeNameSubmit(node, definedNode);
                
                // 校验节点属性
                validateNodePropertiesSubmit(node, definedNode);
            }
        }
    }
    
    

    /**
     * 校验节点名称（提交侧）
     */
    private void validateNodeNameSubmit(DingTalkProcessNodeSubmitDTO submittedNode, DingTalkProcessNodeDTO definedNode) {
        // 如果定义的节点名称不为空，则提交的节点名称必须匹配
        if (StringUtils.hasText(definedNode.getName()) && 
            !definedNode.getName().equals(submittedNode.getName())) {
            throw new InvalidParamException(
                String.format("节点[%s]名称不匹配，期望：%s，实际：%s", 
                    submittedNode.getNodeId(), definedNode.getName(), submittedNode.getName()));
        }
    }

    /**
     * 校验节点属性（提交侧）
     */
    private void validateNodePropertiesSubmit(DingTalkProcessNodeSubmitDTO submittedNode, DingTalkProcessNodeDTO definedNode) {
        // 校验必需属性
        validateRequiredPropertiesSubmit(submittedNode, definedNode);
    }

    /**
     * 从节点列表提取参数到variables Map
     *
     * @param nodeList 节点列表
     * @param formData 表单数据
     * @return variables Map
     */
    public Map<String, Object> extractVariablesFromNodeList(List<DingTalkProcessNodeSubmitDTO> nodeList,
                                                           Map<String, Object> formData) {
        Map<String, Object> variables = new HashMap<>();
        
        if (CollectionUtil.isEmpty(nodeList)) {
            return variables;
        }
        
        log.info("开始从节点列表提取参数，节点数量：{}", nodeList.size());
        
        // 遍历所有节点，提取参数
        for (DingTalkProcessNodeSubmitDTO node : nodeList) {
            extractVariablesFromNode(node, formData, variables);
        }
        
        log.info("从节点列表提取参数完成，提取到 {} 个参数", variables.size());
        return variables;
    }

    /**
     * 从单个节点提取参数
     */
    private void extractVariablesFromNode(DingTalkProcessNodeSubmitDTO node, Map<String, Object> formData, Map<String, Object> variables) {
        if (node == null) {
            return;
        }
        
        // 提取当前节点的参数
        if (StringUtils.hasText(node.getNodeId()) && node.getProperties() != null) {
            extractNodeParameters(node, formData, variables);
        }
        
        // 提交侧不再使用childNode字段
    }

    /**
     * 提取节点参数
     */
    private void extractNodeParameters(DingTalkProcessNodeSubmitDTO node, Map<String, Object> formData, Map<String, Object> variables) {
        DingTalkProcessNodeSubmitPropertiesDTO props = node.getProperties();
        
        // 根据节点类型提取不同的参数
        switch (node.getType()) {
            case APPROVER:
                extractApproverParameters(node, props, variables);
                break;
            case ROUTE:
                extractRouteParameters(node, props, variables);
                break;
            case CONDITION:
                extractConditionParameters(node, props, variables);
                break;
            case NOTIFIER:
                extractNotifierParameters(node, props, variables);
                break;
            default:
                // 其他节点类型暂时不提取参数
                break;
        }
    }

    /**
     * 提取审批节点参数
     */
    private void extractApproverParameters(DingTalkProcessNodeSubmitDTO node, DingTalkProcessNodeSubmitPropertiesDTO props, Map<String, Object> variables) {
        // 生成节点前缀，与DingTalkToBpmnConverter保持一致
        String nodePrefix = generateNodePrefix(node);
        
        // 提取审批人信息
        if (props.getCommonApprover() != null) {
            variables.put("approvalType_" + node.getNodeId(), props.getCommonApprover().name());
        }
        
        if (props.getActType() != null) {
            variables.put("actType_" + node.getNodeId(), props.getActType().name());
        }
        
        // 根据审批人类型提取对应的变量，与BPMN转换器保持一致
        switch (props.getCommonApprover()) {
            case SPECIFIED_MEMBER -> {
                if (CollectionUtil.isNotEmpty(props.getUserList())) {
                    if (props.getUserList().size() == 1) {
                        // 单个用户使用assignee
                        variables.put(nodePrefix + "assignee", props.getUserList().get(0));
                    } else {
                        // 多个用户使用candidateUsers
                        variables.put(nodePrefix + "candidateUsers", String.join(",", props.getUserList()));
                    }
                }
            }
            case SELF -> {
                // 自己审批使用initiator变量
                variables.put(nodePrefix + "assignee", "${initiator}");
            }
            case ROLE -> {
                if (CollectionUtil.isNotEmpty(props.getRoleList())) {
                    // 角色审批使用candidateGroups
                    variables.put(nodePrefix + "candidateGroups", String.join(",", props.getRoleList()));
                }
            }
        }
        
        // 保留原有的变量名用于其他用途
        if (CollectionUtil.isNotEmpty(props.getUserList())) {
            variables.put("approvers_" + node.getNodeId(), props.getUserList());
        }
        
        if (CollectionUtil.isNotEmpty(props.getRoleList())) {
            variables.put("roles_" + node.getNodeId(), props.getRoleList());
        }
    }

    /**
     * 提取路由节点参数
     */
    private void extractRouteParameters(DingTalkProcessNodeSubmitDTO node, DingTalkProcessNodeSubmitPropertiesDTO props, Map<String, Object> variables) {
        // 路由节点通常不需要提取额外参数
        // 条件逻辑会在条件节点中处理
    }

    /**
     * 提取条件节点参数
     */
    private void extractConditionParameters(DingTalkProcessNodeSubmitDTO node, DingTalkProcessNodeSubmitPropertiesDTO props, Map<String, Object> variables) {
        // 条件节点的参数提取逻辑
        // 这里可以根据具体的条件配置来提取参数
    }

    /**
     * 提取通知节点参数
     */
    private void extractNotifierParameters(DingTalkProcessNodeSubmitDTO node, DingTalkProcessNodeSubmitPropertiesDTO props, Map<String, Object> variables) {
        // 通知节点的参数提取逻辑
        // 这里可以根据具体的通知配置来提取参数
    }

    /**
     * 生成节点前缀（用于变量名）
     * 格式：节点类型_节点ID_
     * 与DingTalkToBpmnConverter保持一致
     */
    private String generateNodePrefix(DingTalkProcessNodeSubmitDTO node) {
        String nodeType = node.getType() == null ? "node" : node.getType().getType().toLowerCase();
        String nodeId = node.getNodeId() == null ? "unknown" : node.getNodeId().replaceAll("[^a-zA-Z0-9]", "_");
        return nodeType + "_" + nodeId + "_";
    }
}
