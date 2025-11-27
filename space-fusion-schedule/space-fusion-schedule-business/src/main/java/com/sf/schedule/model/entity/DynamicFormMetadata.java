package com.sf.schedule.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.sf.form.model.enums.FormStatusEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 动态表单元数据实体
 * 用于存储表单设计的元数据信息，包括表单名称、控件配置等
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("dynamic_form_metadata")
public class DynamicFormMetadata {

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 表单名称
     */
    @TableField("form_name")
    private String formName;

    /**
     * 表单配置JSON
     * 存储整个表单的控件配置信息
     */
    @TableField("form_config")
    private String formConfig;

    /**
     * 动态生成的主表名
     * 如：dyn_table_1, dyn_table_2 等
     */
    @TableField("main_table_name")
    private String mainTableName;

    /**
     * 子表名称列表（JSON数组格式）
     * 存储所有子表的名称，如：["dyn_sub_1", "dyn_sub_2"]
     */
    @TableField("sub_table_names")
    private String subTableNames;

    /**
     * 表单描述
     */
    @TableField("form_description")
    private String formDescription;

    /**
     * 表单状态
     * DRAFT-0-草稿, RELEASED-1-已启用, DISABLED-2-已禁用
     */
    @TableField("form_status")
    private FormStatusEnum formStatus;

    /**
     * 组id
     */
    @TableField("group_id")
    private Long groupId;

    /**
     * 创建人ID
     */
    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private Long createBy;

    /**
     * 创建时间
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新人ID
     */
    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    /**
     * 更新时间
     */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 删除标记
     * 0-正常, 1-已删除
     */
    @TableField("del_flag")
    @TableLogic
    private Integer delFlag;

    /**
     * 系统ID
     */
    @TableField("system_id")
    private Long systemId;

    /**
     * 发起权限配置json
     */
    @TableField("init_permission_info")
    private String initPermissionInfo;

    /**
     * 管理员权限配置json
     */
    @TableField("admin_permission_info")
    private String adminPermissionInfo;
} 