package com.ht.cloud.model.vo.meeting;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.enums.MeetingRoomStatusEnum;
import com.ht.cloud.model.entity.BMeetingRoom;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeetingRoomDetailVo {

    /**
     * 会议室信息
     */
    private BMeetingRoom bMeetingRoom;

    /**
     * 会议室关联设备id列表
     */
    private List<Long> meetingRoomDeviceIds;

}
