package com.wfms.util;

// This file is auto-generated, don't edit it. Thanks.

import cn.hutool.core.util.ObjectUtil;
import com.aliyun.tea.*;
import com.aliyun.teautil.*;
import com.aliyun.teautil.models.*;
import com.aliyun.dingtalkim_1_0.*;
import com.aliyun.dingtalkim_1_0.models.*;
import com.aliyun.teaopenapi.*;
import com.aliyun.teaopenapi.models.*;
import com.dingtalk.api.DefaultDingTalkClient;
import com.dingtalk.api.DingTalkClient;
import com.dingtalk.api.request.OapiGettokenRequest;
import com.dingtalk.api.response.OapiGettokenResponse;
import com.taobao.api.ApiException;
import com.wfms.constant.RedisGlobalConstant;

public class Sample {

    private static final String APP_KEY = "dingi3hgqaho3fvfpxbf";
    private static final String APP_SECRET = "cWTlpcbVk0wJxRdR6SWqbKhS8Fcb5YqWQCU9N4jpuBlWA3KWHM1aXi6WtCdLFMTa";

    /**
     * access_token的有效期为7200秒（2小时）
     * 不能频繁调用gettoken接口，否则会受到频率拦截。
     *
     * @return token
     * @throws ApiException
     */
    public static String getAccessToken() throws ApiException {
        DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/gettoken");
        OapiGettokenRequest request = new OapiGettokenRequest();
        request.setAppkey(APP_KEY);
        request.setAppsecret(APP_SECRET);
        request.setHttpMethod("GET");
        OapiGettokenResponse response = client.execute(request);
        return response.getAccessToken();
    }

    /**
     * 使用 Token 初始化账号Client
     *
     * @return Client
     * @throws Exception
     */
    public static com.aliyun.dingtalkim_1_0.Client createClient() throws Exception {
        Config config = new Config();
        config.protocol = "https";
        config.regionId = "central";
        return new com.aliyun.dingtalkim_1_0.Client(config);
    }

    private static String workTimeCardTemplateId = "568807e7-d5c4-400b-8935-29a642c2e437.schema";

    public static void main(String[] args_) throws Exception {
        java.util.List<String> args = java.util.Arrays.asList(args_);
        com.aliyun.dingtalkim_1_0.Client client = Sample.createClient();
        com.aliyun.dingtalkim_1_0.models.SendOTOInteractiveCardHeaders sendOTOInteractiveCardHeaders = new com.aliyun.dingtalkim_1_0.models.SendOTOInteractiveCardHeaders();
        sendOTOInteractiveCardHeaders.xAcsDingtalkAccessToken = "<your access token>";
        com.aliyun.dingtalkim_1_0.models.SendOTOInteractiveCardRequest.SendOTOInteractiveCardRequestCardOptions cardOptions = new com.aliyun.dingtalkim_1_0.models.SendOTOInteractiveCardRequest.SendOTOInteractiveCardRequestCardOptions()
                .setSupportForward(true);
        java.util.Map<String, String> atOpenIds = TeaConverter.buildMap(
                new TeaPair("key", "{123456:\"钉三多\"}")
        );
        java.util.Map<String, String> privateDataValueKeyCardParamMap = TeaConverter.buildMap(
                new TeaPair("key", "test")
        );

        com.aliyun.dingtalkim_1_0.models.PrivateDataValue privateDataValueKey = new com.aliyun.dingtalkim_1_0.models.PrivateDataValue()
                .setCardParamMap(privateDataValueKeyCardParamMap);
        java.util.Map<String, com.aliyun.dingtalkim_1_0.models.PrivateDataValue> privateData = TeaConverter.buildMap(
                new TeaPair("privateDataValueKey", privateDataValueKey)
        );
        java.util.Map<String, String> cardDataCardParamMap = TeaConverter.buildMap(
                new TeaPair("key", "test")
        );
        com.aliyun.dingtalkim_1_0.models.SendOTOInteractiveCardRequest.SendOTOInteractiveCardRequestCardData cardData = new com.aliyun.dingtalkim_1_0.models.SendOTOInteractiveCardRequest.SendOTOInteractiveCardRequestCardData()
                .setCardParamMap(cardDataCardParamMap);

        com.aliyun.dingtalkim_1_0.models.SendOTOInteractiveCardRequest sendOTOInteractiveCardRequest = new com.aliyun.dingtalkim_1_0.models.SendOTOInteractiveCardRequest()
                .setCardTemplateId("d842d15e-1cfb-****-****-b06448995d0a")
                .setOpenConversationId("cidvookR*******SNe3DM/iuSg5a4QY=")
                .setReceiverUserIdList(java.util.Arrays.asList(
                        "1001,01472825524039877041"
                ))
                .setOutTrackId("privateChat_20221118_1001")
                .setRobotCode("dingqgb*****iz3agi")
                .setCallbackRouteKey("test")
                .setCardData(cardData)
                .setPrivateData(privateData)
                .setUserIdType(1)
                .setAtOpenIds(atOpenIds)
                .setCardOptions(cardOptions)
                .setPullStrategy(false);
        try {
            client.sendOTOInteractiveCardWithOptions(sendOTOInteractiveCardRequest, sendOTOInteractiveCardHeaders, new com.aliyun.teautil.models.RuntimeOptions());
        } catch (TeaException err) {
            if (!com.aliyun.teautil.Common.empty(err.code) && !com.aliyun.teautil.Common.empty(err.message)) {
                // err 中含有 code 和 message 属性，可帮助开发定位问题
            }

        } catch (Exception _err) {
            TeaException err = new TeaException(_err.getMessage(), _err);
            if (!com.aliyun.teautil.Common.empty(err.code) && !com.aliyun.teautil.Common.empty(err.message)) {
                // err 中含有 code 和 message 属性，可帮助开发定位问题
            }

        }
    }
}
