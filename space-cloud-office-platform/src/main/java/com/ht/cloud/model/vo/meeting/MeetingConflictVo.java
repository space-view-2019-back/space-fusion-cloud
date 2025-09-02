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
 * 会议冲突VO
 * </p>
 *
 * @author Wh
 * @since 2025-03-25
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class MeetingConflictVo implements Serializable {


    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    private Long id;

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
     * 会议主题
     */
    private String subject;

    /**
     * 参会人id
     */
    private Long meetingJoinUserId;

    /**
     * 创建人id
     */
    private Long createUserId;

}
