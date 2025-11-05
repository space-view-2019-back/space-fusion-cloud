package com.sf.form.model.dto;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.sf.core.exception.InvalidParamException;
import com.sf.form.model.enums.FormControlType;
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
     * 表格类型控件(tableConfig不为空)表示子表
     */
    @NotEmpty(message = "控件配置不能为空")
    @Valid
    private List<FormControlConfigDTO> controlConfigs;

    /**
     * 分组ID
     */
    @JsonSerialize(using = ToStringSerializer.class)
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
     * 系统id
     */
    @NotNull(message = "系统ID不能为空")
    private Long systemId;


    /**
     * 校验创建数据
     */
    public void validateCreate() {
        // 创建的数据不得有逻辑删除的数据
        if (this.controlConfigs.stream().anyMatch(FormControlConfigDTO::getDeleted)) {
            throw new InvalidParamException("创建数据不得有逻辑删除的数据");
        }
        
        // 校验控件配置
        if(CollectionUtil.isNotEmpty(this.controlConfigs)){
            this.controlConfigs.forEach(formControlConfigDTO -> {
                // 校验表格类型控件的配置
                if(FormControlType.TABLE.equals(formControlConfigDTO.getControlType())){
                    if(formControlConfigDTO.getTableConfig() == null){
                        throw new InvalidParamException("表格类型控件必须配置表格配置");
                    }
                    
                    // 子表表名由后端自动生成，不需要验证
                    
                    // 校验子表标签不能为空
                    if(StrUtil.isBlank(formControlConfigDTO.getTableConfig().getTableLabel())){
                        throw new InvalidParamException("表格类型控件的子表标签不能为空");
                    }
                    
                    // 校验表格控件列表不能为空
                    if(CollectionUtil.isEmpty(formControlConfigDTO.getTableConfig().getControls())){
                        throw new InvalidParamException("表格类型控件的控件列表不能为空");
                    }

                    // 表格控件中不能再套表格控件
                    formControlConfigDTO.getTableConfig().getControls().forEach(control -> {
                        if(FormControlType.TABLE.equals(control.getControlType())){
                            throw new InvalidParamException("表格类型控件中不能再套表格控件");
                        }
                    });
                }
            });
        }
    }

    /**
     * 校验更新数据
     */
    public void validateUpdate() {
        // 校验控件配置
        if(CollectionUtil.isNotEmpty(this.controlConfigs)){
            this.controlConfigs.forEach(formControlConfigDTO -> {
                // 校验表格类型控件的配置
                if(FormControlType.TABLE.equals(formControlConfigDTO.getControlType())){
                    if(formControlConfigDTO.getTableConfig() == null){
                        throw new InvalidParamException("表格类型控件必须配置表格配置");
                    }

                    // 子表表名由后端自动生成，不需要验证

                    // 校验子表标签不能为空
                    if(StrUtil.isBlank(formControlConfigDTO.getTableConfig().getTableLabel())){
                        throw new InvalidParamException("表格类型控件的子表标签不能为空");
                    }

                    // 校验表格控件列表不能为空
                    if(CollectionUtil.isEmpty(formControlConfigDTO.getTableConfig().getControls())){
                        throw new InvalidParamException("表格类型控件的控件列表不能为空");
                    }

                    // 表格控件中不能再套表格控件
                    formControlConfigDTO.getTableConfig().getControls().forEach(control -> {
                        if(FormControlType.TABLE.equals(control.getControlType())){
                            throw new InvalidParamException("表格类型控件中不能再套表格控件");
                        }
                    });
                }
            });
        }
    }
} 