package com.sf.basic.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 钉钉角色表
 * </p>
 *
 * @author Wh
 * @since 2025-09-16
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("d_role")
public class DRole implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-雪花算法
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 钉钉角色ID
     */
    private String dingRoleId;

    /**
     * 角色名称
     */
    private String roleName;

    /**
     * 钉钉角色组ID
     */
    private String dingGroupId;

    /**
     * 角色组名称
     */
    private String groupName;

    /**
     * 是否必邀角色
     */
    private Boolean isNecessary;

    /**
     * 可见的用户列表（JSON格式存储）
     */
    private String visibleUsers;

    /**
     * 可见的部门列表（JSON格式存储）
     */
    private String visibleDepts;

    /**
     * 预警的用户列表（JSON格式存储）
     */
    private String warningUsers;

    /**
     * 预警的部门列表（JSON格式存储）
     */
    private String warningDepts;

    /**
     * 角色描述
     */
    private String description;

    /**
     * 角色状态 0-禁用 1-启用
     */
    private Integer status;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 同步时间
     */
    private LocalDateTime syncTime;

    /**
     * 创建人
     */
    private Long createdBy;

    /**
     * 更新人
     */
    private Long updatedBy;

    /**
     * 角色组ID，关联d_role_group表
     */
    private Long roleGroupId;
}
