package com.sf.form.utils;

import com.sf.core.exception.InvalidParamException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 钉钉条件转换器测试类
 * 
 * @author CodeWave
 * @since 2025-01-01
 */
@ExtendWith(MockitoExtension.class)
class DingTalkConditionConverterTest {

    @InjectMocks
    private DingTalkConditionConverter conditionConverter;

    @BeforeEach
    void setUp() {
        conditionConverter = new DingTalkConditionConverter();
    }

    @Test
    void testConvertConditions_EmptyConditions() {
        // 测试空条件
        String result = conditionConverter.convertConditions(null);
        assertEquals("${true}", result);

        result = conditionConverter.convertConditions(Arrays.asList());
        assertEquals("${true}", result);
    }

    @Test
    void testConvertConditions_SingleFormNumberCondition() {
        // 测试单表单数字条件
        Map<String, Object> condition = new HashMap<>();
        condition.put("type", "inputNumber");
        condition.put("key", "amount");
        condition.put("label", "金额");
        condition.put("value", 100);
        condition.put("logic", "gt");

        List<List<Map<String, Object>>> conditions = Arrays.asList(
                Arrays.asList(condition)
        );

        String result = conditionConverter.convertConditions(conditions);
        assertTrue(result.contains("execution.getVariable('amount') > 100"));
    }

    @Test
    void testConvertConditions_SingleFormSelectCondition() {
        // 测试单表单选择条件
        Map<String, Object> condition = new HashMap<>();
        condition.put("type", "select");
        condition.put("key", "status");
        condition.put("label", "状态");
        condition.put("value", "active");
        condition.put("multiple", false);
        condition.put("logic", "eq");

        List<List<Map<String, Object>>> conditions = Arrays.asList(
                Arrays.asList(condition)
        );

        String result = conditionConverter.convertConditions(conditions);
        assertTrue(result.contains("execution.getVariable('status') == 'active'"));
    }

    @Test
    void testConvertConditions_SubFormNumberCondition() {
        // 测试子表单数字条件
        Map<String, Object> condition = new HashMap<>();
        condition.put("type", "inputNumber");
        condition.put("key", "component_1759054770986_v8capxol6");
        condition.put("label", "子表格1.数字输入");
        condition.put("value", 222);
        condition.put("parentFieldId", "component_1759054767777_zous4588o");
        condition.put("logic", "anyEquals");

        List<List<Map<String, Object>>> conditions = Arrays.asList(
                Arrays.asList(condition)
        );

        String result = conditionConverter.convertConditions(conditions);
        assertTrue(result.contains("execution.getVariable('component_1759054770986_v8capxol6') != null"));
        assertTrue(result.contains("stream().anyMatch(v -> v == 222)"));
    }

    @Test
    void testConvertConditions_SubFormSelectCondition() {
        // 测试子表单选择条件
        Map<String, Object> condition = new HashMap<>();
        condition.put("type", "select");
        condition.put("key", "component_1759054787691_q2rxo7llp");
        condition.put("label", "子表格1.下拉选择2");
        condition.put("value", Arrays.asList("opkq66wi1vbfoqa8slhnob"));
        condition.put("multiple", true);
        condition.put("parentFieldId", "component_1759054767777_zous4588o");
        condition.put("logic", "anyContains");

        List<List<Map<String, Object>>> conditions = Arrays.asList(
                Arrays.asList(condition)
        );

        String result = conditionConverter.convertConditions(conditions);
        assertTrue(result.contains("execution.getVariable('component_1759054787691_q2rxo7llp') != null"));
        assertTrue(result.contains("containsAny"));
    }

    @Test
    void testConvertConditions_DingTalkUserCondition() {
        // 测试钉钉用户条件
        Map<String, Object> condition = new HashMap<>();
        condition.put("type", "dingtalk_user");
        condition.put("label", "发起人");
        condition.put("value", "user123");

        List<List<Map<String, Object>>> conditions = Arrays.asList(
                Arrays.asList(condition)
        );

        String result = conditionConverter.convertConditions(conditions);
        assertTrue(result.contains("initiator == 'user123'"));
    }

    @Test
    void testConvertConditions_MultipleConditions() {
        // 测试多个条件（AND关系）
        Map<String, Object> condition1 = new HashMap<>();
        condition1.put("type", "inputNumber");
        condition1.put("key", "amount");
        condition1.put("label", "金额");
        condition1.put("value", 100);
        condition1.put("logic", "gt");

        Map<String, Object> condition2 = new HashMap<>();
        condition2.put("type", "select");
        condition2.put("key", "status");
        condition2.put("label", "状态");
        condition2.put("value", "active");
        condition2.put("multiple", false);
        condition2.put("logic", "eq");

        List<List<Map<String, Object>>> conditions = Arrays.asList(
                Arrays.asList(condition1, condition2)
        );

        String result = conditionConverter.convertConditions(conditions);
        assertTrue(result.contains("&&"));
        assertTrue(result.contains("execution.getVariable('amount') > 100"));
        assertTrue(result.contains("execution.getVariable('status') == 'active'"));
    }

    @Test
    void testConvertConditions_OrConditions() {
        // 测试OR条件
        Map<String, Object> condition1 = new HashMap<>();
        condition1.put("type", "inputNumber");
        condition1.put("key", "amount");
        condition1.put("label", "金额");
        condition1.put("value", 100);
        condition1.put("logic", "gt");

        Map<String, Object> condition2 = new HashMap<>();
        condition2.put("type", "select");
        condition2.put("key", "status");
        condition2.put("label", "状态");
        condition2.put("value", "active");
        condition2.put("multiple", false);
        condition2.put("logic", "eq");

        List<List<Map<String, Object>>> conditions = Arrays.asList(
                Arrays.asList(condition1),
                Arrays.asList(condition2)
        );

        String result = conditionConverter.convertConditions(conditions);
        assertTrue(result.contains("||"));
    }

    @Test
    void testConvertConditions_InvalidLogic() {
        // 测试无效的逻辑操作符
        Map<String, Object> condition = new HashMap<>();
        condition.put("type", "inputNumber");
        condition.put("key", "amount");
        condition.put("label", "金额");
        condition.put("value", 100);
        condition.put("logic", "invalid_logic");

        List<List<Map<String, Object>>> conditions = Arrays.asList(
                Arrays.asList(condition)
        );

        assertThrows(InvalidParamException.class, () -> {
            conditionConverter.convertConditions(conditions);
        });
    }

    @Test
    void testConvertConditions_InvalidType() {
        // 测试无效的条件类型
        Map<String, Object> condition = new HashMap<>();
        condition.put("type", "invalid_type");
        condition.put("key", "amount");
        condition.put("label", "金额");
        condition.put("value", 100);

        List<List<Map<String, Object>>> conditions = Arrays.asList(
                Arrays.asList(condition)
        );

        // 应该抛出异常
        assertThrows(InvalidParamException.class, () -> {
            conditionConverter.convertConditions(conditions);
        });
    }

    @Test
    void testConvertConditions_BetweenLogic() {
        // 测试介于条件
        Map<String, Object> condition = new HashMap<>();
        condition.put("type", "inputNumber");
        condition.put("key", "amount");
        condition.put("label", "金额");
        condition.put("value", Arrays.asList(100, 200));
        condition.put("logic", "between");

        List<List<Map<String, Object>>> conditions = Arrays.asList(
                Arrays.asList(condition)
        );

        String result = conditionConverter.convertConditions(conditions);
        assertTrue(result.contains("execution.getVariable('amount') >= 100"));
        assertTrue(result.contains("execution.getVariable('amount') <= 200"));
    }

    @Test
    void testConvertConditions_MultipleSelectCondition() {
        // 测试多选条件
        Map<String, Object> condition = new HashMap<>();
        condition.put("type", "select");
        condition.put("key", "tags");
        condition.put("label", "标签");
        condition.put("value", Arrays.asList("tag1", "tag2"));
        condition.put("multiple", true);
        condition.put("logic", "contains");

        List<List<Map<String, Object>>> conditions = Arrays.asList(
                Arrays.asList(condition)
        );

        String result = conditionConverter.convertConditions(conditions);
        assertTrue(result.contains("containsAny"));
        assertTrue(result.contains("'tag1'"));
        assertTrue(result.contains("'tag2'"));
    }

    @Test
    void testGetConditionDescription() {
        // 测试条件描述
        Map<String, Object> condition = new HashMap<>();
        condition.put("type", "inputNumber");
        condition.put("key", "amount");
        condition.put("label", "金额");
        condition.put("value", 100);
        condition.put("logic", "gt");

        List<List<Map<String, Object>>> conditions = Arrays.asList(
                Arrays.asList(condition)
        );

        String description = conditionConverter.getConditionDescription(conditions);
        assertTrue(description.contains("金额"));
    }
}