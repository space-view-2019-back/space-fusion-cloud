package com.sf.form.utils;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 钉钉条件转换器测试类
 * 测试各种条件类型的转换功能
 *
 * @author system
 * @since 2025-01-15
 */
@SpringBootTest
class DingTalkConditionConverterTest {

    private DingTalkConditionConverter converter;

    @BeforeEach
    void setUp() {
        converter = new DingTalkConditionConverter();
    }

    @Test
    void testConvertRangeCondition_Equal() {
        // 测试等于条件
        List<List<Map<String, Object>>> conditions = List.of(
            List.of(Map.of(
                "type", "dingtalk_actioner_range_condition",
                "paramKey", "NumberField_GBSF9O56AYG0",
                "paramLabel", "xxx",
                "boundEqual", "1",
                "key", "e"
            ))
        );

        String result = converter.convertConditions(conditions);
        assertEquals("${execution.getVariable('NumberField_GBSF9O56AYG0') == 1}", result);
    }

    @Test
    void testConvertRangeCondition_LessThanOrEqual() {
        // 测试小于等于条件
        List<List<Map<String, Object>>> conditions = List.of(
            List.of(Map.of(
                "type", "dingtalk_actioner_range_condition",
                "paramKey", "NumberField_GBSF9O56AYG0",
                "paramLabel", "xxx",
                "upperBoundEqual", "1",
                "key", "le"
            ))
        );

        String result = converter.convertConditions(conditions);
        assertEquals("${execution.getVariable('NumberField_GBSF9O56AYG0') <= 1}", result);
    }

    @Test
    void testConvertRangeCondition_Between() {
        // 测试介于条件
        List<List<Map<String, Object>>> conditions = List.of(
            List.of(Map.of(
                "type", "dingtalk_actioner_range_condition",
                "paramKey", "NumberField_GBSF9O56AYG0",
                "paramLabel", "xxx",
                "lowerBound", "1",
                "upperBound", "2",
                "key", "between"
            ))
        );

        String result = converter.convertConditions(conditions);
        assertEquals("${execution.getVariable('NumberField_GBSF9O56AYG0') >= 1 && execution.getVariable('NumberField_GBSF9O56AYG0') <= 2}", result);
    }

    @Test
    void testConvertTableCondition_Contain() {
        // 测试表格包含条件
        List<List<Map<String, Object>>> conditions = List.of(
            List.of(Map.of(
                "type", "dingtalk_table_condition",
                "paramKey", "DDSelectField_11ZAYL3HEWEO0",
                "parentFieldId", "TableField_GDTACLFSM1K0",
                "paramLabel", "表格123456.112233",
                "paramValue", Map.of(
                    "opType", "LISTCONTAIN",
                    "opValue", List.of("option_0")
                )
            ))
        );

        String result = converter.convertConditions(conditions);
        assertTrue(result.contains("execution.getVariable('DDSelectField_11ZAYL3HEWEO0') != null"));
        assertTrue(result.contains("containsAny"));
    }

    @Test
    void testConvertTableCondition_NotContain() {
        // 测试表格不包含条件
        List<List<Map<String, Object>>> conditions = List.of(
            List.of(Map.of(
                "type", "dingtalk_table_condition",
                "paramKey", "DDSelectField_11ZAYL3HEWEO0",
                "parentFieldId", "TableField_GDTACLFSM1K0",
                "paramLabel", "表格123456.112233",
                "paramValue", Map.of(
                    "opType", "LISTCONTAINNEQ",
                    "opValue", List.of("option_0")
                )
            ))
        );

        String result = converter.convertConditions(conditions);
        assertTrue(result.contains("execution.getVariable('DDSelectField_11ZAYL3HEWEO0') == null || !execution.getVariable('DDSelectField_11ZAYL3HEWEO0').containsAny"));
    }

    @Test
    void testConvertDeptCondition_User() {
        // 测试发起人用户条件
        List<List<Map<String, Object>>> conditions = List.of(
            List.of(Map.of(
                "type", "dingtalk_actioner_dept_condition",
                "paramKey", "dingtalk_origin_dept",
                "paramLabel", "发起人",
                "conds", List.of(Map.of(
                    "type", "user",
                    "value", "012366631420944375",
                    "attrs", Map.of(
                        "name", "王欢",
                        "avatar", ""
                    )
                ))
            ))
        );

        String result = converter.convertConditions(conditions);
        assertEquals("${initiator == '012366631420944375'}", result);
    }

    @Test
    void testConvertComplexConditions_AndOr() {
        // 测试复杂条件：两个条件组，每个条件组内有多个条件
        List<List<Map<String, Object>>> conditions = List.of(
            // 第一个条件组：xxx <= 1 且 表格不包含选项1
            List.of(
                Map.of(
                    "type", "dingtalk_actioner_range_condition",
                    "paramKey", "NumberField_GBSF9O56AYG0",
                    "paramLabel", "xxx",
                    "upperBoundEqual", "1",
                    "key", "le"
                ),
                Map.of(
                    "type", "dingtalk_table_condition",
                    "paramKey", "DDSelectField_11ZAYL3HEWEO0",
                    "parentFieldId", "TableField_GDTACLFSM1K0",
                    "paramLabel", "表格123456.112233",
                    "paramValue", Map.of(
                        "opType", "LISTCONTAINNEQ",
                        "opValue", List.of("option_0")
                    )
                )
            ),
            // 第二个条件组：xxx < 222 且 表格包含选项2 且 发起人是王欢
            List.of(
                Map.of(
                    "type", "dingtalk_actioner_range_condition",
                    "paramKey", "NumberField_GBSF9O56AYG0",
                    "paramLabel", "xxx",
                    "upperBound", "222",
                    "key", "lt"
                ),
                Map.of(
                    "type", "dingtalk_table_condition",
                    "paramKey", "DDSelectField_11ZAYL3HEWEO0",
                    "parentFieldId", "TableField_GDTACLFSM1K0",
                    "paramLabel", "表格123456.112233",
                    "paramValue", Map.of(
                        "opType", "LISTCONTAIN",
                        "opValue", List.of("option_1")
                    )
                ),
                Map.of(
                    "type", "dingtalk_actioner_dept_condition",
                    "paramKey", "dingtalk_origin_dept",
                    "paramLabel", "发起人",
                    "conds", List.of(Map.of(
                        "type", "user",
                        "value", "012366631420944375",
                        "attrs", Map.of(
                            "name", "王欢",
                            "avatar", ""
                        )
                    ))
                )
            )
        );

        String result = converter.convertConditions(conditions);
        
        // 验证结果包含OR连接的两个条件组
        assertTrue(result.contains("||"));
        assertTrue(result.contains("execution.getVariable('NumberField_GBSF9O56AYG0') <= 1"));
        assertTrue(result.contains("execution.getVariable('NumberField_GBSF9O56AYG0') < 222"));
        assertTrue(result.contains("initiator == '012366631420944375'"));
    }

    @Test
    void testConvertEmptyConditions() {
        // 测试空条件
        String result = converter.convertConditions(List.of());
        assertEquals("${true}", result);
    }

    @Test
    void testGetConditionDescription() {
        // 测试条件描述生成
        List<List<Map<String, Object>>> conditions = List.of(
            List.of(
                Map.of(
                    "type", "dingtalk_actioner_range_condition",
                    "paramLabel", "xxx"
                ),
                Map.of(
                    "type", "dingtalk_table_condition",
                    "paramLabel", "表格123456.112233"
                )
            )
        );

        String description = converter.getConditionDescription(conditions);
        assertTrue(description.contains("xxx"));
        assertTrue(description.contains("表格123456.112233"));
        assertTrue(description.contains("且"));
    }
}
