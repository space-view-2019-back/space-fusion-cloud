package com.sf.basic.model.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-10-12
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("r_team_member")
public class RTeamMember implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 项目组id，对应b_team表
     */
    private Long teamId;

    /**
     * 用户id，对应s_user表
     */
    private Long userId;

    /**
     * 项目组成员标签
     */
    private String tags;

    /**
     * 用户被邀请进项目组的时间
     */
    private LocalDateTime invitedAt;

    /**
     * 邀请该项目成员的用户id，对应s_user表
     */
    private Long invitedBy;

    /**
     * 分组ID
     */
    private Long groupId;

    /**
     * 是否为领导
     */
    private boolean leader;

    /**
     * 层级（缓存）
     */
    private Integer level = 1;

    public RTeamMember(Long teamId, Long userId, Long invitedBy, Long groupId) {
        this.id = IdUtil.getSnowflakeNextId();
        this.teamId = teamId;
        this.userId = userId;
        this.invitedBy = invitedBy;
        this.groupId = groupId;
        this.invitedAt = LocalDateTime.now();
    }
}
