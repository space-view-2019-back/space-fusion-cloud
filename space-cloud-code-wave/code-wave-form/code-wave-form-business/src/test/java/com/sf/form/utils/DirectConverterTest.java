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
 * 直接测试转换器核心方法
 */
public class DirectConverterTest {

    private DingTalkToBpmnConverter converter;
    private DingTalkConditionConverter conditionConverter;

    @BeforeEach
    void setUp() {
        conditionConverter = new DingTalkConditionConverter();
        converter = new DingTalkToBpmnConverter(conditionConverter);
    }

    @Test
    void testConditionExpressionBuilding() {
        // 测试条件表达式构建
        DingTalkProcessNodeDTO conditionNode = createTestConditionNode();
        
        // 使用反射调用私有方法进行测试
        try {
            java.lang.reflect.Method method = DingTalkToBpmnConverter.class
                .getDeclaredMethod("buildConditionExpression", DingTalkProcessNodeDTO.class);
            method.setAccessible(true);
            
            String expression = (String) method.invoke(converter, conditionNode);
            
            assertNotNull(expression);
            assertTrue(expression.contains("${"), "条件表达式应该包含EL表达式");
            System.out.println("条件表达式: " + expression);
            
        } catch (Exception e) {
            fail("测试失败: " + e.getMessage());
        }
    }

    @Test
    void testNodeIdGeneration() {
        // 测试节点ID生成
        DingTalkProcessNodeDTO node = new DingTalkProcessNodeDTO();
        node.setType(DingTalkNodeTypeEnum.ROUTE);
        node.setNodeId("981411364446");
        
        try {
            java.lang.reflect.Method method = DingTalkToBpmnConverter.class
                .getDeclaredMethod("generateNodeId", DingTalkProcessNodeDTO.class);
            method.setAccessible(true);
            
            String nodeId = (String) method.invoke(converter, node);
            
            assertNotNull(nodeId);
            assertTrue(nodeId.startsWith("Gateway_"), "路由节点ID应该以Gateway_开头");
            System.out.println("生成的节点ID: " + nodeId);
            
        } catch (Exception e) {
            fail("测试失败: " + e.getMessage());
        }
    }

    private DingTalkProcessNodeDTO createTestConditionNode() {
        DingTalkProcessNodeDTO conditionNode = new DingTalkProcessNodeDTO();
        conditionNode.setType(DingTalkNodeTypeEnum.CONDITION);
        conditionNode.setName("条件1");
        conditionNode.setNodeId("217004664303");
        conditionNode.setIsdefault(false);
        
        Map<String, Object> properties = new HashMap<>();
        List<List<Map<String, Object>>> conditions = new ArrayList<>();
        List<Map<String, Object>> conditionGroup = new ArrayList<>();
        
        Map<String, Object> conditionItem = new HashMap<>();
        conditionItem.put("key", "component_1760087314953_3cvi4pt8k");
        conditionItem.put("type", "inputNumber");
        conditionItem.put("label", "b");
        conditionItem.put("logic", "lt");
        conditionItem.put("value", 30);
        
        conditionGroup.add(conditionItem);
        conditions.add(conditionGroup);
        properties.put("conditions", conditions);
        conditionNode.setProperties(properties);
        
        return conditionNode;
    }
}

