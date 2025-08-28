package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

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
@TableName("r_project_group_member")
public class RProjectGroupMember implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 项目组id，对应b_project_group表
     */
    private Long groupId;

    /**
     * 用户id，对应s_user表
     */
    private Long userId;

    /**
     * 项目组成员标签
     */
    private String tags;

    /**
     * 指定该用户是否可以创建项目组或邀请成员，true 表示可以，false 表示不可以
     */
    private Boolean canAssign;

    /**
     * 用户被邀请进项目组的时间
     */
    private LocalDateTime invitedAt;

    /**
     * 邀请该项目成员的用户id，对应s_user表
     */
    private Long invitedBy;
}
