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
import java.util.List;

/**
 * <p>
 * 会议参会人冲突VO
 * </p>
 *
 * @author Wh
 * @since 2025-03-25
 */

@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class MeetingJoinUserConflictVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 参会人id
     */
    private Long meetingJoinUserId;

    /**
     * 参会人名称
     */
    private String meetingJoinUserName;

    /**
     * 会议参会人冲突明细VO List
     */
    private List<MeetingJoinUserConflictDetailVo> meetingJoinUserConflictDetailVoList;



}
