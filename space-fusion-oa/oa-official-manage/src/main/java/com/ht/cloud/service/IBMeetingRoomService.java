package com.ht.cloud.service;

import com.ht.cloud.model.dto.meeting.SaveMeetingRoomDTO;
import com.ht.cloud.model.entity.BMeetingRoom;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.core.model.bo.CommonResponse;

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
}
