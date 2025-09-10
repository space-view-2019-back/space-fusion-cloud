package com.sf.form.model.dto;

import com.sf.form.model.enums.FormStatusEnum;
import lombok.Data;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 动态表单配置DTO
 * 用于接收完整的表单设计配置，包含所有控件配置
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Data
public class DynamicFormConfigDTO {

    /**
     * 表单名称
     */
    @NotBlank(message = "表单名称不能为空")
    private String formName;

    /**
     * 表单描述
     */
    private String formDescription;

    /**
     * 表单状态
     * 0-草稿, 1-已发布, 2-已禁用
     */
    private FormStatusEnum formStatus;

    /**
     * 控件配置列表
     * 包含主表和子表的所有控件配置
     */
    @NotEmpty(message = "控件配置不能为空")
    @Valid
    private List<FormControlConfigDTO> controlConfigs;

    /**
     * 子表配置列表
     * 定义一对多关系的子表信息
     */
    private List<SubTableConfigDTO> subTableConfigs;

    /**
     * 子表配置DTO
     */
    @Data
    public static class SubTableConfigDTO {
        /**
         * 子表名称
         */
        @NotBlank(message = "子表名称不能为空")
        private String subTableName;

        /**
         * 子表显示名称
         */
        @NotBlank(message = "子表显示名称不能为空")
        private String subTableLabel;

        /**
         * 与主表的关联字段
         * 通常是主表的主键字段名
         */
        @NotBlank(message = "关联字段不能为空")
        private String relationField;

        /**
         * 子表排序号
         */
        private Integer sortOrder;

        /**
         * 逻辑删除标记
         * false-正常, true-已删除
         */
        private Boolean deleted = false;
    }
} 