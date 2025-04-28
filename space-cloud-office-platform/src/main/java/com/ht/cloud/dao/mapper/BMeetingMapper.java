package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.meeting.QueryMeetingDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingExportToSendDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingJoinUserConflictDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingRoomDTO;
import com.ht.cloud.model.entity.BMeeting;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.RProcessNode;
import com.ht.cloud.model.vo.meeting.MeetingConflictVo;
import com.ht.cloud.model.vo.meeting.MeetingExportToSendVo;
import com.ht.cloud.model.vo.meeting.MeetingPageVo;
import com.ht.cloud.model.vo.meeting.MeetingRoomVo;

import java.util.List;

/**
 * <p>
 * 会议表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-03-25
 */
public interface BMeetingMapper extends BaseMapper<BMeeting> {
    Page<MeetingPageVo> listPage(QueryMeetingDTO queryDto);


    List<MeetingExportToSendVo> listToExportSend(QueryMeetingExportToSendDTO queryDto);

    List<MeetingConflictVo> joinUserConflict(QueryMeetingJoinUserConflictDTO queryDto);

    List<RProcessNode> findMeetingEndNoConfirmNodeList();
}
