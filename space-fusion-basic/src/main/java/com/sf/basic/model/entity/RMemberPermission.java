package com.sf.basic.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.core.model.enums.ResourcePermissionTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-09-13
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("r_member_permission")
public class RMemberPermission implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户id，对应s_user表
     */
    private Long userId;

    /**
     * 项目组成员id，对应r_project_group_member表
     */
    private Long memberId;

    /**
     * 分配该项目组成员权限的成员id，对应r_project_group_member表
     */
    private Long assignedAt;

    /**
     * 卫星id，对应b_satellite表
     */
    private Long satelliteId;

    /**
     * 权限类型（1-菜单/按钮资源；2-所有参数；3-指定包；4-指定参数；5-所有指令；6-指定指令组；7-指定指令；8-协议配置分系统）
     */
    private ResourcePermissionTypeEnum type;

    /**
     * 关联id，根据type指向对应类型的表
     */
    private Long referenceId;

    /**
     * 关联内容，type类型为文本时的关联内容
     */
    private String referenceContent;
}
