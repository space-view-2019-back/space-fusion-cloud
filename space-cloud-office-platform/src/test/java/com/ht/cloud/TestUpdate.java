package com.ht.cloud;

import com.ht.cloud.service.IBMeetingService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@Slf4j
@SpringBootTest(classes = OfficialManageApplication.class)
public class TestUpdate {

    @Autowired
    private IBMeetingService meetingService;

    @Test
    public void test(){
        System.out.printf("11111111111111");
/*        BMeeting bMeeting = new BMeeting();
        bMeeting.setId(123456L);
        bMeeting.setTopic("ABC112233");
        boolean success = meetingService.lambdaUpdate().eq(BMeeting::getId, bMeeting.getId())
                .notIn(BMeeting::getStatus, Arrays.asList(MeetingStatusEnum.CANCEL, MeetingStatusEnum.REJECT))
                .update(bMeeting);
        log.info(success+"");*/
    }
}
