package com.ht.cloud;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.forest.ragflow.client.ChatAssistantManagementClient;
import com.ht.cloud.forest.ragflow.model.ChatAssistantManagementRequest;
import com.ht.cloud.forest.ragflow.model.ChatAssistantManagementResponse;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@SpringBootTest(classes = OfficialManageApplication.class)
public class TestCreateRagAssistant {

    @Autowired
    private IRRagUserChatAssistantService ragUserChatAssistantService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private ChatAssistantManagementClient chatAssistantManagementClient;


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

    /**
     * 意一键删除所有远程助手
     */
    @Test
    public void testDeleteAllAssistants(){
        // 查出所有助手
        // 参数转换为Map
        Map<String, Object> queryParams = new HashMap<>();
        queryParams.put("page", 1);
        queryParams.put("page_size", 100000);
        CommonResponse<List<ChatAssistantManagementResponse.ListChatAssistantsResponseData>> listCommonResponse = ragUserChatAssistantService.listChatAssistants(queryParams);
        List<ChatAssistantManagementResponse.ListChatAssistantsResponseData> listCommonResponseInfoList = listCommonResponse.getInfo();
        if(CollectionUtil.isNotEmpty(listCommonResponseInfoList)){
            List<String> collectToDelete = listCommonResponseInfoList.stream().map(ChatAssistantManagementResponse.ListChatAssistantsResponseData::getId).collect(Collectors.toList());
            ChatAssistantManagementRequest.DeleteChatAssistantsRequest request = new ChatAssistantManagementRequest.DeleteChatAssistantsRequest();
            request.setIds(collectToDelete);
            ChatAssistantManagementResponse chatAssistantManagementResponse = chatAssistantManagementClient.deleteChatAssistants(request);
            System.out.println(chatAssistantManagementResponse);
        }
    }

    /**
     * 一键更新所有助手的模型
     */
    @Test
    public void testUpdateAllAssistantsModel(){
        CommonResponse<?> commonResponse = ragUserChatAssistantService.updateAllAssistantsModel();
        System.out.println(commonResponse);
    }
}
