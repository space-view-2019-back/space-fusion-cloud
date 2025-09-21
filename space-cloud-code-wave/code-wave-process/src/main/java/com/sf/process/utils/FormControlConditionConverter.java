package com.sf.process.utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;

/**
 * 表单控件条件转换器
 * 支持code-wave-form表单设计器的各种控件类型
 *
 * @author system  
 * @since 2025-01-15
 */
@Slf4j
@Component
public class FormControlConditionConverter {

    /**
     * 表单控件类型枚举
     */
    public enum FormControlType {
        // 基础控件
        TEXT("TextField", "文本框"),
        TEXTAREA("TextAreaField", "多行文本"),
        NUMBER("NumberField", "数字"),
        
        // 选择控件
        SELECT("DDSelectField", "单选框"),
        MULTI_SELECT("MultiSelectField", "多选框"),
        RADIO("RadioField", "单选按钮"),
        CHECKBOX("CheckboxField", "复选框"),
        
        // 日期时间
        DATE("DateField", "日期"),
        DATETIME("DateTimeField", "日期时间"),
        TIME("TimeField", "时间"),
        
        // 组织架构
        USER("UserField", "人员选择"),
        DEPARTMENT("DepartmentField", "部门选择"),
        
        // 特殊控件
        FILE("FileField", "文件上传"),
        IMAGE("ImageField", "图片上传"),
        RICH_TEXT("RichTextField", "富文本"),
        
        // 子表
        SUB_TABLE("SubTableField", "子表");
        
        private final String code;
        private final String name;
        
        FormControlType(String code, String name) {
            this.code = code;
            this.name = name;
        }
        
        public String getCode() { return code; }
        public String getName() { return name; }
        
        public static FormControlType fromCode(String code) {
            for (FormControlType type : values()) {
                if (type.code.equals(code)) {
                    return type;
                }
            }
            return TEXT; // 默认文本框
        }
    }

    /**
     * 将表单控件配置转换为钉钉条件JSON
     *
     * @param controlId 控件ID
     * @param controlType 控件类型
     * @param controlLabel 控件标签
     * @param conditionValue 条件值
     * @return 钉钉条件JSON
     */
    public Map<String, Object> convertFormControlToCondition(
            String controlId, 
            String controlType,
            String controlLabel,
            Object conditionValue) {
        
        FormControlType type = FormControlType.fromCode(controlType);
        
        return switch (type) {
            case SELECT, RADIO -> buildSingleSelectCondition(controlId, controlLabel, conditionValue);
            case MULTI_SELECT, CHECKBOX -> buildMultiSelectCondition(controlId, controlLabel, conditionValue);
            case USER -> buildUserCondition(controlId, controlLabel, conditionValue);
            case DEPARTMENT -> buildDepartmentCondition(controlId, controlLabel, conditionValue);
            case DATE, DATETIME, TIME -> buildDateCondition(controlId, controlLabel, conditionValue);
            case NUMBER -> buildNumberCondition(controlId, controlLabel, conditionValue);
            case SUB_TABLE -> buildSubTableCondition(controlId, controlLabel, conditionValue);
            default -> buildTextCondition(controlId, controlLabel, conditionValue);
        };
    }

    /**
     * 构建单选条件
     */
    private Map<String, Object> buildSingleSelectCondition(String controlId, String label, Object value) {
        return Map.of(
            "type", "dingtalk_actioner_value_condition",
            "paramKey", controlId,
            "paramLabel", label,
            "paramValues", List.of(value.toString()),
            "isEmpty", false,
            "valid", "valid"
        );
    }

    /**
     * 构建多选条件
     */
    private Map<String, Object> buildMultiSelectCondition(String controlId, String label, Object value) {
        @SuppressWarnings("unchecked")
        List<String> values = value instanceof List ? (List<String>) value : List.of(value.toString());
        
        return Map.of(
            "type", "dingtalk_actioner_value_condition",
            "paramKey", controlId,
            "paramLabel", label,
            "paramValues", values,
            "isEmpty", false,
            "valid", "valid"
        );
    }

    /**
     * 构建用户条件
     */
    private Map<String, Object> buildUserCondition(String controlId, String label, Object value) {
        return Map.of(
            "type", "dingtalk_actioner_dept_condition",
            "paramKey", controlId,
            "paramLabel", label,
            "conds", List.of(Map.of(
                "type", "user",
                "value", value.toString(),
                "attrs", Map.of("name", "")
            )),
            "isEmpty", false
        );
    }

    /**
     * 构建部门条件
     */
    private Map<String, Object> buildDepartmentCondition(String controlId, String label, Object value) {
        return Map.of(
            "type", "dingtalk_actioner_dept_component_condition",
            "paramKey", controlId,
            "paramLabel", label,
            "conds", List.of(Map.of(
                "type", "dept",
                "value", value.toString(),
                "attrs", Map.of("name", "")
            )),
            "isEmpty", false
        );
    }

    /**
     * 构建日期条件
     */
    private Map<String, Object> buildDateCondition(String controlId, String label, Object value) {
        return Map.of(
            "type", "dingtalk_actioner_value_condition",
            "paramKey", controlId,
            "paramLabel", label,
            "paramValue", value.toString(),
            "isEmpty", false,
            "valid", "valid",
            "bizAlias", "date_range"
        );
    }

    /**
     * 构建数字条件
     */
    private Map<String, Object> buildNumberCondition(String controlId, String label, Object value) {
        return Map.of(
            "type", "dingtalk_actioner_value_condition",
            "paramKey", controlId,
            "paramLabel", label,
            "paramValue", value.toString(),
            "isEmpty", false,
            "valid", "valid",
            "bizAlias", "number_compare"
        );
    }

    /**
     * 构建子表条件
     */
    private Map<String, Object> buildSubTableCondition(String controlId, String label, Object value) {
        // 子表条件可能需要特殊处理，比如子表中某个字段的值
        return Map.of(
            "type", "dingtalk_actioner_value_condition",
            "paramKey", controlId,
            "paramLabel", label + "(子表)",
            "paramValue", value.toString(),
            "isEmpty", false,
            "valid", "valid",
            "bizAlias", "sub_table"
        );
    }

    /**
     * 构建文本条件
     */
    private Map<String, Object> buildTextCondition(String controlId, String label, Object value) {
        return Map.of(
            "type", "dingtalk_actioner_value_condition",
            "paramKey", controlId,
            "paramLabel", label,
            "paramValue", value.toString(),
            "isEmpty", false,
            "valid", "valid"
        );
    }

    /**
     * 批量转换表单条件
     * 
     * @param formConditions 表单条件配置列表
     * @return 钉钉条件JSON数组
     */
    public List<List<Map<String, Object>>> convertFormConditions(List<Map<String, Object>> formConditions) {
        return List.of(
            formConditions.stream()
                .map(condition -> convertFormControlToCondition(
                    (String) condition.get("controlId"),
                    (String) condition.get("controlType"),
                    (String) condition.get("controlLabel"),
                    condition.get("conditionValue")
                ))
                .toList()
        );
    }
} 