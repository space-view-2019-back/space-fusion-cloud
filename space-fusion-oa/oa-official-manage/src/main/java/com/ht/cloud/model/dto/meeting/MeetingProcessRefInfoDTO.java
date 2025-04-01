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
public class MeetingProcessRefInfoDTO {

    /**
     * 会议信息
     */
    private BMeeting meeting;

    private Map<String, String> cardParamMap;

    private String hostUserDingUnionId;

    private List<String> warnUserDingUnionIdList;

    private String meetingRoomLocation;


}
