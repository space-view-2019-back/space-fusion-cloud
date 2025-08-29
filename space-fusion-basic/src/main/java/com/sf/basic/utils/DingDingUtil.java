package com.sf.basic.utils;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.net.URLEncodeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.aliyun.dingtalkcontact_1_0.models.GetUserHeaders;
import com.aliyun.dingtalkcontact_1_0.models.GetUserResponseBody;
import com.aliyun.dingtalkim_1_0.models.*;
import com.aliyun.dingtalkoauth2_1_0.models.GetUserTokenRequest;
import com.aliyun.dingtalkoauth2_1_0.models.GetUserTokenResponse;
import com.aliyun.dingtalktodo_1_0.models.CreateTodoTaskRequest;
import com.aliyun.tea.TeaException;
import com.aliyun.teaopenapi.models.Config;
import com.aliyun.teautil.models.RuntimeOptions;
import com.dingtalk.api.DefaultDingTalkClient;
import com.dingtalk.api.DingTalkClient;
import com.dingtalk.api.request.*;
import com.dingtalk.api.response.*;
import com.dingtalk.api.response.OapiV2UserGetResponse.UserGetResponse;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.sf.basic.model.entity.BDingCardConfig;
import com.sf.basic.model.entity.BSystem;
import com.sf.basic.model.vo.user.UserDingInfoVo;
import com.sf.basic.service.IDSysDictService;
import com.sf.core.constant.SfCoreDictGlobalConstant;
import com.sf.core.model.bo.ding.CustomCardDataDTO;
import com.sf.core.model.bo.ding.DingCardConfigBO;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.bo.ding.DingCreateTodoTaskBO;
import com.sf.core.model.bo.ding.DingCreateTodoTaskContentBO;
import com.sf.core.model.enums.DingCardRedirectEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.StrUtil;
import com.taobao.api.ApiException;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.*;

@Slf4j
@Getter
@Component
public class DingDingUtil {

    private static final String APP_KEY = "dingdvybe7yf9crstz7c";
    private static final String APP_SECRET = "p1EMToxBpDQ8u5DgDQKa1uvOPDQ9vnQZZsA9D9PS6ztxvdLXEl0vSrmF11vFVvHx";

    /* 用于调用 @Autowired注入的参数 */
    public static DingDingUtil dingUtil;
    public static String DING_DING_TOKEN = "DING_DING_TOKEN";
    public static Cache<String, String> authTokenCache = Caffeine.newBuilder().expireAfterWrite(Duration.ofHours(1)).build();

    @Autowired
    private cn.hutool.extra.spring.SpringUtil springUtil;

    private static com.aliyun.dingtalkoauth2_1_0.Client authClient() throws Exception {
        Config config = new Config();
        config.protocol = "https";
        config.regionId = "central";
        return new com.aliyun.dingtalkoauth2_1_0.Client(config);
    }

    private static com.aliyun.dingtalkcontact_1_0.Client contactClient() throws Exception {
        Config config = new Config();
        config.protocol = "https";
        config.regionId = "central";
        return new com.aliyun.dingtalkcontact_1_0.Client(config);
    }

    public static void mainx(String[] args) throws Exception {

        DingDingUtil dingDingUtil = new DingDingUtil();

        dingDingUtil.getDingUserInfo("13632608221");

//
//        dingDingUtil.getDeptUserList(912342267L);
//        Map<String, String> cardParamMap = new HashMap<>();
//        List<String> receiverUserIdList = List.of("012366631420944375");
//        String cardTemplateId = "0d24dd31-4668-4503-a01d-565be94b605b.schema";
//
//
//
//        List<CustomCardDataDTO> cardDataDTOS = new ArrayList<>();
//        cardDataDTOS.add(CustomCardDataDTO.makeDTO("会议主题","meeting_theme"));
//        if(cardParamMap.containsKey("cancel_user")){
//            cardDataDTOS.add(CustomCardDataDTO.makeDTO("取消人","cancel_user"));
//        }
//        cardDataDTOS.add(CustomCardDataDTO.makeColorDTO("会议日期","meeting_date","#279bd8"));
//        cardDataDTOS.add(CustomCardDataDTO.makeDTO("会议时间","meeting_date_range"));
//        cardDataDTOS.add(CustomCardDataDTO.makeDTO("会议室","meeting_room"));
//        cardDataDTOS.add(CustomCardDataDTO.makeDTO("会议室位置","meeting_location"));
//
//
//        cardParamMap.put("system","测试通知23");
//        cardParamMap.put("status_image","https://common-assets.obs.cn-south-1.myhuaweicloud.com/space-fusion/oa/image/COMPLETED1.png");
//        cardParamMap.put("status","已通过3991");
//
//        cardParamMap.put("out_id","136326082201");
//
////        dingDingUtil.sendCardMessage(cardParamMap,Map.of("data_list",cardDataDTOS),receiverUserIdList, cardTemplateId);
//        dingDingUtil.updateCardMessage(Long.valueOf(cardParamMap.get("out_id")),Map.of("status_image",cardParamMap.get("status_image"),"status",cardParamMap.get("status"),"system",cardParamMap.get("system")));
    }

    @PostConstruct
    public void init() {
        dingUtil = this;
    }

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

    public List<OapiV2DepartmentListsubResponse.DeptBaseResponse> departmentListSub() throws ApiException {
        DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/v2/department/listsub");
        OapiV2DepartmentListsubRequest req = new OapiV2DepartmentListsubRequest();
        req.setDeptId(1L);
        req.setLanguage("zh_CN");
        OapiV2DepartmentListsubResponse rsp = client.execute(req, getAccessToken());
        return rsp.getResult();
    }

    public List<OapiV2UserListResponse.ListUserResponse> getDeptUserList(Long deptId) throws ApiException {
        DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/v2/user/list");
        OapiV2UserListRequest req = new OapiV2UserListRequest();
        req.setDeptId(deptId);
        req.setCursor(0L);
        req.setSize(100L);
        req.setOrderField("modify_desc");
        req.setLanguage("zh_CN");
        OapiV2UserListResponse rsp = client.execute(req, getAccessToken());
        return rsp.getResult().getList();
    }

    public UserDingInfoVo getDingUserInfo(String mobile) {
        try {
            String accessToken = getAccessToken(), userId = getUserId(mobile);
            UserDingInfoVo userDingInfoVo = new UserDingInfoVo(userId);
            DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/v2/user/get");
            OapiV2UserGetRequest req = new OapiV2UserGetRequest();
            req.setUserid(userId);
            OapiV2UserGetResponse rsp = client.execute(req, accessToken);
            UserGetResponse userGet = rsp.getResult();
            if (ObjectUtil.isNotEmpty(userGet)) {
                userDingInfoVo.setAvatar(userGet.getAvatar());
                userDingInfoVo.setUserInfo(userGet.getDeptIdList().get(0), userGet.getTitle(), userGet.getName());
                return userDingInfoVo;
            }
        } catch (Exception e) {
        }
        return null;
    }

    public OapiV2DepartmentGetResponse.DeptGetResponse getDeptInfo(Long deptId) throws ApiException {
        DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/v2/department/get");
        OapiV2DepartmentGetRequest req = new OapiV2DepartmentGetRequest();
        req.setDeptId(deptId);
        OapiV2DepartmentGetResponse rsp = client.execute(req, getAccessToken());
        return rsp.getResult();
    }

    public String getUserId(String mobile) throws ApiException {
        String accessToken = getAccessToken();
        DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/v2/user/getbymobile");
        OapiV2UserGetbymobileRequest req = new OapiV2UserGetbymobileRequest();
        req.setMobile(mobile);
        OapiV2UserGetbymobileResponse rsp = client.execute(req, accessToken);
        return rsp.getResult().getUserid();
    }

    public List<Long> departmentListSubLevel(Long subDeptId) throws ApiException {
        DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/v2/department/listsubid");
        OapiV2DepartmentListsubidRequest req = new OapiV2DepartmentListsubidRequest();
        req.setDeptId(subDeptId);
        OapiV2DepartmentListsubidResponse rsp = client.execute(req, getAccessToken());
        return rsp.getResult().getDeptIdList();
    }

    public String getDingLoginUrl() {
        return "https://login.dingtalk.com/oauth2/challenge.htm?redirect_uri=" + SpringUtil.getBean(IDSysDictService.class)
                .getValue(SfCoreDictGlobalConstant.DING_REDIRECT_URL) + "&response_type=code&client_id=" + APP_KEY + "&scope=openid&prompt=consent&state=";
    }

    public GetUserResponseBody getUserInfo(String authCode) throws Exception {
        com.aliyun.dingtalkoauth2_1_0.Client authClient = authClient();
        GetUserTokenRequest getUserTokenRequest = new GetUserTokenRequest()
                // 应用基础信息-应用信息的AppKey,请务必替换为开发的应用AppKey
                .setClientId(APP_KEY)
                // 应用基础信息-应用信息的AppSecret，,请务必替换为开发的应用AppSecret
                .setClientSecret(APP_SECRET)
                .setCode(authCode)
                .setGrantType("authorization_code");
        GetUserTokenResponse getUserTokenResponse = authClient.getUserToken(getUserTokenRequest);
        // 获取用户个人token
        String accessToken = getUserTokenResponse.getBody().getAccessToken();
        com.aliyun.dingtalkcontact_1_0.Client contactClient = contactClient();
        GetUserHeaders getUserHeaders = new GetUserHeaders();
        getUserHeaders.xAcsDingtalkAccessToken = accessToken;
        // 获取用户个人信息，如需获取当前授权人的信息，unionId参数必须传me
        return contactClient.getUserWithOptions("me", getUserHeaders, new RuntimeOptions()).getBody();
    }

    /**
     * 返回钉钉ID
     *
     * @param authCode 授权码
     * @return
     */
    public String snsCodeAuth(String authCode) {
        try {
            DingDingUtil dingDingUtil = new DingDingUtil();
            DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/v2/user/getuserinfo");
            OapiV2UserGetuserinfoRequest req = new OapiV2UserGetuserinfoRequest();
            req.setCode(authCode);
            OapiV2UserGetuserinfoResponse rsp = client.execute(req, dingDingUtil.getAccessToken());
            return rsp.getResult().getUserid();
        } catch (Exception e) {
            log.error("sns 认证失败 {}", authCode);
        }
        return null;
    }


    /**
     * 发送钉钉卡片通知
     */
    public void sendCardMessage(DingCardNotifyBO dingCardNotifyBO, BDingCardConfig cardConfigBO) {
        Map<DingCardRedirectEnum, String> redirectMap = JacksonUtil.jsonToMap(cardConfigBO.getRedirectUrlCfg(), DingCardRedirectEnum.class, String.class);
        String hostUrl = ServiceUtil.instance.getSysDictService().getValue("PROJECT_ACCESS_ADDRESS") + redirectMap.get(dingCardNotifyBO.getRedirect());
        Map<String, String> cardInfoMap = new HashMap<>(dingCardNotifyBO.getCardInfoMap());

        //流程强制使用抽屉打开
        if (cardConfigBO.getOpenConsole() && !DingCardRedirectEnum.PROCESS_APPLY.equals(dingCardNotifyBO.getRedirect()) ) {
            cardInfoMap.put("req_url",
                    String.format("dingtalk://dingtalkclient/action/openapp?corpid=ding04fe3fbe9375715235c2f4657eb6378f&container_type=work_platform&app_id=a9dccc34-2cad-4c78-a503-4a6581aa3d43&redirect_type=emit_params&redirect_url=%s",
                            URLEncodeUtil.encode(String.format("%s/%s/%s", hostUrl
                                    , ServiceUtil.instance.getSystemService().lambdaQuery().eq(BSystem::getSysCode, dingCardNotifyBO.getSystemCode().getCode()).one().getId(), dingCardNotifyBO.getDataId())))
            );
        } else {
            cardInfoMap.put("req_url",
                    String.format("dingtalk://dingtalkclient/page/link?pc_slide=true&url=%s",
                            URLEncodeUtil.encode(String.format("%s/%s", hostUrl
                                    , dingCardNotifyBO.getDataId())))
            );
        }
        log.info("req_url ===>>> {}", cardInfoMap.get("req_url"));
        Map<Long, UserBasicInfoVo> basicInfoVoMap = ServiceUtil.instance.getUserService().basicInfoMap(List.of());
        List<String> receiverUserIdList = dingCardNotifyBO.getReceiverUserIds().stream().map(item -> basicInfoVoMap.get(item).getDingId()).toList();
        sendCardMessage(cardInfoMap, dingCardNotifyBO.getCardJsonParamsMap(), receiverUserIdList, cardConfigBO.getTemplateNo());
    }

    public void sendCardMessage(Map<String, String> cardParamMap, Map<String, Object> cardJsonMap, List<String> receiverUserIdList, String cardTemplateId) {
        if (CollectionUtil.isNotEmpty(cardJsonMap)) {
            cardParamMap.put("sys_full_json_obj", JacksonUtil.toJsonString(cardJsonMap));
        }
        CollectionUtil.split(receiverUserIdList, 20).forEach(list -> {
            try {
                com.aliyun.dingtalkim_1_0.Client client = createKimClient();
                SendInteractiveCardHeaders sendInteractiveCardHeaders = new SendInteractiveCardHeaders();
                sendInteractiveCardHeaders.xAcsDingtalkAccessToken = getAccessToken();
                SendInteractiveCardRequest.SendInteractiveCardRequestCardData cardData = new SendInteractiveCardRequest.SendInteractiveCardRequestCardData();
                cardData.setCardParamMap(cardParamMap);
                Map<String, Object> cardOptionsMap = new HashMap<>();
                cardOptionsMap.put("updateCardDataByKey", "true");
                cardOptionsMap.put("supportForward", Boolean.TRUE);
                SendInteractiveCardRequest sendInteractiveCardRequest = new SendInteractiveCardRequest()
                        .setCardTemplateId(cardTemplateId)
                        .setReceiverUserIdList(list)
                        .setConversationType(0)
                        .setCallbackRouteKey("")
                        .setCardData(cardData)
                        .setCardOptions(SendInteractiveCardRequest.SendInteractiveCardRequestCardOptions.build(cardOptionsMap))
                        .setOutTrackId(cardParamMap.getOrDefault("out_id", IdUtil.getSnowflakeNextIdStr()));
                client.sendInteractiveCardWithOptions(sendInteractiveCardRequest, sendInteractiveCardHeaders, new RuntimeOptions());
            } catch (Exception err) {
                err.printStackTrace();
            }
        });
    }

    public void updateCardMessage(Long outTrackId, Map<String, String> updateCardParamMap) {
        try {
            com.aliyun.dingtalkim_1_0.Client client = createKimClient();
            UpdateInteractiveCardHeaders updateInteractiveCardHeaders = new UpdateInteractiveCardHeaders();
            updateInteractiveCardHeaders.xAcsDingtalkAccessToken = getAccessToken();

            UpdateInteractiveCardRequest.UpdateInteractiveCardRequestCardOptions cardOptions = new UpdateInteractiveCardRequest.UpdateInteractiveCardRequestCardOptions()
                    .setUpdateCardDataByKey(true)
                    .setUpdatePrivateDataByKey(false);

            UpdateInteractiveCardRequest.UpdateInteractiveCardRequestCardData cardData = new UpdateInteractiveCardRequest.UpdateInteractiveCardRequestCardData()
                    .setCardParamMap(updateCardParamMap);
            UpdateInteractiveCardRequest updateInteractiveCardRequest = new UpdateInteractiveCardRequest()
                    .setOutTrackId(String.valueOf(outTrackId))
                    .setCardData(cardData)
                    .setUserIdType(1)
                    .setCardOptions(cardOptions);
            try {
                client.updateInteractiveCardWithOptions(updateInteractiveCardRequest, updateInteractiveCardHeaders, new RuntimeOptions());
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
        } catch (Exception e) {

        }
    }

    public com.aliyun.dingtalkim_1_0.Client createKimClient() throws Exception {
        Config config = new Config();
        config.protocol = "https";
        config.regionId = "central";
        return new com.aliyun.dingtalkim_1_0.Client(config);
    }

    public static com.aliyun.dingtalktodo_1_0.Client createClient() throws Exception {
        com.aliyun.teaopenapi.models.Config config = new com.aliyun.teaopenapi.models.Config();
        config.protocol = "https";
        config.regionId = "central";
        return new com.aliyun.dingtalktodo_1_0.Client(config);
    }

    /**
     * 创建代办
     * @throws Exception
     */
    public static void createTodoTask(DingCreateTodoTaskBO todoTaskBO) throws Exception {
        DingDingUtil dingDingUtil = new DingDingUtil();
        com.aliyun.dingtalktodo_1_0.Client client = dingDingUtil.createClient();

        com.aliyun.dingtalktodo_1_0.models.CreateTodoTaskHeaders createPersonalTodoTaskHeaders = new com.aliyun.dingtalktodo_1_0.models.CreateTodoTaskHeaders();
        createPersonalTodoTaskHeaders.xAcsDingtalkAccessToken = dingDingUtil.getAccessToken();
        com.aliyun.dingtalktodo_1_0.models.CreateTodoTaskRequest.CreateTodoTaskRequestNotifyConfigs notifyConfigs = new com.aliyun.dingtalktodo_1_0.models.CreateTodoTaskRequest.CreateTodoTaskRequestNotifyConfigs()
                .setDingNotify("1");

        List<CreateTodoTaskRequest.CreateTodoTaskRequestContentFieldList> contentFieldList = new ArrayList<>();

        List<DingCreateTodoTaskContentBO> contentList = todoTaskBO.getContentList();
        if(CollectionUtil.isNotEmpty(contentList)){
            // contentListMap转换成contentFieldList
            contentList.forEach(content -> {
                CreateTodoTaskRequest.CreateTodoTaskRequestContentFieldList contentFieldListItem = new CreateTodoTaskRequest.CreateTodoTaskRequestContentFieldList()
                        .setFieldKey(content.getKey())
                        .setFieldValue(content.getValue());
                contentFieldList.add(contentFieldListItem);
            });
        }

        CreateTodoTaskRequest.CreateTodoTaskRequestDetailUrl detailUrl = new CreateTodoTaskRequest.CreateTodoTaskRequestDetailUrl()
                .setAppUrl(todoTaskBO.getAppUrl())
                .setPcUrl(todoTaskBO.getPcUrl());
        CreateTodoTaskRequest createTodoTaskRequest = new CreateTodoTaskRequest()
//                .setOperatorId("iPiS9PothVDiio6hQ0leLCOLgiEiE")
                .setSourceId(todoTaskBO.getSourceId())
                .setSubject(todoTaskBO.getSubject())
//                .setCreatorId("iPiS9PothVDiio6hQ0leLCOLgiEiE")
                .setDescription(todoTaskBO.getDescription())
                .setDueTime(todoTaskBO.getDueTime())
                .setExecutorIds(todoTaskBO.getExecutorIds())
                .setParticipantIds(todoTaskBO.getParticipantIds())
                .setDetailUrl(detailUrl)
                .setContentFieldList(contentFieldList)
                .setIsOnlyShowExecutor(true)
                .setPriority(30)
                .setNotifyConfigs(notifyConfigs);

/*        CreateTodoTaskRequest.CreateTodoTaskRequestDetailUrl createTodoTaskRequestDetailUrl = new CreateTodoTaskRequest.CreateTodoTaskRequestDetailUrl();
        createTodoTaskRequestDetailUrl.setAppUrl("https://open.dingtalk.com/document/orgapp/new-to-do-items");
        createTodoTaskRequestDetailUrl.setPcUrl("https://open.dingtalk.com/document/orgapp/new-to-do-items");

        com.aliyun.dingtalktodo_1_0.models.CreateTodoTaskRequest createPersonalTodoTaskRequest = new CreateTodoTaskRequest()
                .setSubject("待办标题")
                .setDescription("待办备注信息1111")
                .setDueTime(1744798756000L)
                .setDetailUrl(createTodoTaskRequestDetailUrl)
                .setExecutorIds(java.util.Arrays.asList(
                        "hZVdcwCktRtcFw6aTbgkYQiEiE"
                ))
                .setParticipantIds(java.util.Arrays.asList(
                        "hZVdcwCktRtcFw6aTbgkYQiEiE"
                ))
                .setNotifyConfigs(notifyConfigs);*/
        try {
            // client.createTodoTaskWithOptions("hZVdcwCktRtcFw6aTbgkYQiEiE",createPersonalTodoTaskRequest, createPersonalTodoTaskHeaders, new com.aliyun.teautil.models.RuntimeOptions());
            //
            client.createTodoTaskWithOptions(todoTaskBO.getReceiverUserUnionId(), createTodoTaskRequest, createPersonalTodoTaskHeaders, new RuntimeOptions());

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

    public static void main(String[] args) {
        try {

            List<DingCreateTodoTaskContentBO> contentList = new ArrayList<>();
            contentList.add(new DingCreateTodoTaskContentBO().setKey("测试天气预报").setValue("今天多云"));
            contentList.add(new DingCreateTodoTaskContentBO().setKey("测试天气预报111").setValue("今天多云222"));

            createTodoTask(new DingCreateTodoTaskBO()
                    .setReceiverUserUnionId("m9nmAj6K5TrgiPZmNzOQWOAiEiE")
                    .setSubject("测试")
                    .setDescription("测试")
                    .setDueTime(System.currentTimeMillis() + 1000 * 60 * 60 * 24)
                    .setAppUrl("https://www.baidu.com")
                    .setPcUrl("https://www.baidu.com")
                    .setExecutorIds(java.util.Arrays.asList("m9nmAj6K5TrgiPZmNzOQWOAiEiE","hZVdcwCktRtcFw6aTbgkYQiEiE"))
                    .setParticipantIds(java.util.Arrays.asList("m9nmAj6K5TrgiPZmNzOQWOAiEiE","hZVdcwCktRtcFw6aTbgkYQiEiE"))
                    .setSourceId(IdUtil.getSnowflakeNextIdStr())
                    .setContentList(contentList)
            );
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }


}
