package com.ht.cloud.model.dto.meeting;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.entity.BMeetingRoom;
import com.ht.cloud.model.vo.meeting.MeetingRoomVo;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class QueryMeetingRoomDTO extends Page<MeetingRoomVo> {

    /**
     * 会议室名称
     */
    private String meetingRoomName;

    /**
     * 设备id
     */
    private Long deviceId;

    /**
     * 会议室id集合
     */
    private List<Long> meetingRoomIdList;
}
