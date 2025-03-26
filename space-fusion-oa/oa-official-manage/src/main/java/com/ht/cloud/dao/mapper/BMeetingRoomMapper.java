package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.meeting.QueryMeetingRoomDTO;
import com.ht.cloud.model.dto.process.QueryProcessDTO;
import com.ht.cloud.model.entity.BMeetingRoom;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BProcess;
import com.ht.cloud.model.vo.meeting.MeetingRoomVo;

/**
 * <p>
 * 会议室信息表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-03-25
 */
public interface BMeetingRoomMapper extends BaseMapper<BMeetingRoom> {
    Page<MeetingRoomVo> listPage(QueryMeetingRoomDTO queryDto);
}
