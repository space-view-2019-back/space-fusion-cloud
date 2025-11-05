package com.sf.form.utils;

import com.sf.form.model.dto.DingTalkProcessNodeDTO;
import com.sf.form.model.enums.DingTalkNodeTypeEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 简单的转换器测试
 */
public class SimpleConverterTest {

    private DingTalkToBpmnConverter converter;
    private DingTalkConditionConverter conditionConverter;

    @BeforeEach
    void setUp() {
        conditionConverter = new DingTalkConditionConverter();
        converter = new DingTalkToBpmnConverter(conditionConverter);
    }

    @Test
    void testRouteNodeConversion() {
        // 创建简单的路由节点测试
        DingTalkProcessNodeDTO routeNode = createSimpleRouteNode();
        
        // 执行转换
        String bpmnXml = converter.convertToBpmn(routeNode);
        
        // 基本验证
        assertNotNull(bpmnXml);
        System.out.println("生成的BPMN XML:");
        System.out.println(bpmnXml);
        
        // 验证包含必要的BPMN元素
        assertTrue(bpmnXml.contains("bpmn:exclusiveGateway"), "应该包含排他网关");
        assertTrue(bpmnXml.contains("bpmn:sequenceFlow"), "应该包含序列流");
        
        // 验证条件表达式数量
        int conditionCount = countOccurrences(bpmnXml, "conditionExpression");
        assertEquals(2, conditionCount, "应该有2个条件表达式");
        
        // 验证序列流数量
        int sequenceFlowCount = countOccurrences(bpmnXml, "bpmn:sequenceFlow");
        assertEquals(3, sequenceFlowCount, "应该有3个序列流（进入网关1个，从网关出去2个）");
    }

    private DingTalkProcessNodeDTO createSimpleRouteNode() {
        // 创建开始节点
        DingTalkProcessNodeDTO startNode = new DingTalkProcessNodeDTO();
        startNode.setType(DingTalkNodeTypeEnum.START);
        startNode.setName("开始");
        startNode.setNodeId("start_1");
        startNode.setPrevId(null);
        
        // 创建路由节点
        DingTalkProcessNodeDTO routeNode = new DingTalkProcessNodeDTO();
        routeNode.setType(DingTalkNodeTypeEnum.ROUTE);
        routeNode.setName("路由节点");
        routeNode.setNodeId("route_1");
        routeNode.setPrevId("start_1");
        routeNode.setProperties(new HashMap<>());
        
        // 创建条件节点列表
        List<DingTalkProcessNodeDTO> conditionNodes = new ArrayList<>();
        
        // 条件1
        DingTalkProcessNodeDTO condition1 = new DingTalkProcessNodeDTO();
        condition1.setType(DingTalkNodeTypeEnum.CONDITION);
        condition1.setName("条件1");
        condition1.setNodeId("condition_1");
        condition1.setPrevId("route_1");
        
        Map<String, Object> condition1Props = new HashMap<>();
        List<List<Map<String, Object>>> conditions1 = new ArrayList<>();
        List<Map<String, Object>> conditionGroup1 = new ArrayList<>();
        Map<String, Object> conditionItem1 = new HashMap<>();
        conditionItem1.put("key", "test_field");
        conditionItem1.put("type", "inputNumber");
        conditionItem1.put("label", "测试字段");
        conditionItem1.put("logic", "gt");
        conditionItem1.put("value", 100);
        conditionGroup1.add(conditionItem1);
        conditions1.add(conditionGroup1);
        condition1Props.put("conditions", conditions1);
        condition1.setProperties(condition1Props);
        
        // 默认条件
        DingTalkProcessNodeDTO defaultCondition = new DingTalkProcessNodeDTO();
        defaultCondition.setType(DingTalkNodeTypeEnum.CONDITION);
        defaultCondition.setName("默认条件");
        defaultCondition.setNodeId("default_condition");
        defaultCondition.setPrevId("route_1");
        defaultCondition.setIsdefault(true);
        
        Map<String, Object> defaultProps = new HashMap<>();
        List<List<Map<String, Object>>> defaultConditions = new ArrayList<>();
        List<Map<String, Object>> defaultGroup = new ArrayList<>();
        defaultConditions.add(defaultGroup);
        defaultProps.put("conditions", defaultConditions);
        defaultCondition.setProperties(defaultProps);
        
        conditionNodes.add(condition1);
        conditionNodes.add(defaultCondition);
        routeNode.setConditionNodes(conditionNodes);
        
        // 连接节点
        startNode.setChildNode(routeNode);
        
        return startNode;
    }
    
    private int countOccurrences(String text, String pattern) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(pattern, index)) != -1) {
            count++;
            index += pattern.length();
        }
        return count;
    }
}

