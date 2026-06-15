package com.ht.cloud.model.vo.meeting;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 会议室时间段锁定VO
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
public class MeetingRoomLockPeriodVo {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 会议室ID
     */
    private Long meetingRoomId;

    /**
     * 会议室名称
     */
    private String meetingRoomName;

    /**
     * 锁定开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime lockStartTime;

    /**
     * 锁定结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime lockEndTime;

    /**
     * 锁定原因
     */
    private String lockReason;

    /**
     * 创建人ID
     */
    private Long createUserId;

    /**
     * 创建人姓名
     */
    private String createUserName;

    /**
     * 创建时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime createTime;
}