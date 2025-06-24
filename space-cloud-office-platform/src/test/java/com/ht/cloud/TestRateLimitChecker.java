package com.ht.cloud;

import com.ht.cloud.service.IBMeetingService;
import com.sf.core.concurrent.rate.RateLimitChecker;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;

@Slf4j
@SpringBootTest(classes = OfficialManageApplication.class)
public class TestRateLimitChecker {

    @Autowired
    private RateLimitChecker rateLimitChecker;

    @Test
    public void test(){
        if(!rateLimitChecker.limitTimes("test", 1L,3L)){
            System.out.println("第一次........");
        }
        if(!rateLimitChecker.limitTimes("test", 1L,3L)){
            System.out.println("第二次........");
        }
    }
}
