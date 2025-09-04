package com.sf.form.model.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * 表单控件配置DTO
 * 用于接收前端传递的控件配置数据，限制数据格式
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Data
public class FormControlConfigDTO {

    /**
     * 控件类型
     * 如: single_text, multi_text, number, radio, checkbox, date, date_range等
     */
    @NotBlank(message = "控件类型不能为空")
    private String controlType;

    /**
     * 控件标签/显示名称
     */
    @NotBlank(message = "控件标签不能为空")
    private String label;

    /**
     * 字段名称（数据库字段名）
     */
    @NotBlank(message = "字段名称不能为空")
    private String fieldName;

    /**
     * 数据类型
     * 映射PostgreSQL数据类型，如: varchar, int4, timestamp, text等
     */
    @NotBlank(message = "数据类型不能为空")
    private String dataType;

    /**
     * 是否必填
     * true-必填, false-非必填
     */
    @NotNull(message = "是否必填不能为空")
    private Boolean required;

    /**
     * 是否显示
     * true-在列表查询中展示该字段, false-不展示
     */
    @NotNull(message = "是否显示不能为空")
    private Boolean visible;

    /**
     * 是否主表字段
     * true-属于主表, false-属于子表
     */
    @NotNull(message = "是否主表字段不能为空")
    private Boolean mainTableField;

    /**
     * 子表名称
     * 当mainTableField为false时，指定属于哪个子表
     */
    private String subTableName;

    /**
     * 字段长度
     * 用于varchar等需要长度限制的类型
     */
    private Integer fieldLength;

    /**
     * 默认值
     */
    private String defaultValue;

    /**
     * 占位符文本
     */
    private String placeholder;

    /**
     * 控件特有配置
     */
    private Map<String, Object> controlConfig;

    /**
     * 选项列表（用于radio、checkbox等）
     */
    private List<OptionDTO> options;

    /**
     * 日期格式配置（用于date类型）
     */
    private DateConfigDTO dateConfig;

    /**
     * 排序号
     */
    private Integer sortOrder;

    /**
     * 选项DTO
     */
    @Data
    public static class OptionDTO {
        /**
         * 选项值
         */
        @NotBlank(message = "选项值不能为空")
        private String value;

        /**
         * 选项标签
         */
        @NotBlank(message = "选项标签不能为空")
        private String label;

        /**
         * 是否默认选中
         */
        private Boolean defaultSelected;
    }

    /**
     * 日期配置DTO
     */
    @Data
    public static class DateConfigDTO {
        /**
         * 日期格式
         * 如: yyyy-MM-dd, yyyy-MM-dd HH:mm:ss
         */
        private String format;

        /**
         * 是否自动计算时长
         * 仅用于日期区间类型
         */
        private Boolean autoCalculateDuration;

        /**
         * 时长单位
         * 如: day, hour, minute
         */
        private String durationUnit;
    }
} 