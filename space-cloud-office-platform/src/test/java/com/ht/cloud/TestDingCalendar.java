package com.ht.cloud;

import com.ht.cloud.service.IBMeetingRoomService;
import com.ht.cloud.service.IBMeetingService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.DingDingUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = OfficialManageApplication.class)
public class TestDingCalendar {

    @Autowired
    private DingDingUtil dingDingUtil;

    @Autowired
    private IBMeetingService meetingService;

    @Autowired
    private IBMeetingRoomService meetingRoomService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Test
    public void testUpdate(){
/*        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        BMeeting bMeeting = meetingService.getById(1912442334924541954L);
        System.out.println(bMeeting.getWarnDingCalendarId());
        BMeetingRoom bMeetingRoom = meetingRoomService.getById(1910155144026226689L);
        MeetingRefInfoDTO meetingRefInfoDTO = meetingService.makeCardMsgData(bMeeting, bMeetingRoom, userBasicInfoVoMap);
        List<Integer> warnWayList = JacksonUtil.jsonToList(meetingRefInfoDTO.getWarnWays(), Integer.class);
        if(CollectionUtil.isNotEmpty(warnWayList)){
            List<Integer> meetingWarnTimeList = warnWayList.stream().map(warnWay -> Objects.requireNonNull(MeetingWarnWayEnum.getEnum(warnWay)).getValue().intValue()).collect(Collectors.toList());
            String updateCalendarsEventId = dingDingUtil.updateCalendarsEvents(meetingRefInfoDTO.getWarnDingCalendarId()
                    , meetingRefInfoDTO.getCreateUserDingUnionId()
                    , meetingRefInfoDTO.getWarnUserDingUnionIdList()
                    , meetingWarnTimeList
                    , meetingRefInfoDTO.getStartTime()
                    , meetingRefInfoDTO.getEndTime()
                    , meetingRefInfoDTO.getSubject()
                    , meetingRefInfoDTO.getTopic() + " " + meetingRefInfoDTO.getRemark() +"20250417"
                    , meetingRefInfoDTO.getMeetingRoomName() + "（" + meetingRefInfoDTO.getMeetingRoomLocation() + "123）");
            System.out.println(updateCalendarsEventId);
        }*/
    }
}
