package com.sf.process.model.dto;

import com.sf.core.exception.InvalidParamException;
import com.sf.process.model.enums.ProcessBusTypeEnum;
import lombok.Data;
import lombok.experimental.Accessors;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 流程审批提交DTO
 * 支持低代码表单的主表和子表数据提交
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class ProcessApprovalSubmitDTO {

    /**
     * 业务类型（必填）
     */
    @NotNull(message = "业务类型不能为空")
    private ProcessBusTypeEnum busType;

    /**
     * 关联业务ID（如表单ID，必填）
     */
    @NotNull(message = "关联业务ID不能为空")
    private Long refId;

    /**
     * 流程定义JSON（可选）
     * 包含审批流程的节点定义、审批人等信息
     * 注意：流程定义已经通过ProcessConvertController转换并存储在b_process_config中
     * 此字段保留用于向后兼容，实际启动流程时会根据refId查询流程配置
     */
    private String processDefinitionJson;

    /**
     * 主表数据（必填）
     * key: 字段名，value: 字段值
     */
    @NotEmpty(message = "主表数据不能为空")
    private Map<String, Object> mainTableData;

    /**
     * 子表数据（可选）
     * key: 子表名称，value: 子表数据列表
     * 每个子表数据是一个Map，key是字段名，value是字段值
     */
    private Map<String, List<Map<String, Object>>> subTableData;

    /**
     * 申请理由或备注（可选）
     */
    private String reason;

    /**
     * 紧急程度（可选）
     * 1-普通，2-紧急，3-非常紧急
     */
    private Integer urgencyLevel = 1;

    /**
     * 抄送人员ID列表（可选）
     */
    private List<Long> ccUserIds;

    /**
     * 自定义扩展参数（可选）
     * 用于存储业务特定的扩展信息
     */
    private Map<String, Object> extParams;

    /**
     * 是否草稿模式（可选，默认false）
     * true: 仅保存数据不启动流程
     * false: 保存数据并立即启动流程
     */
    private Boolean isDraft = false;

    /**
     * 定时启动时间（可选）
     * 如果设置了该时间，流程会在指定时间自动启动
     * 格式：yyyy-MM-dd HH:mm:ss
     */
    private String scheduledStartTime;

    /**
     * 当前用户ID
     * 用于记录当前用户ID，用于记录审批记录
     */
    private Long currentUserId;

    // ==================== 低代码表单定义部分 ====================
    
    /**
     * 主表字段定义（必填）
     * 用于前端回显时显示字段名称和类型信息
     * 从低代码表单设计器中获取的表结构定义
     */
    private List<FormFieldDefinition> mainTableFieldDefinitions;

    /**
     * 子表配置定义（可选）
     * 包含子表信息和各子表的字段定义
     * key: 子表名称，value: 子表字段定义列表
     */
    private Map<String, SubTableDefinition> subTableDefinitions;

    /**
     * 表单字段定义DTO
     * 包含字段的基本信息和显示配置
     */
    @Data
    public static class FormFieldDefinition {
        /**
         * 字段名称（数据库字段名）
         */
        @NotEmpty(message = "字段名称不能为空")
        private String fieldName;

        /**
         * 字段显示标签
         */
        @NotEmpty(message = "字段显示标签不能为空")
        private String fieldLabel;

        /**
         * 字段类型
         * 如：SINGLE_TEXT, MULTI_TEXT, NUMBER, DATE, SELECT等
         */
        @NotEmpty(message = "字段类型不能为空")
        private String fieldType;

        /**
         * 是否必填
         */
        private Boolean required = false;

        /**
         * 是否显示
         */
        private Boolean visible = true;

        /**
         * 字段长度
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
         * 选项列表（用于下拉框、单选框等）
         */
        private List<FieldOption> options;

        /**
         * 字段特殊配置（JSON格式）
         * 用于存储控件特有的配置信息
         */
        private Map<String, Object> fieldConfig;

        /**
         * 排序号
         */
        private Integer sortOrder;
    }

    /**
     * 字段选项DTO
     */
    @Data
    public static class FieldOption {
        /**
         * 选项值
         */
        private String value;

        /**
         * 选项标签
         */
        private String label;

        /**
         * 是否默认选中
         */
        private Boolean defaultSelected = false;
    }

    /**
     * 子表定义DTO
     */
    @Data
    public static class SubTableDefinition {
        /**
         * 子表名称
         */
        @NotEmpty(message = "子表名称不能为空")
        private String subTableName;

        /**
         * 子表显示标签
         */
        @NotEmpty(message = "子表显示标签不能为空")
        private String subTableLabel;

        /**
         * 与主表的关联字段
         */
        @NotEmpty(message = "关联字段不能为空")
        private String relationField;

        /**
         * 子表字段定义列表
         */
        @NotEmpty(message = "子表字段定义不能为空")
        private List<FormFieldDefinition> fieldDefinitions;

        /**
         * 子表排序号
         */
        private Integer sortOrder;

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
     * 校验
     */
    public void valid() {
        if(Objects.isNull(this.currentUserId)){
            throw new InvalidParamException("当前用户ID不能为空");
        }
        if(ProcessBusTypeEnum.LOW_CODE_BUSINESS.equals(this.busType)){
            // mainTableData和mainTableFieldDefinitions必须不能为空
            if(this.mainTableData == null || this.mainTableData.isEmpty()){
                throw new InvalidParamException("表单设计器关联流程，主表数据不能为空");
            }
            if(this.mainTableFieldDefinitions == null || this.mainTableFieldDefinitions.isEmpty()){
                throw new InvalidParamException("表单设计器关联流程，主表字段定义不能为空");
            }
        }
    }
} 