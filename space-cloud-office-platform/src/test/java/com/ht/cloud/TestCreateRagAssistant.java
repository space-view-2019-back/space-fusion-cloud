package com.ht.cloud;

import com.ht.cloud.model.entity.RRagUserChatAssistant;
import com.ht.cloud.service.IBMeetingService;
import com.ht.cloud.service.IRRagUserChatAssistantService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Map;

@Slf4j
@SpringBootTest(classes = OfficialManageApplication.class)
public class TestCreateRagAssistant {

    @Autowired
    private IRRagUserChatAssistantService ragUserChatAssistantService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Test
    public void test(){
        // 查出所有用户
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        // 遍历拿出所有用户vo，并且组装成RRagUserChatAssistant
        userBasicInfoVoMap.forEach((k, v) -> {
            CommonResponse<?> chatAssistant = ragUserChatAssistantService.createChatAssistant(v.getNickname()+"的聊天助手", new ArrayList<>(), k);
        });
    }

    @Test
    public void testOne(){
        CommonResponse<?> chatAssistant = ragUserChatAssistantService.createChatAssistant("吕广强"+"的1测试测试聊天助手", new ArrayList<>(), 1555462090354814979L);
    }
}
