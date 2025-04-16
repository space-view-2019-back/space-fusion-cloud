package com.ht.cloud.model.vo.meeting;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.enums.MeetingRoomStatusEnum;
import com.ht.cloud.enums.MeetingStatusEnum;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.BMeetingRoom;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeetingDetailVo {

    /**
     * 会议信息
     */
    private BMeeting bMeeting;

    /**
     * 会议室信息
     */
    private BMeetingRoom bMeetingRoom;

}
