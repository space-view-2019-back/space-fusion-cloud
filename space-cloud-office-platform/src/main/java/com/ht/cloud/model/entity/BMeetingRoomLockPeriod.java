package com.ht.cloud.model.entity;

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
 * 会议室时间段锁定表
 * </p>
 *
 * @author Wh
 * @since 2026-06-03
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_meeting_room_lock_period")
public class BMeetingRoomLockPeriod implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 会议室ID
     */
    private Long meetingRoomId;

    /**
     * 锁定开始时间
     */
    private LocalDateTime lockStartTime;

    /**
     * 锁定结束时间
     */
    private LocalDateTime lockEndTime;

    /**
     * 锁定原因
     */
    private String lockReason;

    /**
     * 创建人
     */
    private Long createUserId;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新人
     */
    private Long updateUserId;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 是否删除
     */
    private Boolean deleteFlag;
}
