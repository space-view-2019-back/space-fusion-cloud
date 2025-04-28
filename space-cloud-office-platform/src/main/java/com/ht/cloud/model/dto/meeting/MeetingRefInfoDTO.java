package com.ht.cloud.model.dto.meeting;

import com.ht.cloud.model.entity.BMeeting;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 会议流程RefInfoDTO
 */
@Data
@NoArgsConstructor
public class MeetingRefInfoDTO extends BMeeting {


    // 日历
    @Deprecated
    private String hostUserDingUnionId;

    @Deprecated
    private String createUserDingUnionId;

    @Deprecated
    private List<String> warnUserDingUnionIdList;

    private String meetingRoomName;

    private String meetingRoomLocation;


    // 卡片
    private Map<String, String> cardParamMap;

    /**
     * 参会人user_ids dingId
     */
    private List<String> meetingJoinUserDingIds;

    /**
     * 抄送人 dingId
     */
    private List<String> applyCopyUserDingIds;


}
