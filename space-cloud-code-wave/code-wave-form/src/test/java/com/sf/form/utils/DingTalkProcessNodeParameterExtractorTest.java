package com.sf.form.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sf.form.model.dto.DingTalkProcessNodeDTO;
import com.sf.form.model.enums.DingTalkNodeTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 钉钉流程节点参数解析器测试类
 *
 * @author system
 * @since 2025-01-15
 */
@ExtendWith(MockitoExtension.class)
class DingTalkProcessNodeParameterExtractorTest {

    @Mock
    private DingTalkConditionConverter conditionConverter;

    @InjectMocks
    private DingTalkProcessNodeParameterExtractor parameterExtractor;

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
    }

    @Test
    void testExtractProcessVariables_WithApproverNode() {
        // 准备测试数据
        DingTalkProcessNodeDTO processNode = createApproverNode();
        Map<String, Object> formData = createFormData();

        // Mock条件转换器
        when(conditionConverter.convertConditions(any())).thenReturn("execution.getVariable('amount') > 1000");

        // 执行测试
        Map<String, Object> result = parameterExtractor.extractProcessVariables(processNode, formData);

        // 验证结果
        assertNotNull(result);
        assertEquals("测试流程", result.get("processName"));
        assertEquals("APPROVER", result.get("processType"));
        assertEquals("user123", result.get("initiator"));
        assertEquals("张三", result.get("initiatorName"));
        assertEquals("测试申请", result.get("reason"));
        assertEquals(1000.0, result.get("amount"));

        // 验证审批人配置
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> approvers = (List<Map<String, Object>>) result.get("approvers");
        assertNotNull(approvers);
        assertEquals(1, approvers.size());
        
        Map<String, Object> approver = approvers.get(0);
        assertEquals("user", approver.get("approverType"));
        @SuppressWarnings("unchecked")
        List<String> userIds = (List<String>) approver.get("userIds");
        assertEquals(Arrays.asList("user456", "user789"), userIds);
    }

    @Test
    void testExtractProcessVariables_WithRouteNode() {
        // 准备测试数据
        DingTalkProcessNodeDTO processNode = createRouteNode();
        Map<String, Object> formData = createFormData();

        // Mock条件转换器
        when(conditionConverter.convertConditions(any())).thenReturn("execution.getVariable('amount') > 1000");

        // 执行测试
        Map<String, Object> result = parameterExtractor.extractProcessVariables(processNode, formData);

        // 验证结果
        assertNotNull(result);
        assertEquals("条件分支流程", result.get("processName"));
        assertEquals("ROUTE", result.get("processType"));

        // 验证条件配置
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> conditions = (List<Map<String, Object>>) result.get("conditions");
        assertNotNull(conditions);
        assertEquals(1, conditions.size());
        
        Map<String, Object> condition = conditions.get(0);
        assertEquals("金额大于1000", condition.get("name"));
        assertEquals("execution.getVariable('amount') > 1000", condition.get("expression"));
    }

    @Test
    void testExtractProcessVariables_WithNotifierNode() {
        // 准备测试数据
        DingTalkProcessNodeDTO processNode = createNotifierNode();
        Map<String, Object> formData = createFormData();

        // 执行测试
        Map<String, Object> result = parameterExtractor.extractProcessVariables(processNode, formData);

        // 验证结果
        assertNotNull(result);
        assertEquals("通知流程", result.get("processName"));
        assertEquals("NOTIFIER", result.get("processType"));

        // 验证通知人配置
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> notifiers = (List<Map<String, Object>>) result.get("notifiers");
        assertNotNull(notifiers);
        assertEquals(1, notifiers.size());
        
        Map<String, Object> notifier = notifiers.get(0);
        assertEquals("user", notifier.get("notifierType"));
        @SuppressWarnings("unchecked")
        List<String> userIds = (List<String>) notifier.get("userIds");
        assertEquals(Arrays.asList("user999"), userIds);
    }

/*    @Test
    void testExtractProcessVariables_WithNullNode() {
        // 执行测试
        Map<String, Object> result = parameterExtractor.extractProcessVariables(null, createFormData());

        // 验证结果
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }*/

    @Test
    void testExtractProcessVariables_WithNullFormData() {
        // 准备测试数据
        DingTalkProcessNodeDTO processNode = createApproverNode();

        // 执行测试
        Map<String, Object> result = parameterExtractor.extractProcessVariables(processNode, null);

        // 验证结果
        assertNotNull(result);
        assertEquals("测试流程", result.get("processName"));
        assertEquals("APPROVER", result.get("processType"));
    }

    @Test
    void testExtractApproverIds() {
        // 准备测试数据
        DingTalkProcessNodeDTO processNode = createComplexProcessNode();

        // 执行测试
        List<String> result = parameterExtractor.extractApproverIds(processNode);

        // 验证结果
        assertNotNull(result);
        assertEquals(3, result.size());
        assertTrue(result.contains("user456"));
        assertTrue(result.contains("user789"));
        assertTrue(result.contains("user999"));
    }

    @Test
    void testExtractApproverIds_WithNullNode() {
        // 执行测试
        List<String> result = parameterExtractor.extractApproverIds(null);

        // 验证结果
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    /**
     * 创建审批人节点
     */
    private DingTalkProcessNodeDTO createApproverNode() {
        DingTalkProcessNodeDTO node = new DingTalkProcessNodeDTO();
        node.setType(DingTalkNodeTypeEnum.APPROVER);
        node.setName("测试流程");
        node.setNodeId("node1");

        Map<String, Object> properties = new HashMap<>();
        properties.put("approvalType", "user");
        properties.put("actType", "AND");

        List<Map<String, Object>> approvers = new ArrayList<>();
        Map<String, Object> approver = new HashMap<>();
        approver.put("approverType", "user");
        approver.put("userIds", Arrays.asList("user456", "user789"));
        approvers.add(approver);
        properties.put("approvers", approvers);

        node.setProperties(properties);
        return node;
    }

    /**
     * 创建路由节点
     */
    private DingTalkProcessNodeDTO createRouteNode() {
        DingTalkProcessNodeDTO node = new DingTalkProcessNodeDTO();
        node.setType(DingTalkNodeTypeEnum.ROUTE);
        node.setName("条件分支流程");
        node.setNodeId("route1");

        List<DingTalkProcessNodeDTO> conditionNodes = new ArrayList<>();
        DingTalkProcessNodeDTO conditionNode = new DingTalkProcessNodeDTO();
        conditionNode.setName("金额大于1000");
        conditionNode.setNodeId("condition1");

        Map<String, Object> conditionProperties = new HashMap<>();
        List<Map<String, Object>> conditions = new ArrayList<>();
        Map<String, Object> condition = new HashMap<>();
        condition.put("paramKey", "amount");
        condition.put("paramLabel", "金额");
        condition.put("key", "gt");
        condition.put("upperBound", "1000");
        conditions.add(condition);
        conditionProperties.put("conditions", conditions);
        conditionNode.setProperties(conditionProperties);

        conditionNodes.add(conditionNode);
        node.setConditionNodes(conditionNodes);

        return node;
    }

    /**
     * 创建通知节点
     */
    private DingTalkProcessNodeDTO createNotifierNode() {
        DingTalkProcessNodeDTO node = new DingTalkProcessNodeDTO();
        node.setType(DingTalkNodeTypeEnum.NOTIFIER);
        node.setName("通知流程");
        node.setNodeId("notifier1");

        Map<String, Object> properties = new HashMap<>();
        List<Map<String, Object>> notifiers = new ArrayList<>();
        Map<String, Object> notifier = new HashMap<>();
        notifier.put("notifierType", "user");
        notifier.put("userIds", Arrays.asList("user999"));
        notifiers.add(notifier);
        properties.put("notifiers", notifiers);

        node.setProperties(properties);
        return node;
    }

    /**
     * 创建复杂流程节点（包含多个审批人）
     */
    private DingTalkProcessNodeDTO createComplexProcessNode() {
        DingTalkProcessNodeDTO rootNode = createApproverNode();
        
        // 添加子节点
        DingTalkProcessNodeDTO childNode = new DingTalkProcessNodeDTO();
        childNode.setType(DingTalkNodeTypeEnum.APPROVER);
        childNode.setName("二级审批");
        childNode.setNodeId("node2");

        Map<String, Object> childProperties = new HashMap<>();
        List<Map<String, Object>> childApprovers = new ArrayList<>();
        Map<String, Object> childApprover = new HashMap<>();
        childApprover.put("approverType", "user");
        childApprover.put("userIds", Arrays.asList("user999"));
        childApprovers.add(childApprover);
        childProperties.put("approvers", childApprovers);
        childNode.setProperties(childProperties);

        rootNode.setChildNode(childNode);
        return rootNode;
    }

    /**
     * 创建表单数据
     */
    private Map<String, Object> createFormData() {
        Map<String, Object> formData = new HashMap<>();
        formData.put("initiator", "user123");
        formData.put("initiatorName", "张三");
        formData.put("reason", "测试申请");
        formData.put("amount", 1000.0);
        formData.put("department", "技术部");
        return formData;
    }
}
