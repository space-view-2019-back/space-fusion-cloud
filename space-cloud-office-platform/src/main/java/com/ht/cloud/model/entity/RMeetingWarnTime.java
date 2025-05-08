package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.ht.cloud.enums.MeetingWarnStatusEnum;
import com.ht.cloud.enums.MeetingWarnWayEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author chenpeihua
 * @since 2025-03-29
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("r_meeting_warn_time")
public class RMeetingWarnTime implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 会议id
     */
    private Long meetingId;

    /**
     * 提醒时间
     */
    private LocalDateTime warnTime;

    /**
     * 状态
     */
    private MeetingWarnStatusEnum status;

    /**
     * 提醒时机
     */
    private MeetingWarnWayEnum warnWay;
}
