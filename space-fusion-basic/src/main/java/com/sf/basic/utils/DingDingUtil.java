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
import com.sf.core.exception.InvalidParamException;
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
        } else if(DingCardRedirectEnum.CODE_WAVE_PROCESS.equals(dingCardNotifyBO.getRedirect())){
            cardInfoMap.put("req_url",
                    String.format("dingtalk://dingtalkclient/page/link?pc_slide=true&url=%s",
                            URLEncodeUtil.encode(String.format("%s/%s/%s", hostUrl
                                    , dingCardNotifyBO.getDataId(), ServiceUtil.instance.getSystemService().lambdaQuery().eq(BSystem::getSysCode, dingCardNotifyBO.getSystemCode().getCode()).one().getId())))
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
        List<String> receiverUserIdList = dingCardNotifyBO.getReceiverUserIds().stream().map(item -> Objects.nonNull(basicInfoVoMap.get(item)) ? basicInfoVoMap.get(item).getDingId() : null).filter(Objects::nonNull).toList();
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
        com.aliyun.dingtalktodo_1_0.Client client = DingDingUtil.createClient();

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

    /**
     * 获取角色组列表
     * 使用钉钉官方API获取角色组信息
     * @return 角色组列表
     * @throws ApiException
     */
    public List<Map<String, Object>> getRoleGroupList() throws ApiException {
        try {
            String accessToken = getAccessToken();
            log.info("开始获取角色组列表，AccessToken: {}", accessToken != null ? "已获取" : "未获取");
            
            // 使用获取角色列表的API，这个API会返回所有角色组和角色信息
            DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/role/list");
            OapiRoleListRequest req = new OapiRoleListRequest();
            // 不设置groupId参数，获取所有角色组
            
            log.info("调用钉钉API获取角色组列表");
            OapiRoleListResponse rsp = client.execute(req, accessToken);
            
            log.info("钉钉API响应: success={}, errcode={}, errmsg={}", 
                    rsp.isSuccess(), rsp.getErrcode(), rsp.getErrmsg());
            
            if (rsp.isSuccess()) {
                List<Map<String, Object>> roleGroups = new ArrayList<>();
                
                // 解析响应数据 - 使用OapiRoleListResponse
                if (rsp.getResult() != null && rsp.getResult().getList() != null) {
                    List<OapiRoleListResponse.OpenRoleGroup> roleGroupList = rsp.getResult().getList();
                    log.info("钉钉返回的角色组列表大小: {}", roleGroupList.size());
                    
                    for (OapiRoleListResponse.OpenRoleGroup roleGroup : roleGroupList) {
                        Map<String, Object> groupMap = new HashMap<>();
                        groupMap.put("id", roleGroup.getGroupId());
                        
                        // 使用反射获取角色组名称和描述
                        try {
                            // 尝试多种方法获取角色组名称
                            Object groupName = null;
                            try {
                                // 方法1：尝试getGroupName方法
                                groupName = roleGroup.getClass().getMethod("getGroupName").invoke(roleGroup);
                            } catch (Exception e1) {
                                try {
                                    // 方法2：尝试getName方法
                                    groupName = roleGroup.getClass().getMethod("getName").invoke(roleGroup);
                                } catch (Exception e2) {
                                    // 方法3：尝试直接访问字段
                                    java.lang.reflect.Field nameField = roleGroup.getClass().getDeclaredField("name");
                                    nameField.setAccessible(true);
                                    groupName = nameField.get(roleGroup);
                                }
                            }
                            
                            Object desc = null;
                            try {
                                desc = roleGroup.getClass().getMethod("getDesc").invoke(roleGroup);
                            } catch (Exception e) {
                                try {
                                    java.lang.reflect.Field descField = roleGroup.getClass().getDeclaredField("desc");
                                    descField.setAccessible(true);
                                    desc = descField.get(roleGroup);
                                } catch (Exception e2) {
                                    // 忽略
                                }
                            }
                            
                            groupMap.put("name", groupName != null ? groupName.toString() : "角色组" + roleGroup.getGroupId());
                            groupMap.put("desc", desc != null ? desc.toString() : "角色组描述");
                            
                            log.debug("角色组信息解析成功: ID={}, Name={}, Desc={}", 
                                    roleGroup.getGroupId(), groupMap.get("name"), groupMap.get("desc"));
                        } catch (Exception e) {
                            log.warn("解析角色组信息失败，使用默认值: {}", e.getMessage());
                            groupMap.put("name", "角色组" + roleGroup.getGroupId());
                            groupMap.put("desc", "角色组描述");
                        }
                        
                        // 获取角色组下的角色信息
                        List<Map<String, Object>> roles = new ArrayList<>();
                        if (roleGroup.getRoles() != null) {
                            for (OapiRoleListResponse.OpenRole role : roleGroup.getRoles()) {
                                Map<String, Object> roleMap = new HashMap<>();
                                
                                // 直接使用对象的字段访问，避免反射
                                try {
                                    // 尝试直接访问字段
                                    java.lang.reflect.Field idField = role.getClass().getDeclaredField("id");
                                    java.lang.reflect.Field nameField = role.getClass().getDeclaredField("name");
                                    
                                    idField.setAccessible(true);
                                    nameField.setAccessible(true);
                                    
                                    Object roleId = idField.get(role);
                                    Object roleName = nameField.get(role);
                                    
                                    // 验证角色ID和名称的有效性
                                    if (roleId != null && roleName != null) {
                                        roleMap.put("id", roleId);
                                        roleMap.put("name", roleName);
                                        roles.add(roleMap);
                                        log.debug("添加角色: roleId={}, roleName={}", roleId, roleName);
                                    } else {
                                        log.warn("角色数据不完整，跳过: roleId={}, roleName={}", roleId, roleName);
                                    }
                                } catch (Exception e) {
                                    log.warn("解析角色信息失败: {}", e.getMessage());
                                    // 如果字段访问失败，跳过这个角色，不添加无效数据
                                    log.warn("跳过无效角色数据，字段访问失败: {}", e.getMessage());
                                    continue;
                                }
                            }
                        }
                        groupMap.put("roles", roles);
                        roleGroups.add(groupMap);
                        log.debug("添加角色组: groupId={}, 角色数量={}", 
                                 roleGroup.getGroupId(), roles.size());
                    }
                } else {
                    // 如果没有角色组数据，返回默认角色组
                    Map<String, Object> groupMap = new HashMap<>();
                    groupMap.put("id", 0L);
                    groupMap.put("name", "默认角色组");
                    groupMap.put("desc", "系统默认角色组");
                    groupMap.put("roles", new ArrayList<>());
                    roleGroups.add(groupMap);
                    log.warn("角色组列表响应数据为空，返回默认角色组");
                }
                
                log.info("成功获取角色组列表，共{}个角色组", roleGroups.size());
                return roleGroups;
            } else {
                log.error("获取角色组列表失败: errcode={}, errmsg={}", rsp.getErrcode(), rsp.getErrmsg());
                throw new ApiException("获取角色组列表失败: " + rsp.getErrmsg());
            }
        } catch (ApiException e) {
            log.error("获取角色组列表API异常", e);
            throw e;
        } catch (Exception e) {
            log.error("获取角色组列表异常", e);
            throw new ApiException("获取角色组列表异常: " + e.getMessage(), e);
        }
    }
    

    /**
     * 获取角色组下的角色列表
     * 使用钉钉官方API获取指定角色组下的角色列表
     * @param groupId 角色组ID
     * @return 角色列表
     * @throws ApiException
     */
    public List<Map<String, Object>> getRoleListByGroupId(Long groupId) throws ApiException {
        try {
            String accessToken = getAccessToken();
            log.info("开始获取角色组{}下的角色列表，AccessToken: {}", groupId, accessToken != null ? "已获取" : "未获取");
            
            // 使用角色列表API获取所有角色，然后过滤出属于指定角色组的角色
            DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/role/list");
            OapiRoleListRequest req = new OapiRoleListRequest();
            req.setSize(100L);
            req.setOffset(0L);
            
            log.info("调用钉钉API获取角色列表，请求参数: size=100, offset=0");
            OapiRoleListResponse rsp = client.execute(req, accessToken);
            
            log.info("钉钉API响应: success={}, errcode={}, errmsg={}", 
                    rsp.isSuccess(), rsp.getErrcode(), rsp.getErrmsg());
            
            if (rsp.isSuccess()) {
                List<Map<String, Object>> roles = new ArrayList<>();
                
                // 解析响应数据 - 使用JSON方式解析避免SDK方法名问题
                if (rsp.getResult() != null && rsp.getResult().getList() != null) {
                    List<OapiRoleListResponse.OpenRoleGroup> roleGroupList = rsp.getResult().getList();
                    log.info("钉钉返回的角色组列表大小: {}", roleGroupList.size());
                    
                    for (OapiRoleListResponse.OpenRoleGroup roleGroup : roleGroupList) {
                        // 检查是否是目标角色组
                        if (roleGroup.getGroupId() != null && roleGroup.getGroupId().equals(groupId)) {
                            // 获取该角色组下的角色详情
                            List<OapiRoleListResponse.OpenRole> roleList = roleGroup.getRoles();
                            if (roleList != null) {
                                for (OapiRoleListResponse.OpenRole role : roleList) {
                                    Map<String, Object> roleMap = new HashMap<>();
                                    
                                    // 直接使用对象的字段访问，避免反射
                                    try {
                                        // 尝试直接访问字段
                                        java.lang.reflect.Field idField = role.getClass().getDeclaredField("id");
                                        java.lang.reflect.Field nameField = role.getClass().getDeclaredField("name");
                                        
                                        idField.setAccessible(true);
                                        nameField.setAccessible(true);
                                        
                                        Object roleId = idField.get(role);
                                        Object roleName = nameField.get(role);
                                        
                                        // 验证角色ID和名称的有效性
                                        if (roleId != null && roleName != null) {
                                            roleMap.put("id", roleId);
                                            roleMap.put("name", roleName);
                                            
                                            // 尝试获取其他字段（可选）
                                            try {
                                                java.lang.reflect.Field necessaryField = role.getClass().getDeclaredField("necessary");
                                                java.lang.reflect.Field descField = role.getClass().getDeclaredField("desc");
                                                necessaryField.setAccessible(true);
                                                descField.setAccessible(true);
                                                
                                                roleMap.put("necessary", necessaryField.get(role));
                                                roleMap.put("desc", descField.get(role));
                                            } catch (Exception fieldException) {
                                                // 如果其他字段获取失败，使用默认值
                                                roleMap.put("necessary", false);
                                                roleMap.put("desc", "角色描述");
                                                log.debug("获取角色其他字段失败，使用默认值: {}", fieldException.getMessage());
                                            }
                                            
                                            roles.add(roleMap);
                                            log.debug("添加角色: roleId={}, roleName={}", roleId, roleName);
                                        } else {
                                            log.warn("角色数据不完整，跳过: roleId={}, roleName={}", roleId, roleName);
                                        }
                                    } catch (Exception e) {
                                        log.warn("解析角色信息失败: {}", e.getMessage());
                                        // 如果字段访问失败，跳过这个角色，不添加无效数据
                                        log.warn("跳过无效角色数据，字段访问失败: {}", e.getMessage());
                                        continue;
                                    }
                                }
                            }
                        }
                    }
                } else {
                    log.warn("角色列表响应数据为空");
                }
                
                log.info("成功获取角色组{}下的角色列表，共{}个角色", groupId, roles.size());
                return roles;
            } else {
                log.error("获取角色组{}下的角色列表失败: errcode={}, errmsg={}", groupId, rsp.getErrcode(), rsp.getErrmsg());
                throw new ApiException("获取角色组" + groupId + "下的角色列表失败: " + rsp.getErrmsg());
            }
        } catch (ApiException e) {
            log.error("获取角色组{}下的角色列表API异常", groupId, e);
            throw e;
        } catch (Exception e) {
            log.error("获取角色组{}下的角色列表异常", groupId, e);
            throw new ApiException("获取角色组" + groupId + "下的角色列表异常: " + e.getMessage(), e);
        }
    }
    

    /**
     * 获取角色详情
     * 使用钉钉官方API获取角色详细信息
     * @param roleId 角色ID
     * @return 角色详情，如果没有数据返回null
     * @throws ApiException 有异常就抛异常
     */
    public Map<String, Object> getRoleDetail(Long roleId) throws ApiException {
        String accessToken = getAccessToken();
        log.info("开始获取角色{}的详情信息，AccessToken: {}", roleId, accessToken != null ? "已获取" : "未获取");
        
        // 使用获取角色详情的API
        DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/role/getrole");
        OapiRoleGetroleRequest req = new OapiRoleGetroleRequest();
        req.setRoleId(roleId);
        
        log.info("调用钉钉API获取角色详情，请求参数: roleId={}", roleId);
        OapiRoleGetroleResponse rsp = client.execute(req, accessToken);
        
        log.info("钉钉API响应: success={}, errcode={}, errmsg={}", 
                rsp.isSuccess(), rsp.getErrcode(), rsp.getErrmsg());
        
        if (!rsp.isSuccess()) {
            log.error("获取角色{}详情失败: errcode={}, errmsg={}", roleId, rsp.getErrcode(), rsp.getErrmsg());
            throw new ApiException("获取角色" + roleId + "详情失败: " + rsp.getErrmsg());
        }
        
        // 如果没有角色数据，返回null
        if (rsp.getRole() == null) {
            log.warn("角色{}的详情数据为空，返回null", roleId);
            return null;
        }
        
        Map<String, Object> roleDetail = new HashMap<>();
        OapiRoleGetroleResponse.OpenRole role = rsp.getRole();
        
        try {
            // 使用字段访问获取角色信息，钉钉SDK使用直接字段而不是getter方法
            Object roleIdObj = getFieldValue(role, "id");
            Object roleNameObj = getFieldValue(role, "name");
            Object groupIdObj = getFieldValue(role, "groupId");
            Object groupNameObj = getFieldValue(role, "groupName");
            Object descObj = getFieldValue(role, "desc");
            
            roleDetail.put("roleId", roleIdObj);
            roleDetail.put("roleName", roleNameObj);
            roleDetail.put("groupId", groupIdObj);
            roleDetail.put("groupName", groupNameObj);
            roleDetail.put("desc", descObj);
            
            // 设置可见用户和部门 - 使用字段访问
            Object visibleUsers = getFieldValue(role, "visibleUsers");
            Object visibleDepts = getFieldValue(role, "visibleDepts");
            Object warningUsers = getFieldValue(role, "warningUsers");
            Object warningDepts = getFieldValue(role, "warningDepts");
            
            roleDetail.put("visibleUsers", visibleUsers != null ? visibleUsers : new ArrayList<>());
            roleDetail.put("visibleDepts", visibleDepts != null ? visibleDepts : new ArrayList<>());
            roleDetail.put("warningUsers", warningUsers != null ? warningUsers : new ArrayList<>());
            roleDetail.put("warningDepts", warningDepts != null ? warningDepts : new ArrayList<>());
            
            log.debug("解析角色详情: roleId={}, roleName={}, groupId={}", 
                     roleIdObj, roleNameObj, groupIdObj);
        } catch (Exception e) {
            log.error("解析角色{}详情失败", roleId, e);
            throw new ApiException("解析角色" + roleId + "详情失败: " + e.getMessage(), e);
        }
        
        log.info("成功获取角色{}的详情信息", roleId);
        return roleDetail;
    }
    

    /**
     * 获取角色下的用户列表
     * 使用钉钉官方API获取指定角色下的用户列表，支持分页获取全部数据
     * @param roleId 角色ID
     * @return 用户列表，如果没有数据返回空列表
     * @throws ApiException 有异常就抛异常
     */
    public List<Map<String, Object>> getRoleUserList(Long roleId) throws ApiException {
        log.info("开始获取角色{}下的用户列表", roleId);
        
        // 验证角色ID的有效性
        if (roleId == null || roleId <= 0) {
            throw new ApiException("角色ID无效: " + roleId);
        }
        
        // 检查角色ID是否看起来像时间戳（可能是无效的ID）
        if (roleId > 1000000000000L && roleId < 9999999999999L) {
            log.warn("角色ID {} 看起来像时间戳，可能是无效的钉钉角色ID", roleId);
            throw new ApiException("角色ID " + roleId + " 看起来像时间戳，可能是无效的钉钉角色ID");
        }
        
        String accessToken = getAccessToken();
        log.info("获取到AccessToken: {}", accessToken != null ? "已获取" : "未获取");
        
        List<Map<String, Object>> allUsers = new ArrayList<>();
        long offset = 0L;
        long size = 100L;
        boolean hasMore = true;
        
        while (hasMore) {
            DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/role/simplelist");
            OapiRoleSimplelistRequest req = new OapiRoleSimplelistRequest();
            req.setRoleId(roleId);
            req.setSize(size);
            req.setOffset(offset);
            
            log.info("调用钉钉API获取角色{}下的用户，请求参数: roleId={}, size={}, offset={}", 
                    roleId, roleId, size, offset);
            OapiRoleSimplelistResponse rsp = client.execute(req, accessToken);
            
            log.info("钉钉API响应: success={}, errcode={}, errmsg={}", 
                    rsp.isSuccess(), rsp.getErrcode(), rsp.getErrmsg());
            
            if (!rsp.isSuccess()) {
                log.error("获取角色{}下的用户列表失败: errcode={}, errmsg={}", 
                         roleId, rsp.getErrcode(), rsp.getErrmsg());
                throw new ApiException("获取角色" + roleId + "下的用户列表失败: " + rsp.getErrmsg());
            }
            
            if (rsp.getResult() == null) {
                log.warn("角色{}下的用户列表数据为空", roleId);
                break;
            }
            
            List<OapiRoleSimplelistResponse.OpenEmpSimple> userList = rsp.getResult().getList();
            log.info("钉钉返回的用户列表大小: {}", userList != null ? userList.size() : 0);
            
            if (userList != null && !userList.isEmpty()) {
                for (OapiRoleSimplelistResponse.OpenEmpSimple user : userList) {
                    Map<String, Object> userMap = new HashMap<>();
                    userMap.put("userId", user.getUserid());
                    userMap.put("name", user.getName());
                    allUsers.add(userMap);
                    log.debug("添加用户: userId={}, name={}", user.getUserid(), user.getName());
                }
                
                // 如果返回的用户数量小于请求的数量，说明已经获取完所有数据
                if (userList.size() < size) {
                    hasMore = false;
                } else {
                    offset += size;
                }
            } else {
                // 没有更多数据
                hasMore = false;
            }
        }
        
        log.info("成功获取角色{}下的用户列表，共{}个用户", roleId, allUsers.size());
        return allUsers;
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
           throw new InvalidParamException(e.getMessage());
        }
    }

    /**
     * 安全地获取对象的字段值
     * @param obj 要获取字段值的对象
     * @param fieldName 字段名
     * @return 字段值，如果字段不存在或访问失败则返回null
     */
    private Object getFieldValue(Object obj, String fieldName) {
        try {
            java.lang.reflect.Field field = obj.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.get(obj);
        } catch (NoSuchFieldException e) {
            log.debug("字段{}不存在", fieldName);
            return null;
        } catch (Exception e) {
            log.warn("获取字段{}值时发生异常: {}", fieldName, e.getMessage());
            return null;
        }
    }


}
