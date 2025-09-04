package com.sf.form.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 表单控件类型枚举
 * 定义所有支持的控件类型
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Getter
@AllArgsConstructor
public enum FormControlType {

    /**
     * 单行输入框
     */
    SINGLE_TEXT("single_text", "单行输入框", "varchar"),

    /**
     * 多行输入框
     */
    MULTI_TEXT("multi_text", "多行输入框", "text"),

    /**
     * 数字输入框
     */
    NUMBER("number", "数字输入框", "int4"),

    /**
     * 单选框
     */
    RADIO("radio", "单选框", "varchar"),

    /**
     * 多选框
     */
    CHECKBOX("checkbox", "多选框", "text"),

    /**
     * 日期
     */
    DATE("date", "日期", "timestamp"),

    /**
     * 日期区间
     */
    DATE_RANGE("date_range", "日期区间", "text"),

    /**
     * 说明文字
     */
    DESCRIPTION("description", "说明文字", "text"),

    /**
     * 电话
     */
    PHONE("phone", "电话", "varchar"),

    /**
     * 开关时间
     */
    TIME_SWITCH("time_switch", "开关时间", "text"),

    /**
     * 负责人
     */
    RESPONSIBLE_PERSON("responsible_person", "负责人", "varchar"),

    /**
     * 部门
     */
    DEPARTMENT("department", "部门", "varchar"),

    /**
     * 联系人
     */
    CONTACT_PERSON("contact_person", "联系人", "varchar");

    /**
     * 控件类型代码
     */
    private final String code;

    /**
     * 控件类型名称
     */
    private final String name;

    /**
     * 对应的PostgreSQL数据类型
     */
    private final String pgDataType;

    /**
     * 根据代码获取枚举
     */
    public static FormControlType getByCode(String code) {
        for (FormControlType type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        return null;
    }
} 