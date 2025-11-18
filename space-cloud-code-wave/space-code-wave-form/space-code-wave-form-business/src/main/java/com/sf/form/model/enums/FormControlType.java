package com.sf.form.model.enums;

import com.alibaba.fastjson.JSONArray;
import com.sf.core.utils.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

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
    NUMBER("number", "数字输入框", "decimal"),

    /**
     * 单选框
     */
    RADIO("radio", "单选框", "varchar"),

    /**
     * 多选框
     */
    CHECKBOX("checkbox", "多选框", "text"),

    /**
     * 下拉框单选
     */
    DROPDOWN_SINGLE("dropdown_single", "下拉框单选", "varchar"),

    /**
     * 下拉框多选
     */
    DROPDOWN_MULTI("dropdown_multi", "下拉框多选", "text"),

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
     * 部门单选
     */
    DEPARTMENT("department", "部门单选", "varchar"),

    /**
     * 部门多选
     */
    DEPARTMENT_MULTI("department_multi", "部门多选", "text"),

    /**
     * 联系人单选
     */
    CONTACT_PERSON("contact_person", "联系人单选", "varchar"),

    /**
     * 联系人多选
     */
    CONTACT_PERSON_MULTI("contact_person_multi", "联系人多选", "text"),

    /**
     * 表格控件
     */
    TABLE("table", "表格控件", "text"),

    /**
     * 图片上传
     */
    IMAGE("image", "图片上传", "text"),

    /**
     * 附件上传
     */
    ATTACHMENT("attachment", "附件上传", "text"),

    /**
     * 标题
     */
    TITLE("title", "标题", "varchar"),

    /**
     * 自定义表格
     */
    CUSTOM_TABLE("custom_table", "自定义表格", "text"),
    ;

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

    /**
     * 类型数据转换给前端
     */
    public static Object objConvertToFront(FormControlType controlType, Object obj) {
        switch (controlType)
        {
            case CHECKBOX:
            case DROPDOWN_MULTI:
            case DATE_RANGE:
            case CONTACT_PERSON_MULTI:
            case IMAGE:
            case ATTACHMENT:
                if(Objects.nonNull(obj)){
                    try {
                        // 如果已经是List或JSONArray类型，直接返回
                        if (obj instanceof java.util.List || obj instanceof JSONArray) {
                            return obj;
                        }
                        // 先解析JSON对象
                        Object parsedObj = JSONArray.parse(obj.toString());
                        // 判断是否为JSONArray类型
                        if (parsedObj instanceof JSONArray) {
                            return parsedObj;
                        }
                    } catch (Exception e) {
                        // JSON解析失败，返回默认值
                        return obj;
                    }
                }
                return obj;
            case DATE:
                if (Objects.isNull(obj)) {
                    return null;
                }
                try {
                    // 如果已经是字符串格式的日期，直接返回
                    String objStr = obj.toString();
                    // 尝试解析为时间戳（可能是字符串类型的时间戳，如 "1762272000000"）
                    long timestamp = Long.parseLong(objStr);
                    // 将时间戳转换为格式化的日期字符串：yyyy-MM-dd HH:mm:ss
                    return DateUtil.formatByDefault(timestamp);
                } catch (NumberFormatException e) {
                    // 如果不是数字格式，可能是已经格式化的日期字符串，直接返回
                    return obj;
                } catch (Exception e) {
                    // 其他异常，返回原值
                    return obj;
                }
            default: return obj;
        }
    }
} 