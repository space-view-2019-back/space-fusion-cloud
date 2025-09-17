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
     * 表格配置（用于TABLE类型控件）
     * 包含表格的控件列表、联动配置等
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
     * 逻辑删除标记
     * false-正常, true-已删除
     */
    private Boolean deleted = false;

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
     * 表格列配置通过控件配置生成，不需要单独的列配置
     */
    @Data
    public static class TableConfigDTO {
        /**
         * 子表表名（由后端自动生成数据库表名）
         * 如: dyn_sub_12345678
         */
        private String tableName;

        /**
         * 子表标签/显示名称（用于前端显示和数据库表注释）
         * 如: 订单明细, 产品列表
         */
        @NotBlank(message = "子表标签不能为空")
        private String tableLabel;

        /**
         * 表格包含的控件列表
         * 这些控件将作为表格的列
         */
        private List<FormControlConfigDTO> controls;

        /**
         * 是否支持联动
         */
        private Boolean enableLinkage;

        /**
         * 联动配置
         */
        private List<TableLinkageConfigDTO> linkageConfigs;
    }


    /**
     * 表格联动配置DTO
     */
    @Data
    public static class TableLinkageConfigDTO {
        /**
         * 联动名称
         */
        private String linkageName;

        /**
         * 联动应用（如：OA审批、ERP系统等）
         */
        private String linkageApplication;

        /**
         * 联动条件描述（如：办公用品申请）
         */
        private String linkageCondition;

        /**
         * 源列名
         */
        private String sourceColumn;

        /**
         * 目标列名
         */
        private String targetColumn;

        /**
         * 联动类型（option_filter, value_change, data_sync等）
         */
        private String linkageType;

        /**
         * 触发条件配置
         */
        private List<LinkageTriggerConditionDTO> triggerConditions;

        /**
         * 联动动作配置
         */
        private List<LinkageActionDTO> linkageActions;

        /**
         * 是否启用子级数据联动
         */
        private Boolean enableSubDataLinkage;

        /**
         * 子级数据联动配置
         */
        private List<SubDataLinkageDTO> subDataLinkages;

        /**
         * 联动规则配置（保持向下兼容）
         */
        private Map<String, Object> linkageRules;

        /**
         * 是否启用
         */
        private Boolean enabled = true;

        /**
         * 优先级（数值越小优先级越高）
         */
        private Integer priority = 1;
    }

    /**
     * 联动触发条件DTO
     */
    @Data
    public static class LinkageTriggerConditionDTO {
        /**
         * 字段名称
         */
        private String fieldName;

        /**
         * 字段标签
         */
        private String fieldLabel;

        /**
         * 操作符（等于、不等于、包含等）
         */
        private String operator;

        /**
         * 条件值
         */
        private Object conditionValue;

        /**
         * 条件值类型（current_field_value, fixed_value, form_field等）
         */
        private String valueType;

        /**
         * 逻辑连接符（AND, OR）
         */
        private String logicOperator = "AND";
    }

    /**
     * 联动动作DTO
     */
    @Data
    public static class LinkageActionDTO {
        /**
         * 动作类型（filter_options, set_value, show_hide, enable_disable等）
         */
        private String actionType;

        /**
         * 目标字段
         */
        private String targetField;

        /**
         * 动作参数
         */
        private Map<String, Object> actionParams;

        /**
         * 动作描述
         */
        private String actionDescription;
    }

    /**
     * 子级数据联动DTO
     */
    @Data
    public static class SubDataLinkageDTO {
        /**
         * 子级字段名
         */
        private String subFieldName;

        /**
         * 子级字段标签
         */
        private String subFieldLabel;

        /**
         * 联动显示方式（显示值、隐藏、只读等）
         */
        private String displayMode;

        /**
         * 数据来源（API接口、固定数据等）
         */
        private String dataSource;

        /**
         * 数据源配置
         */
        private Map<String, Object> dataSourceConfig;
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