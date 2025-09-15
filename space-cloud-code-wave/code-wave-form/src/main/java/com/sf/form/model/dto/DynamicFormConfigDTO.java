package com.sf.form.model.dto;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.form.model.enums.FormStatusEnum;
import jakarta.validation.constraints.NotNull;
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
     * 分组ID
     */
    @NotNull(message = "分组ID不能为空")
    private Long groupId;

    /**
     * 发起权限配置列表
     */
    @NotEmpty(message = "发起权限配置不能为空")
    @Valid
    private List<DynamicFormInitiatorPermissionsDTO> initiatorPermissionList;

    /**
     * 管理员权限配置列表
     */
    @NotEmpty(message = "管理员权限配置不能为空")
    @Valid
    private List<BDynamicFormAdminPermissionsDTO> adminPermissionList;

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
/*        @NotBlank(message = "关联字段不能为空")
        private String relationField;*/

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

    /**
     * 校验创建数据
     */
    public void validateCreate() {
        // 创建的数据不得有逻辑删除的数据
        if (this.controlConfigs.stream().anyMatch(FormControlConfigDTO::getDeleted)) {
            throw new InvalidParamException("创建数据不得有逻辑删除的数据");
        }
        if (this.subTableConfigs != null && this.subTableConfigs.stream().anyMatch(SubTableConfigDTO::getDeleted)) {
            throw new InvalidParamException("创建数据不得有逻辑删除的数据");
        }
        if(CollectionUtil.isNotEmpty(this.controlConfigs)){
            this.controlConfigs.forEach(formControlConfigDTO -> {
                Boolean mainTableField = formControlConfigDTO.getMainTableField();
                if(mainTableField != null && mainTableField){
                    if(formControlConfigDTO.getSubTableName() != null){
                        throw new InvalidParamException("主表字段不能设置子表名称");
                    }
                }
                if(mainTableField != null && !mainTableField){
                    if(StrUtil.isBlank(formControlConfigDTO.getSubTableName())){
                        throw new InvalidParamException("子表字段必须设置子表名称");
                    }
                }
            });
        }
    }
} 