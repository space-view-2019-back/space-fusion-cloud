package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.meeting.MeetingRoomUpdateSortDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingRoomDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingRoomDTO;
import com.ht.cloud.model.dto.process.QueryProcessDTO;
import com.ht.cloud.model.entity.BMeetingRoom;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BProcess;
import com.ht.cloud.model.vo.meeting.MeetingRoomVo;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;

import java.util.List;

/**
 * <p>
 * 会议室信息表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-03-25
 */
public interface IBMeetingRoomService extends IService<BMeetingRoom> {
    public CommonResponse<?> saveMeetingRoom(SaveMeetingRoomDTO saveMeetingRoomDTO, Long loginId);

    Page<MeetingRoomVo> listPage(@Valid QueryMeetingRoomDTO queryDto);

    void updateSort(List<MeetingRoomUpdateSortDTO> meetingRoomUpdateSortDTOList);
}
