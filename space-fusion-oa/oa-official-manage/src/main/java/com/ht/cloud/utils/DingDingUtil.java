package com.ht.cloud.utils;


import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.aliyun.dingtalkcontact_1_0.models.GetUserHeaders;
import com.aliyun.dingtalkcontact_1_0.models.GetUserResponseBody;
import com.aliyun.dingtalkim_1_0.models.*;
import com.aliyun.dingtalkoauth2_1_0.models.GetUserTokenRequest;
import com.aliyun.dingtalkoauth2_1_0.models.GetUserTokenResponse;
import com.aliyun.tea.TeaException;
import com.aliyun.teaopenapi.models.Config;
import com.aliyun.teautil.models.RuntimeOptions;
import com.dingtalk.api.DefaultDingTalkClient;
import com.dingtalk.api.DingTalkClient;
import com.dingtalk.api.request.OapiGettokenRequest;
import com.dingtalk.api.request.OapiImChatScencegroupInteractivecardCallbackRegisterRequest;
import com.dingtalk.api.response.OapiGettokenResponse;
import com.dingtalk.api.response.OapiImChatScencegroupInteractivecardCallbackRegisterResponse;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.ht.cloud.model.dto.ding.DingPullCardUserDTO;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.taobao.api.ApiException;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.web.ServerProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Getter
@Component
public class DingDingUtil {

    private static final String APP_KEY = "dingdvybe7yf9crstz7c";
    private static final String APP_SECRET = "p1EMToxBpDQ8u5DgDQKa1uvOPDQ9vnQZZsA9D9PS6ztxvdLXEl0vSrmF11vFVvHx";


    @Autowired
    private ServerProperties serverProperties;


    /* 用于调用 @Autowired注入的参数 */
    public static DingDingUtil dingUtil;
    public static String DING_DING_TOKEN = "DING_DING_TOKEN";

    @PostConstruct
    public void init() {
        dingUtil = this;
    }

    public static Cache<String, String> authTokenCache = Caffeine.newBuilder().expireAfterWrite(Duration.ofHours(1)).build();

    /**
     * access_token的有效期为7200秒（2小时）
     * 不能频繁调用gettoken接口，否则会受到频率拦截。
     *
     * @return token
     * @throws ApiException
     */
    private String getAccessToken() throws ApiException {
        String cacheToken = authTokenCache.getIfPresent(DING_DING_TOKEN);
        if (StrUtil.isEmpty(cacheToken)) {
            DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/gettoken");
            OapiGettokenRequest request = new OapiGettokenRequest();
            request.setAppkey(APP_KEY);
            request.setAppsecret(APP_SECRET);
            request.setHttpMethod("GET");
            OapiGettokenResponse response = client.execute(request);
            cacheToken = response.getAccessToken();
            authTokenCache.put(DING_DING_TOKEN, cacheToken);
        }
        return cacheToken;
    }


    public com.aliyun.dingtalkim_1_0.Client createKimClient() throws Exception {
        Config config = new Config();
        config.protocol = "https";
        config.regionId = "central";
        return new com.aliyun.dingtalkim_1_0.Client(config);
    }


    /**
     * 发送钉钉卡片通知
     *
     * @param cardParamMap       卡片参数
     * @param receiverUserIdList 接收用户
     * @param cardTemplateId
     * @throws ApiException
     */
    public void sendCardMessage(Map<String, String> cardParamMap, List<String> receiverUserIdList, String cardTemplateId) {
            CollectionUtil.split(receiverUserIdList,20).forEach(list -> {
                try {
                com.aliyun.dingtalkim_1_0.Client client = createKimClient();
                SendInteractiveCardHeaders sendInteractiveCardHeaders = new SendInteractiveCardHeaders();
                sendInteractiveCardHeaders.xAcsDingtalkAccessToken = getAccessToken();
                SendInteractiveCardRequest.SendInteractiveCardRequestCardData cardData = new SendInteractiveCardRequest.SendInteractiveCardRequestCardData();
                cardData.setCardParamMap(cardParamMap);
                Map<String, String> cardOptionsMap = new HashMap<>();
                cardOptionsMap.put("updateCardDataByKey", "true");
                cardOptionsMap.put("supportForward", "true");
                SendInteractiveCardRequest sendInteractiveCardRequest = new SendInteractiveCardRequest()
                        .setCardTemplateId(cardTemplateId)
                        .setReceiverUserIdList(receiverUserIdList)
                        .setConversationType(0)
                        .setCallbackRouteKey("")
                        .setCardData(cardData)
                        .setCardOptions(SendInteractiveCardRequest.SendInteractiveCardRequestCardOptions.build(cardOptionsMap))
                        .setOutTrackId(IdUtil.getSnowflakeNextIdStr())
                        // .setOutTrackId(cardParamMap.get("outId"))
                        ;
                client.sendInteractiveCardWithOptions(sendInteractiveCardRequest, sendInteractiveCardHeaders, new RuntimeOptions());
                } catch (Exception err) {
                    err.printStackTrace();
                }
            });
    }

    public void sendPullCardMessage(Map<String, Object> cardParamMap, DingPullCardUserDTO pullCardUserDTO
            , String callbackUrl, String cardTemplateId) {
        try {
            log.info("cardParamsMap#{}  callbackUrl#{} ", cardParamMap,callbackUrl);
            com.aliyun.dingtalkim_1_0.Client client = dingUtil.createKimClient();
            SendRobotInteractiveCardHeaders sendRobotInteractiveCardHeaders = new SendRobotInteractiveCardHeaders();
            sendRobotInteractiveCardHeaders.xAcsDingtalkAccessToken = getAccessToken();
            com.aliyun.dingtalkim_1_0.models.SendRobotInteractiveCardRequest sendRobotInteractiveCardRequest = new com.aliyun.dingtalkim_1_0.models.SendRobotInteractiveCardRequest()
                    .setSingleChatReceiver(pullCardUserDTO.toJson())
                    .setCardData(JacksonUtil.toJsonString(cardParamMap))
                    .setCardBizId(cardParamMap.get("outId").toString())
                    .setCardTemplateId(cardTemplateId)
                    .setCallbackUrl(callbackUrl)
                    .setRobotCode("dingdvybe7yf9crstz7c")
                    .setPullStrategy(true);
            client.sendRobotInteractiveCardWithOptions(sendRobotInteractiveCardRequest, sendRobotInteractiveCardHeaders, new com.aliyun.teautil.models.RuntimeOptions());
        } catch (Exception _err) {
            _err.printStackTrace();

        }
    }


    public void callbackUrl() {
        try {

            DingDingUtil dingUtil = new DingDingUtil();
            DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/im/chat/scencegroup/interactivecard/callback/register");
            OapiImChatScencegroupInteractivecardCallbackRegisterRequest req = new OapiImChatScencegroupInteractivecardCallbackRegisterRequest();
            req.setCallbackRouteKey("PROCESS_STATUS_ROUTE");
            req.setCallbackUrl("http://10.67.206.150:32101/oa-official-manage/process/auth");
            req.setCallbackUrl("https://16ee-120-229-36-131.ngrok-free.app/oa-official-manage/process/auth");
            req.setForceUpdate(true);
            //{"errcode":0,"errmsg":"ok","result":{"callbackUrl":"https:\/\/16ee-120-229-36-131.ngrok-free.app\/oa-official-manage\/process\/auth"},"success":true,"request_id":"16kn7nlglpvni"}
            OapiImChatScencegroupInteractivecardCallbackRegisterResponse rsp = client.execute(req, dingUtil.getAccessToken());
            System.out.println(rsp.getBody());
        } catch (ApiException e) {
            e.printStackTrace();
        }
    }


    public static void main(String[] args_) throws Exception {
        DingDingUtil dingUtil = new DingDingUtil();
        com.aliyun.dingtalkim_1_0.Client client = dingUtil.createKimClient();
        SendRobotInteractiveCardHeaders sendRobotInteractiveCardHeaders = new SendRobotInteractiveCardHeaders();
        sendRobotInteractiveCardHeaders.xAcsDingtalkAccessToken = dingUtil.getAccessToken();
        com.aliyun.dingtalkim_1_0.models.SendRobotInteractiveCardRequest sendRobotInteractiveCardRequest = new com.aliyun.dingtalkim_1_0.models.SendRobotInteractiveCardRequest()
                .setSingleChatReceiver("{\"userId\":\"012366631420944375\"}")
                .setCardData("{\"reqUrl\":\"dingtalk://dingtalkclient/page/link?pc_slide=true&url=http%3A%2F%2F10.67.206.152%3A3000%2F%23%2Fphone%2FdocumentManage\",\"statusDesc\":\"\",\"fileCount\":\"1111\",\"urgency\":\"紧急\",\"urgencyColor\":\"red\",\"createBy\":\"王欢\",\"createAt\":\"2024-02-05 10:28:14\",\"title\":\"关于制定下发《深圳东方红员工业务职务体系实施细则》的通知\",\"status\":\"已通过\",\"statusImage\":\"https://common-assets.obs.cn-south-1.myhuaweicloud.com/space-fusion/oa/image/COMPLETED.png\"}")
                .setCardBizId("18967620863041699851")
                .setCardTemplateId("0593ec76-77f0-4b79-8517-1fed1d2ab0f1.schema")
                .setCallbackUrl("https://16ee-120-229-36-131.ngrok-free.app/oa-official-manage/process/auth")
                .setRobotCode("dingdvybe7yf9crstz7c")
                .setPullStrategy(true);
        try {
            client.sendRobotInteractiveCardWithOptions(sendRobotInteractiveCardRequest, sendRobotInteractiveCardHeaders, new com.aliyun.teautil.models.RuntimeOptions());
        } catch (Exception _err) {
            _err.printStackTrace();

        }
    }


}