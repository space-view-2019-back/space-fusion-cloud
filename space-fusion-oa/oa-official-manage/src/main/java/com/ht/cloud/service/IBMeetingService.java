package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.MeetingSendCardTypeEnum;
import com.ht.cloud.model.dto.meeting.MeetingCalendarUserInfoDTO;
import com.ht.cloud.model.dto.meeting.MeetingRefInfoDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingExportToSendDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingJoinUserConflictDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingRoomUseDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingDTO;
import com.ht.cloud.model.dto.meeting.SaveMeetingDraftDTO;
import com.ht.cloud.model.dto.meeting.StartMeetingProcessDTO;
import com.ht.cloud.model.entity.BMeeting;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BMeetingRoom;
import com.ht.cloud.model.entity.BProcess;
import com.ht.cloud.model.vo.meeting.MeetingExportToSendVo;
import com.ht.cloud.model.vo.meeting.MeetingJoinUserConflictVo;
import com.ht.cloud.model.vo.meeting.MeetingPageVo;
import com.ht.cloud.model.vo.meeting.MeetingRoomUseInfoVo;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 会议表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-03-25
 */
public interface IBMeetingService extends IService<BMeeting> {

    CommonResponse<?> saveDraft(SaveMeetingDraftDTO saveMeetingDraftDTO, Long loginId);

    CommonResponse<?> saveMeeting(SaveMeetingDTO saveMeetingDTO, Long loginId);

    CommonResponse<?> startMeetingProcess(StartMeetingProcessDTO startMeetingProcessDTO, Long loginId);

    CommonResponse<?> cancelMeeting(Long id, Long loginId, boolean isNeedCancelMeeting);

    /**
     * 流程撤销，然后撤销会议
     * @param process 流程
     */
    void cancelMeetingFromProcess(BProcess process, boolean isNeedCancelMeetingData);

    /**
     * 定时任务提醒快开始的会议
     * @param process
     * @param title
     */
    void sendWarnMeetingCard(BProcess process, String title);

    Page<MeetingPageVo> listPage(QueryMeetingDTO queryDto);

    MeetingRefInfoDTO makeCardMsgData(BMeeting bMeeting, BMeetingRoom bMeetingRoom, Map<Long, UserBasicInfoVo> userBasicInfoVoMap);

    /**
     * 发送卡片消息
     * @param meetingRefInfoDTO
     */
    void sendCardMsg(BProcess process, MeetingRefInfoDTO meetingRefInfoDTO, MeetingSendCardTypeEnum sendCardTypeEnum);

    /**
     * 处理会议拒绝
     * @param meetingId
     */
    void processMeetingReject(Long meetingId);

    List<MeetingExportToSendVo> listToExportSend(QueryMeetingExportToSendDTO queryDto);

    /**
     * 参会人参会同时间冲突检测
     * @param queryDto
     * @return
     */
    CommonResponse<List<MeetingJoinUserConflictVo>> joinUserConflict(QueryMeetingJoinUserConflictDTO queryDto);

    List<MeetingRoomUseInfoVo> listMeetingRoomUseInfo(QueryMeetingRoomUseDTO queryDto);

    List<String> makeUserIdToDingUnionId(List<Long> userIdList, Map<Long, UserBasicInfoVo> userBasicInfoVoMap);

    String makeUserIdToDingUnionId(Long userId, Map<Long, UserBasicInfoVo> userBasicInfoVoMap);

    MeetingCalendarUserInfoDTO makeMeetingCalendarUserInfoDTO(MeetingRefInfoDTO meetingRefInfoDTO, Map<Long, UserBasicInfoVo> basicInfoVoMap);
}
