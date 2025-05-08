package com.ht.cloud.model.vo.meeting;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.MeetingStatusEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 会议占用会议室VO
 * </p>
 *
 * @author Wh
 * @since 2025-03-25
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class MeetingRoomUseInfoVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    private Long id;

    /**
     * 会议主题
     */
    private String subject;

    /**
     * 会议开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime startTime;

    /**
     * 会议结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime endTime;


    /**
     * 会议发起人
     */
    private Long promoterUserId;

    /**
     * 会议室id
     */
    private Long meetingRoomId;

    /**
     * 协作人user_ids json
     */
    private String collaboratorUserIds;

    /**
     * 会议状态
     */
    private MeetingStatusEnum status;


}
