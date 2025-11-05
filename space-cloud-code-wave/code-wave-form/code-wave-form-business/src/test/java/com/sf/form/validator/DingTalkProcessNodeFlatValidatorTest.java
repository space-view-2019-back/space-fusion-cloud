package com.sf.form.validator;

import com.sf.core.exception.InvalidParamException;
import com.sf.form.model.dto.DingTalkProcessNodeDTO;
import com.sf.form.model.dto.DingTalkProcessNodeFlatDTO;
import com.sf.form.model.enums.DingTalkNodeTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 扁平化钉钉流程节点校验器测试
 *
 * @author system
 * @since 2025-01-15
 */
@SpringBootTest
class DingTalkProcessNodeFlatValidatorTest {

    private DingTalkProcessNodeFlatValidator validator;

    @BeforeEach
    void setUp() {
        validator = new DingTalkProcessNodeFlatValidator();
    }

    @Test
    void testValidateProcessStructureFlat_Success() {
        // 准备测试数据 - 扁平化节点数组
        List<DingTalkProcessNodeFlatDTO> flatNodes = createTestFlatNodes();
        
        // 准备原始配置
        DingTalkProcessNodeDTO definedConfig = createTestDefinedConfig();
        
        // 执行校验 - 应该通过
        assertDoesNotThrow(() -> {
            validator.validateProcessStructureFlat(flatNodes, definedConfig);
        });
    }

    @Test
    void testValidateProcessStructureFlat_EmptyFlatNodes() {
        // 准备测试数据 - 空的扁平化节点数组
        List<DingTalkProcessNodeFlatDTO> flatNodes = new ArrayList<>();
        
        // 准备原始配置
        DingTalkProcessNodeDTO definedConfig = createTestDefinedConfig();
        
        // 执行校验 - 应该抛出异常
        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessStructureFlat(flatNodes, definedConfig);
        });
    }

    @Test
    void testValidateProcessStructureFlat_NullDefinedConfig() {
        // 准备测试数据 - 扁平化节点数组
        List<DingTalkProcessNodeFlatDTO> flatNodes = createTestFlatNodes();
        
        // 执行校验 - 应该抛出异常
        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessStructureFlat(flatNodes, null);
        });
    }

    @Test
    void testValidateProcessStructureFlat_ConditionNodesMatch() {
        // 准备测试数据 - 包含条件节点的扁平化数组
        List<DingTalkProcessNodeFlatDTO> flatNodes = createTestFlatNodesWithConditions();
        
        // 准备原始配置 - 包含ROUTE节点和conditionNodes
        DingTalkProcessNodeDTO definedConfig = createTestDefinedConfigWithConditions();
        
        // 执行校验 - 应该通过
        assertDoesNotThrow(() -> {
            validator.validateProcessStructureFlat(flatNodes, definedConfig);
        });
    }

    @Test
    void testValidateProcessStructureFlat_ConditionNodesMismatch() {
        // 准备测试数据 - 条件节点不匹配
        List<DingTalkProcessNodeFlatDTO> flatNodes = createTestFlatNodesWithMismatchedConditions();
        
        // 准备原始配置
        DingTalkProcessNodeDTO definedConfig = createTestDefinedConfigWithConditions();
        
        // 执行校验 - 应该抛出异常
        assertThrows(InvalidParamException.class, () -> {
            validator.validateProcessStructureFlat(flatNodes, definedConfig);
        });
    }

    @Test
    void testExtractVariablesFromFlatNodes() {
        // 准备测试数据
        List<DingTalkProcessNodeFlatDTO> flatNodes = createTestFlatNodesWithConditions();
        Map<String, Object> formData = new HashMap<>();
        formData.put("testField", "testValue");
        
        // 执行参数提取
        Map<String, Object> variables = validator.extractVariablesFromFlatNodes(flatNodes, formData);
        
        // 验证结果
        assertNotNull(variables);
        assertTrue(variables.containsKey("conditions"));
        assertTrue(variables.containsKey("approvers"));
        
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> conditions = (List<Map<String, Object>>) variables.get("conditions");
        assertNotNull(conditions);
        assertFalse(conditions.isEmpty());
        
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> approvers = (List<Map<String, Object>>) variables.get("approvers");
        assertNotNull(approvers);
        assertFalse(approvers.isEmpty());
    }

    @Test
    void testExtractVariablesFromFlatNodes_EmptyNodes() {
        // 准备测试数据 - 空的扁平化节点数组
        List<DingTalkProcessNodeFlatDTO> flatNodes = new ArrayList<>();
        Map<String, Object> formData = new HashMap<>();
        
        // 执行参数提取
        Map<String, Object> variables = validator.extractVariablesFromFlatNodes(flatNodes, formData);
        
        // 验证结果 - 应该返回空Map
        assertNotNull(variables);
        assertTrue(variables.isEmpty());
    }

    /**
     * 创建测试用的扁平化节点数组
     */
    private List<DingTalkProcessNodeFlatDTO> createTestFlatNodes() {
        List<DingTalkProcessNodeFlatDTO> flatNodes = new ArrayList<>();
        
        // 开始节点
        DingTalkProcessNodeFlatDTO startNode = new DingTalkProcessNodeFlatDTO();
        startNode.setNodeId("start");
        startNode.setType(DingTalkNodeTypeEnum.START);
        startNode.setName("开始");
        startNode.setIsConditionNode(false);
        flatNodes.add(startNode);
        
        // 审批节点
        DingTalkProcessNodeFlatDTO approverNode = new DingTalkProcessNodeFlatDTO();
        approverNode.setNodeId("approver1");
        approverNode.setType(DingTalkNodeTypeEnum.APPROVER);
        approverNode.setName("审批人1");
        approverNode.setIsConditionNode(false);
        approverNode.setProperties(createApproverProperties());
        flatNodes.add(approverNode);
        
        return flatNodes;
    }

    /**
     * 创建包含条件节点的测试扁平化数组
     */
    private List<DingTalkProcessNodeFlatDTO> createTestFlatNodesWithConditions() {
        List<DingTalkProcessNodeFlatDTO> flatNodes = new ArrayList<>();
        
        // 开始节点
        DingTalkProcessNodeFlatDTO startNode = new DingTalkProcessNodeFlatDTO();
        startNode.setNodeId("start");
        startNode.setType(DingTalkNodeTypeEnum.START);
        startNode.setName("开始");
        startNode.setIsConditionNode(false);
        flatNodes.add(startNode);
        
        // 条件节点1
        DingTalkProcessNodeFlatDTO conditionNode1 = new DingTalkProcessNodeFlatDTO();
        conditionNode1.setNodeId("condition1");
        conditionNode1.setType(DingTalkNodeTypeEnum.CONDITION);
        conditionNode1.setName("条件1");
        conditionNode1.setIsConditionNode(true);
        conditionNode1.setConditionGroupId("route1");
        conditionNode1.setConditionOrder(0);
        conditionNode1.setProperties(createConditionProperties());
        flatNodes.add(conditionNode1);
        
        // 条件节点2
        DingTalkProcessNodeFlatDTO conditionNode2 = new DingTalkProcessNodeFlatDTO();
        conditionNode2.setNodeId("condition2");
        conditionNode2.setType(DingTalkNodeTypeEnum.CONDITION);
        conditionNode2.setName("条件2");
        conditionNode2.setIsConditionNode(true);
        conditionNode2.setConditionGroupId("route1");
        conditionNode2.setConditionOrder(1);
        conditionNode2.setProperties(createConditionProperties());
        flatNodes.add(conditionNode2);
        
        // 审批节点
        DingTalkProcessNodeFlatDTO approverNode = new DingTalkProcessNodeFlatDTO();
        approverNode.setNodeId("approver1");
        approverNode.setType(DingTalkNodeTypeEnum.APPROVER);
        approverNode.setName("审批人1");
        approverNode.setIsConditionNode(false);
        approverNode.setProperties(createApproverProperties());
        flatNodes.add(approverNode);
        
        return flatNodes;
    }

    /**
     * 创建条件不匹配的测试扁平化数组
     */
    private List<DingTalkProcessNodeFlatDTO> createTestFlatNodesWithMismatchedConditions() {
        List<DingTalkProcessNodeFlatDTO> flatNodes = new ArrayList<>();
        
        // 开始节点
        DingTalkProcessNodeFlatDTO startNode = new DingTalkProcessNodeFlatDTO();
        startNode.setNodeId("start");
        startNode.setType(DingTalkNodeTypeEnum.START);
        startNode.setName("开始");
        startNode.setIsConditionNode(false);
        flatNodes.add(startNode);
        
        // 条件节点 - 类型不匹配
        DingTalkProcessNodeFlatDTO conditionNode = new DingTalkProcessNodeFlatDTO();
        conditionNode.setNodeId("condition1");
        conditionNode.setType(DingTalkNodeTypeEnum.APPROVER); // 类型不匹配
        conditionNode.setName("条件1");
        conditionNode.setIsConditionNode(true);
        conditionNode.setConditionGroupId("route1");
        conditionNode.setConditionOrder(0);
        flatNodes.add(conditionNode);
        
        return flatNodes;
    }

    /**
     * 创建测试用的原始配置
     */
    private DingTalkProcessNodeDTO createTestDefinedConfig() {
        DingTalkProcessNodeDTO startNode = new DingTalkProcessNodeDTO();
        startNode.setNodeId("start");
        startNode.setType(DingTalkNodeTypeEnum.START);
        startNode.setName("开始");
        
        DingTalkProcessNodeDTO approverNode = new DingTalkProcessNodeDTO();
        approverNode.setNodeId("approver1");
        approverNode.setType(DingTalkNodeTypeEnum.APPROVER);
        approverNode.setName("审批人1");
        approverNode.setProperties(createApproverProperties());
        
        startNode.setChildNode(approverNode);
        return startNode;
    }

    /**
     * 创建包含条件节点的测试原始配置
     */
    private DingTalkProcessNodeDTO createTestDefinedConfigWithConditions() {
        DingTalkProcessNodeDTO startNode = new DingTalkProcessNodeDTO();
        startNode.setNodeId("start");
        startNode.setType(DingTalkNodeTypeEnum.START);
        startNode.setName("开始");
        
        // ROUTE节点
        DingTalkProcessNodeDTO routeNode = new DingTalkProcessNodeDTO();
        routeNode.setNodeId("route1");
        routeNode.setType(DingTalkNodeTypeEnum.ROUTE);
        routeNode.setName("路由");
        
        // 条件节点列表
        List<DingTalkProcessNodeDTO> conditionNodes = new ArrayList<>();
        
        DingTalkProcessNodeDTO conditionNode1 = new DingTalkProcessNodeDTO();
        conditionNode1.setNodeId("condition1");
        conditionNode1.setType(DingTalkNodeTypeEnum.CONDITION);
        conditionNode1.setName("条件1");
        conditionNode1.setProperties(createConditionProperties());
        conditionNodes.add(conditionNode1);
        
        DingTalkProcessNodeDTO conditionNode2 = new DingTalkProcessNodeDTO();
        conditionNode2.setNodeId("condition2");
        conditionNode2.setType(DingTalkNodeTypeEnum.CONDITION);
        conditionNode2.setName("条件2");
        conditionNode2.setProperties(createConditionProperties());
        conditionNodes.add(conditionNode2);
        
        routeNode.setConditionNodes(conditionNodes);
        
        // 审批节点
        DingTalkProcessNodeDTO approverNode = new DingTalkProcessNodeDTO();
        approverNode.setNodeId("approver1");
        approverNode.setType(DingTalkNodeTypeEnum.APPROVER);
        approverNode.setName("审批人1");
        approverNode.setProperties(createApproverProperties());
        
        routeNode.setChildNode(approverNode);
        startNode.setChildNode(routeNode);
        
        return startNode;
    }

    /**
     * 创建审批人属性
     */
    private Map<String, Object> createApproverProperties() {
        Map<String, Object> properties = new HashMap<>();
        properties.put("commonApprover", "SPECIFIED_MEMBER");
        properties.put("userList", Arrays.asList("user1", "user2"));
        properties.put("actType", "AND");
        properties.put("approvalType", "MANUAL");
        return properties;
    }

    /**
     * 创建条件属性
     */
    private Map<String, Object> createConditionProperties() {
        Map<String, Object> properties = new HashMap<>();
        
        List<Map<String, Object>> conditions = new ArrayList<>();
        Map<String, Object> condition = new HashMap<>();
        condition.put("key", "testField");
        condition.put("type", "input");
        condition.put("logic", "eq");
        condition.put("value", "testValue");
        conditions.add(condition);
        
        properties.put("conditions", conditions);
        return properties;
    }
}
