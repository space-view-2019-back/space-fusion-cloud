package com.sf.process.utils;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 钉钉条件转换器测试
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@SpringBootTest
@ActiveProfiles("test")
public class DingTalkConditionConverterTest {

    @Autowired
    private DingTalkConditionConverter conditionConverter;

    /**
     * 测试空条件转换
     */
    @Test
    public void testEmptyConditions() {
        String expression = conditionConverter.convertConditions(null);
        assertEquals("${true}", expression);

        expression = conditionConverter.convertConditions(List.of());
        assertEquals("${true}", expression);

        expression = conditionConverter.convertConditions(List.of(List.of()));
        assertEquals("${true}", expression);
    }

    /**
     * 测试部门条件转换
     */
    @Test
    public void testDeptConditionConversion() {
        // 构建部门条件
        Map<String, Object> deptCondition = Map.of(
            "paramKey", "dingtalk_origin_dept",
            "type", "dingtalk_actioner_dept_condition",
            "paramLabel", "发起人部门",
            "conds", List.of(Map.of(
                "type", "user",
                "value", "012366631420944375",
                "attrs", Map.of("name", "王欢")
            ))
        );

        List<List<Map<String, Object>>> conditions = List.of(List.of(deptCondition));
        
        String expression = conditionConverter.convertConditions(conditions);
        String description = conditionConverter.getConditionDescription(conditions);
        
        log.info("部门条件表达式: {}", expression);
        log.info("部门条件描述: {}", description);
        
        assertNotNull(expression);
        assertTrue(expression.startsWith("${"));
        assertTrue(expression.endsWith("}"));
        assertTrue(expression.contains("initiator"));
        assertTrue(expression.contains("012366631420944375"));
    }

    /**
     * 测试值条件转换
     */
    @Test
    public void testValueConditionConversion() {
        // 构建值条件
        Map<String, Object> valueCondition = Map.of(
            "type", "dingtalk_actioner_value_condition",
            "paramKey", "DDSelectField_1QQ4705DOQ9S0",
            "paramLabel", "单选框",
            "paramValues", List.of("option_0", "option_1")
        );

        List<List<Map<String, Object>>> conditions = List.of(List.of(valueCondition));
        
        String expression = conditionConverter.convertConditions(conditions);
        String description = conditionConverter.getConditionDescription(conditions);
        
        log.info("值条件表达式: {}", expression);
        log.info("值条件描述: {}", description);
        
        assertNotNull(expression);
        assertTrue(expression.startsWith("${"));
        assertTrue(expression.endsWith("}"));
        assertTrue(expression.contains("execution.getVariable"));
        assertTrue(expression.contains("DDSelectField_1QQ4705DOQ9S0"));
        assertTrue(expression.contains("in"));
    }

    /**
     * 测试复合条件转换（AND关系）
     */
    @Test
    public void testComplexAndConditions() {
        // 构建AND关系的复合条件
        Map<String, Object> deptCondition = Map.of(
            "type", "dingtalk_actioner_dept_condition",
            "paramKey", "dingtalk_origin_dept",
            "paramLabel", "发起人部门",
            "conds", List.of(Map.of("type", "dept", "value", "439437043"))
        );

        Map<String, Object> valueCondition = Map.of(
            "type", "dingtalk_actioner_value_condition",
            "paramKey", "DDSelectField_1QQ4705DOQ9S0",
            "paramLabel", "单选框",
            "paramValues", List.of("option_0")
        );

        // 同一个List表示AND关系
        List<List<Map<String, Object>>> conditions = List.of(
            List.of(deptCondition, valueCondition)
        );
        
        String expression = conditionConverter.convertConditions(conditions);
        String description = conditionConverter.getConditionDescription(conditions);
        
        log.info("AND复合条件表达式: {}", expression);
        log.info("AND复合条件描述: {}", description);
        
        assertNotNull(expression);
        assertTrue(expression.contains("&&"));
        assertTrue(expression.contains("initiatorDept"));
        assertTrue(expression.contains("execution.getVariable"));
    }

    /**
     * 测试多选条件转换（OR关系）
     */
    @Test
    public void testComplexOrConditions() {
        // 构建OR关系的条件
        Map<String, Object> condition1 = Map.of(
            "type", "dingtalk_actioner_dept_condition",
            "paramKey", "dingtalk_origin_dept",
            "paramLabel", "发起人部门",
            "conds", List.of(Map.of("type", "user", "value", "user001"))
        );

        Map<String, Object> condition2 = Map.of(
            "type", "dingtalk_actioner_value_condition",
            "paramKey", "status",
            "paramLabel", "状态",
            "paramValues", List.of("approved")
        );

        // 不同的List表示OR关系
        List<List<Map<String, Object>>> conditions = List.of(
            List.of(condition1),
            List.of(condition2)
        );
        
        String expression = conditionConverter.convertConditions(conditions);
        String description = conditionConverter.getConditionDescription(conditions);
        
        log.info("OR复合条件表达式: {}", expression);
        log.info("OR复合条件描述: {}", description);
        
        assertNotNull(expression);
        assertTrue(expression.contains("||"));
        assertTrue(expression.contains("initiator"));
        assertTrue(expression.contains("execution.getVariable"));
    }

    /**
     * 测试复杂混合条件转换
     */
    @Test
    public void testComplexMixedConditions() {
        // 构建复杂混合条件：(A && B) || (C && D)
        Map<String, Object> conditionA = Map.of(
            "type", "dingtalk_actioner_dept_condition",
            "paramKey", "dept",
            "paramLabel", "部门",
            "conds", List.of(Map.of("type", "dept", "value", "dept001"))
        );

        Map<String, Object> conditionB = Map.of(
            "type", "dingtalk_actioner_value_condition",
            "paramKey", "level",
            "paramLabel", "级别", 
            "paramValues", List.of("high")
        );

        Map<String, Object> conditionC = Map.of(
            "type", "dingtalk_actioner_value_condition",
            "paramKey", "type",
            "paramLabel", "类型",
            "paramValues", List.of("urgent")
        );

        Map<String, Object> conditionD = Map.of(
            "type", "dingtalk_actioner_dept_condition",
            "paramKey", "role",
            "paramLabel", "角色",
            "conds", List.of(Map.of("type", "user", "value", "admin"))
        );

        List<List<Map<String, Object>>> conditions = List.of(
            List.of(conditionA, conditionB), // A && B
            List.of(conditionC, conditionD)  // C && D
        );
        
        String expression = conditionConverter.convertConditions(conditions);
        String description = conditionConverter.getConditionDescription(conditions);
        
        log.info("复杂混合条件表达式: {}", expression);
        log.info("复杂混合条件描述: {}", description);
        
        assertNotNull(expression);
        assertTrue(expression.contains("&&"));
        assertTrue(expression.contains("||"));
        assertTrue(expression.contains("initiatorDept"));
        assertTrue(expression.contains("execution.getVariable"));
        
        // 验证条件描述
        assertTrue(description.contains("或者"));
        assertTrue(description.contains("且"));
    }

    /**
     * 测试未知条件类型处理
     */
    @Test
    public void testUnknownConditionType() {
        Map<String, Object> unknownCondition = Map.of(
            "type", "unknown_condition_type",
            "paramKey", "unknown_param",
            "paramLabel", "未知条件",
            "paramValue", "test_value"
        );

        List<List<Map<String, Object>>> conditions = List.of(List.of(unknownCondition));
        
        String expression = conditionConverter.convertConditions(conditions);
        
        log.info("未知条件类型表达式: {}", expression);
        
        assertNotNull(expression);
        assertTrue(expression.contains("execution.getVariable('unknown_param')"));
        assertTrue(expression.contains("test_value"));
    }

    /**
     * 测试异常情况处理
     */
    @Test
    public void testErrorHandling() {
        // 测试空条件对象
        Map<String, Object> emptyCondition = Map.of();
        List<List<Map<String, Object>>> conditions = List.of(List.of(emptyCondition));
        
        String expression = conditionConverter.convertConditions(conditions);
        assertEquals("${true}", expression);
        
        // 测试缺少type的条件
        Map<String, Object> noTypeCondition = Map.of("paramKey", "test");
        conditions = List.of(List.of(noTypeCondition));
        
        expression = conditionConverter.convertConditions(conditions);
        assertEquals("${true}", expression);
    }
} 