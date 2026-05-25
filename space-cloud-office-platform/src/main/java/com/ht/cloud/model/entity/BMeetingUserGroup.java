package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ht.cloud.enums.MeetingUserGroupViewTypeEnum;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2026-01-14
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_meeting_user_group")
public class BMeetingUserGroup implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;

    /**
     * 更新时间
     */
    private LocalDateTime updateAt;

    /**
     * 创建人ID
     */
    private Long createBy;

    /**
     * 更新人ID
     */
    private Long updateBy;

    /**
     * 群组名称
     */
    private String groupName;

    /**
     * 群组用户ids
     */
    private String groupUserIds;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 查看类型（1-个人，2-所有人）
     */
    private MeetingUserGroupViewTypeEnum viewType;
}
