package com.sf.form.model.dto;

import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.sf.form.model.enums.FormControlType;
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
     * 枚举值，如: SINGLE_TEXT, MULTI_TEXT, NUMBER等
     */
    @NotNull(message = "控件类型不能为空")
    private FormControlType controlType;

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
     * 数字精度配置（用于NUMBER类型）
     */
    private NumberConfigDTO numberConfig;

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
     * 表格配置（用于TABLE类型）
     */
    private TableConfigDTO tableConfig;

    /**
     * 文件配置（用于IMAGE、ATTACHMENT类型）
     */
    private FileConfigDTO fileConfig;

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
         * 是否显示时间
         */
        private Boolean showTime;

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

    /**
     * 数字配置DTO
     */
    @Data
    public static class NumberConfigDTO {
        /**
         * 整数位数（默认10）
         */
        private Integer integerDigits;

        /**
         * 小数位数（默认2）
         */
        private Integer decimalDigits;

        /**
         * 最小值
         */
        private Double minValue;

        /**
         * 最大值
         */
        private Double maxValue;

        /**
         * 步长
         */
        private Double step;
    }

    /**
     * 表格配置DTO
     */
    @Data
    public static class TableConfigDTO {
        /**
         * 表格列配置
         */
        private List<TableColumnConfigDTO> columns;

        /**
         * 是否支持联动
         */
        private Boolean enableLinkage;

        /**
         * 联动配置
         */
        private List<TableLinkageConfigDTO> linkageConfigs;

        /**
         * 最大行数
         */
        private Integer maxRows;

        /**
         * 最小行数
         */
        private Integer minRows;
    }

    /**
     * 表格列配置DTO
     */
    @Data
    public static class TableColumnConfigDTO {
        /**
         * 列名
         */
        private String columnName;

        /**
         * 列标签
         */
        private String columnLabel;

        /**
         * 列类型（text, number, select, date等）
         */
        private String columnType;

        /**
         * 是否必填
         */
        private Boolean required;

        /**
         * 列宽度
         */
        private Integer width;

        /**
         * 选项（用于select类型）
         */
        private List<OptionDTO> options;
    }

    /**
     * 表格联动配置DTO
     */
    @Data
    public static class TableLinkageConfigDTO {
        /**
         * 源列名
         */
        private String sourceColumn;

        /**
         * 目标列名
         */
        private String targetColumn;

        /**
         * 联动类型（value_change, option_filter等）
         */
        private String linkageType;

        /**
         * 联动规则配置
         */
        private Map<String, Object> linkageRules;
    }

    /**
     * 文件配置DTO
     */
    @Data
    public static class FileConfigDTO {
        /**
         * 允许的文件类型
         * 如: ["jpg", "png", "gif"] 或 ["pdf", "doc", "docx"]
         */
        private List<String> allowedFileTypes;

        /**
         * 最大文件大小（MB）
         */
        private Integer maxFileSize;

        /**
         * 最大文件数量
         */
        private Integer maxFileCount;

        /**
         * 是否支持预览
         */
        private Boolean enablePreview;

        /**
         * 上传路径
         */
        private String uploadPath;
    }
} 