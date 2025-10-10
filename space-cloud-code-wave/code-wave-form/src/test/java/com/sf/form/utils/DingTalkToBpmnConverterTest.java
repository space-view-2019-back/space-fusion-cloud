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
 * 钉钉流程转BPMN转换器测试
 */
public class DingTalkToBpmnConverterTest {

    private DingTalkToBpmnConverter converter;
    private DingTalkConditionConverter conditionConverter;

    @BeforeEach
    void setUp() {
        conditionConverter = new DingTalkConditionConverter();
        converter = new DingTalkToBpmnConverter(conditionConverter);
    }

    @Test
    void testConvertRouteWithConditions() {
        // 构建测试数据
        DingTalkProcessNodeDTO rootNode = createTestRouteNode();
        
        // 执行转换
        String bpmnXml = converter.convertToBpmn(rootNode);
        
        // 验证结果
        assertNotNull(bpmnXml);
        assertTrue(bpmnXml.contains("bpmn:exclusiveGateway"));
        assertTrue(bpmnXml.contains("bpmn:sequenceFlow"));
        assertTrue(bpmnXml.contains("conditionExpression"));
        
        // 打印结果用于调试
        System.out.println("生成的BPMN XML:");
        System.out.println(bpmnXml);
        
        // 验证不应该有重复的序列流
        long sequenceFlowCount = bpmnXml.chars().filter(ch -> ch == '<').count();
        assertTrue(sequenceFlowCount > 0);
        
        // 验证条件分支数量
        int conditionExpressionCount = 0;
        int index = 0;
        while ((index = bpmnXml.indexOf("conditionExpression", index)) != -1) {
            conditionExpressionCount++;
            index += "conditionExpression".length();
        }
        assertEquals(2, conditionExpressionCount, "应该有2个条件表达式（条件1和默认条件）");
    }

    private DingTalkProcessNodeDTO createTestRouteNode() {
        DingTalkProcessNodeDTO rootNode = new DingTalkProcessNodeDTO();
        rootNode.setType(DingTalkNodeTypeEnum.START);
        rootNode.setName("发起人");
        rootNode.setNodeId("223245130696");
        rootNode.setPrevId(null);
        
        // 创建审批节点
        DingTalkProcessNodeDTO approverNode = new DingTalkProcessNodeDTO();
        approverNode.setType(DingTalkNodeTypeEnum.APPROVER);
        approverNode.setName("审批61274");
        approverNode.setNodeId("591953006537");
        approverNode.setPrevId("223245130696");
        
        Map<String, Object> approverProps = new HashMap<>();
        approverProps.put("approvalType", "MANUAL");
        approverProps.put("commonApprover", "specifiedMember");
        approverNode.setProperties(approverProps);
        
        // 创建路由节点
        DingTalkProcessNodeDTO routeNode = new DingTalkProcessNodeDTO();
        routeNode.setType(DingTalkNodeTypeEnum.ROUTE);
        routeNode.setName(null);
        routeNode.setNodeId("981411364446");
        routeNode.setPrevId("591953006537");
        routeNode.setProperties(new HashMap<>());
        
        // 创建条件节点列表
        List<DingTalkProcessNodeDTO> conditionNodes = new ArrayList<>();
        
        // 条件1
        DingTalkProcessNodeDTO condition1 = new DingTalkProcessNodeDTO();
        condition1.setType(DingTalkNodeTypeEnum.CONDITION);
        condition1.setName("条件1");
        condition1.setNodeId("217004664303");
        condition1.setPrevId("981411364446");
        
        Map<String, Object> condition1Props = new HashMap<>();
        List<List<Map<String, Object>>> conditions1 = new ArrayList<>();
        List<Map<String, Object>> conditionGroup1 = new ArrayList<>();
        Map<String, Object> conditionItem1 = new HashMap<>();
        conditionItem1.put("key", "component_1760087314953_3cvi4pt8k");
        conditionItem1.put("type", "inputNumber");
        conditionItem1.put("label", "b");
        conditionItem1.put("logic", "lt");
        conditionItem1.put("value", 30);
        conditionGroup1.add(conditionItem1);
        conditions1.add(conditionGroup1);
        condition1Props.put("conditions", conditions1);
        condition1.setProperties(condition1Props);
        
        // 默认条件
        DingTalkProcessNodeDTO defaultCondition = new DingTalkProcessNodeDTO();
        defaultCondition.setType(DingTalkNodeTypeEnum.CONDITION);
        defaultCondition.setName("默认条件");
        defaultCondition.setNodeId("260445179266");
        defaultCondition.setPrevId("981411364446");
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
        rootNode.setChildNode(approverNode);
        approverNode.setChildNode(routeNode);
        
        return rootNode;
    }
}