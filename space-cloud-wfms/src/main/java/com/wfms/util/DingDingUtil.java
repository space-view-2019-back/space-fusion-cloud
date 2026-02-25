package com.wfms.util;


import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.aliyun.dingtalkcontact_1_0.models.GetUserHeaders;
import com.aliyun.dingtalkcontact_1_0.models.GetUserResponseBody;
import com.aliyun.dingtalkim_1_0.models.SendInteractiveCardHeaders;
import com.aliyun.dingtalkim_1_0.models.SendInteractiveCardRequest;
import com.aliyun.dingtalkoauth2_1_0.models.GetUserTokenRequest;
import com.aliyun.dingtalkoauth2_1_0.models.GetUserTokenResponse;
import com.aliyun.dingtalkworkflow_1_0.models.ListProcessInstanceIdsRequest;
import com.aliyun.dingtalkworkflow_1_0.models.ListProcessInstanceIdsResponse;
import com.aliyun.dingtalkworkflow_1_0.models.ListProcessInstanceIdsResponseBody;
import com.aliyun.dingtalkworkflow_1_0.models.ListProcessInstanceIdsHeaders;
import com.aliyun.tea.TeaException;
import com.aliyun.teaopenapi.models.Config;
import com.aliyun.teautil.models.RuntimeOptions;
import com.dingtalk.api.DefaultDingTalkClient;
import com.dingtalk.api.DingTalkClient;
import com.dingtalk.api.request.*;
import com.dingtalk.api.response.*;
import com.dingtalk.api.response.OapiV2UserGetResponse.UserGetResponse;
import com.taobao.api.ApiException;
import com.wfms.constant.RedisGlobalConstant;
import com.wfms.properties.QxProperties;
import com.sf.core.service.IRedisService;
import com.wfms.vo.ding.DepartmentInfoVO;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.web.ServerProperties;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Getter
@Component
public class DingDingUtil {

    private static final String APP_KEY = "dingdvybe7yf9crstz7c";
    private static final String APP_SECRET = "p1EMToxBpDQ8u5DgDQKa1uvOPDQ9vnQZZsA9D9PS6ztxvdLXEl0vSrmF11vFVvHx";


    @Autowired
    public IRedisService redisService;

    @Autowired
    public QxProperties qxProperties;

    @Autowired
    private ServerProperties serverProperties;


    /* 用于调用 @Autowired注入的参数 */
    public static DingDingUtil dingUtil;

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
//        Object cacheToken = dingUtil.getRedisService().get(RedisGlobalConstant.STRING_SMC_USER_DINGDING_TOKEN);
        Object cacheToken = null;
        if (ObjectUtil.isEmpty(cacheToken)) {
            DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/gettoken");
            OapiGettokenRequest request = new OapiGettokenRequest();
            request.setAppkey(APP_KEY);
            request.setAppsecret(APP_SECRET);
            request.setHttpMethod("GET");
            OapiGettokenResponse response = client.execute(request);
            cacheToken = response.getAccessToken();
            dingUtil.getRedisService().set(RedisGlobalConstant.STRING_SMC_USER_DINGDING_TOKEN, cacheToken.toString(), 4800);
        }
        return cacheToken.toString();
    }

    public DepartmentInfoVO getDingDingUserInfo(String mobile) {
        try {
            String accessToken = getAccessToken(), userId = getUserId(mobile);
            DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/v2/user/get");
            OapiV2UserGetRequest req = new OapiV2UserGetRequest();
            req.setUserid(userId);
            OapiV2UserGetResponse rsp = client.execute(req, accessToken);
            UserGetResponse userGet = rsp.getResult();
            if (ObjectUtil.isNotEmpty(userGet)) {
                return DepartmentInfoVO.builder().nickname(userGet.getName())
                        .position(userGet.getTitle())
                        .dingId(userGet.getUserid())
                        .department(getDeptInfo(rsp.getResult().getDeptIdList().get(0)))
                        .avatar(userGet.getAvatar())
                        .build();
            }
        } catch (Exception e) {
            log.error("获取用户信息错误！！", e);
        }
        return DepartmentInfoVO.builder().nickname(mobile)
                .position("未知")
                .department("未分配")
                .avatar("https://production-manager.obs.cn-south-1.myhuaweicloud.com/IMAGE/USER/def_avatar.png")
                .build();
    }

    public String getDeptInfo(Long deptId) throws ApiException {
        DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/v2/department/get");
        OapiV2DepartmentGetRequest req = new OapiV2DepartmentGetRequest();
        req.setDeptId(deptId);
        OapiV2DepartmentGetResponse rsp = client.execute(req, getAccessToken());
        return rsp.getResult().getName();
    }

    public String getUserId(String mobile) throws ApiException {
        try {
            String accessToken = getAccessToken();
            DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/v2/user/getbymobile");
            OapiV2UserGetbymobileRequest req = new OapiV2UserGetbymobileRequest();
            req.setMobile(mobile);
            OapiV2UserGetbymobileResponse rsp = client.execute(req, accessToken);
            return rsp.getResult().getUserid();
        } catch (Exception e) {
            log.error("获取用户手机号信息失败{}{}", mobile, e);
            return StrUtil.EMPTY;
        }
    }

    public List<OapiV2DepartmentListsubResponse.DeptBaseResponse> departmentListSub() throws ApiException {
        DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/v2/department/listsub");
        OapiV2DepartmentListsubRequest req = new OapiV2DepartmentListsubRequest();
        req.setDeptId(1L);
        req.setLanguage("zh_CN");
        OapiV2DepartmentListsubResponse rsp = client.execute(req, getAccessToken());
        return rsp.getResult();
    }

    public UserGetResponse getDingUserInfo(String dingId) throws ApiException {
        DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/v2/user/get");
        OapiV2UserGetRequest req = new OapiV2UserGetRequest();
        req.setUserid(dingId);
        OapiV2UserGetResponse rsp = client.execute(req, getAccessToken());
        return rsp.getResult();
    }


    public List<Long> departmentListSubLevel(Long subDeptId) throws ApiException {
        DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/v2/department/listsubid");
        OapiV2DepartmentListsubidRequest req = new OapiV2DepartmentListsubidRequest();
        req.setDeptId(subDeptId);
        OapiV2DepartmentListsubidResponse rsp = client.execute(req, getAccessToken());
        return rsp.getResult().getDeptIdList();
    }

    /**
     * 查询该时间段的打卡记录
     *
     * @param dingIdList
     * @param date
     * @return
     * @throws ApiException
     */

    public List<OapiAttendanceListResponse.Recordresult> attendanceList(List<String> dingIdList, LocalDate date) throws ApiException {
        DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/attendance/list");
        OapiAttendanceListRequest req = new OapiAttendanceListRequest();
        req.setWorkDateFrom(LocalDateTimeUtil.formatNormal(date) + " 00:00:00");
        req.setWorkDateTo(LocalDateTimeUtil.formatNormal(date) + " 00:00:00");
        req.setUserIdList(dingIdList);
        req.setOffset(0L);
        req.setLimit(50L);
        req.setIsI18n(false);
        OapiAttendanceListResponse rsp = client.execute(req, getAccessToken());
        return rsp.getRecordresult();
    }

    public List<OapiV2UserListResponse.ListUserResponse> getUserList(Long deptId) throws ApiException {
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
    public void sendCardMessage(Map<String, String> cardParamMap, List<String> receiverUserIdList, String cardTemplateId) throws ApiException {
        try {
            com.aliyun.dingtalkim_1_0.Client client = createKimClient();
            SendInteractiveCardHeaders sendInteractiveCardHeaders = new SendInteractiveCardHeaders();
            sendInteractiveCardHeaders.xAcsDingtalkAccessToken = getAccessToken();
            SendInteractiveCardRequest.SendInteractiveCardRequestCardData cardData = new SendInteractiveCardRequest.SendInteractiveCardRequestCardData();
            cardData.setCardParamMap(cardParamMap);
            SendInteractiveCardRequest sendInteractiveCardRequest = new SendInteractiveCardRequest()
                    .setCardTemplateId(cardTemplateId)
                    .setReceiverUserIdList(receiverUserIdList)
                    .setConversationType(0)
                    .setCallbackRouteKey("")
                    .setCardData(cardData)
                    .setOutTrackId(cardTemplateId + IdUtil.getSnowflakeNextIdStr());
            client.sendInteractiveCardWithOptions(sendInteractiveCardRequest, sendInteractiveCardHeaders, new RuntimeOptions());
        } catch (TeaException err) {
            err.printStackTrace();
        } catch (Exception e) {
            e.printStackTrace();
        }

    }


    private static com.aliyun.dingtalkoauth2_1_0.Client authClient() throws Exception {
        Config config = new Config();
        config.protocol = "https";
        config.regionId = "central";
        return new com.aliyun.dingtalkoauth2_1_0.Client(config);
    }

    public GetUserResponseBody getUserInfo(String authCode) throws Exception {
        com.aliyun.dingtalkoauth2_1_0.Client authClient = authClient();
        GetUserTokenRequest getUserTokenRequest = new GetUserTokenRequest()
                //应用基础信息-应用信息的AppKey,请务必替换为开发的应用AppKey
                .setClientId(APP_KEY)
                //应用基础信息-应用信息的AppSecret，,请务必替换为开发的应用AppSecret
                .setClientSecret(APP_SECRET)
                .setCode(authCode)
                .setGrantType("authorization_code");
        GetUserTokenResponse getUserTokenResponse = authClient.getUserToken(getUserTokenRequest);
        //获取用户个人token
        String accessToken = getUserTokenResponse.getBody().getAccessToken();
        com.aliyun.dingtalkcontact_1_0.Client contactClient = contactClient();
        GetUserHeaders getUserHeaders = new GetUserHeaders();
        getUserHeaders.xAcsDingtalkAccessToken = accessToken;
        //获取用户个人信息，如需获取当前授权人的信息，unionId参数必须传me
        return contactClient.getUserWithOptions("me", getUserHeaders, new RuntimeOptions()).getBody();
    }

    private static com.aliyun.dingtalkcontact_1_0.Client contactClient() throws Exception {
        Config config = new Config();
        config.protocol = "https";
        config.regionId = "central";
        return new com.aliyun.dingtalkcontact_1_0.Client(config);
    }

    public String getDingLoginUrl() {
        return "https://login.dingtalk.com/oauth2/challenge.htm?redirect_uri=" + qxProperties.getDingRedirectUrl() + "&response_type=code&client_id=" + APP_KEY + "&scope=openid&prompt=consent&state=";
    }

    /**
     * 获取审批实例ID列表
     * @param processCode 审批模板代码
     * @param startTime 开始时间（毫秒时间戳）
     * @param endTime 结束时间（毫秒时间戳）
     * @return 审批实例ID列表
     */
    public List<String> getApprovalInstanceIds(String processCode, Long startTime, Long endTime) throws Exception {
        DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/processinstance/listids");
        com.dingtalk.api.request.OapiProcessinstanceListidsRequest req = new com.dingtalk.api.request.OapiProcessinstanceListidsRequest();
        req.setProcessCode(processCode);
        req.setStartTime(startTime);
        req.setEndTime(endTime);
        req.setSize(10L);
        req.setCursor(0L);
        
        com.dingtalk.api.response.OapiProcessinstanceListidsResponse rsp = client.execute(req, getAccessToken());
        if (rsp.getErrcode() == 0) {
            return rsp.getResult().getList();
        }
        return new ArrayList<>();
    }

    /**
     * 获取审批实例详情
     * @param processInstanceId 审批实例ID
     * @return 审批实例详情
     */
    public com.dingtalk.api.response.OapiProcessinstanceGetResponse.ProcessInstanceTopVo getApprovalInstanceDetail(String processInstanceId) throws Exception {
        DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/processinstance/get");
        com.dingtalk.api.request.OapiProcessinstanceGetRequest req = new com.dingtalk.api.request.OapiProcessinstanceGetRequest();
        req.setProcessInstanceId(processInstanceId);
        
        com.dingtalk.api.response.OapiProcessinstanceGetResponse rsp = client.execute(req, getAccessToken());
        if (rsp.getErrcode() == 0) {
            return rsp.getProcessInstance();
        }
        return null;
    }

    /**
     * 使用 Token 初始化 Workflow Client
     *
     * @return Client
     * @throws Exception
     */
    public static com.aliyun.dingtalkworkflow_1_0.Client createWorkflow_1Client() throws Exception {
        Config config = new Config();
        config.protocol = "https";
        config.regionId = "central";
        return new com.aliyun.dingtalkworkflow_1_0.Client(config);
    }

    /**
     * 根据钉钉流程代号，获取流程实例列表
     * @param processCode 流程代码
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 流程实例ID列表
     */
    public List<String> getWorkflowList(String processCode, LocalDateTime startTime, LocalDateTime endTime) {
        List<String> processIdList = new ArrayList<>();
        try {
            getOaWorkflowList(processCode, startTime, endTime, 0L, processIdList);
        } catch (Exception e) {
            log.error("getOaWorkflowList ERROR", e);
        }
        return processIdList;
    }

    /**
     * 根据钉钉流程代号，获取流程实例列表（递归分页查询）
     * @param processCode 流程代码
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param nextToken 分页token
     * @param processIdList 流程ID列表（用于累积结果）
     * @throws Exception
     */
    private void getOaWorkflowList(String processCode, LocalDateTime startTime, LocalDateTime endTime, Long nextToken, List<String> processIdList) throws Exception {
        com.aliyun.dingtalkworkflow_1_0.Client client = createWorkflow_1Client();
        ListProcessInstanceIdsHeaders listProcessInstanceIdsHeaders = new ListProcessInstanceIdsHeaders();
        listProcessInstanceIdsHeaders.xAcsDingtalkAccessToken = getAccessToken();

        // 将 LocalDateTime 转换为毫秒时间戳
        long startTimestamp = startTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        long endTimestamp = endTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();

        ListProcessInstanceIdsRequest listProcessInstanceIdsRequest = new ListProcessInstanceIdsRequest()
                .setProcessCode(processCode)
                .setStartTime(startTimestamp)
                .setEndTime(endTimestamp)
                .setNextToken(nextToken)
                .setMaxResults(20L);
        try {
            ListProcessInstanceIdsResponse response = client.listProcessInstanceIdsWithOptions(listProcessInstanceIdsRequest, listProcessInstanceIdsHeaders, new RuntimeOptions());
            ListProcessInstanceIdsResponseBody.ListProcessInstanceIdsResponseBodyResult responseBodyResult = response.getBody().getResult();
            String retNextToken = responseBodyResult.getNextToken();
            List<String> retList = responseBodyResult.getList();
            if (CollectionUtil.isNotEmpty(retList)) {
                processIdList.addAll(retList);
            }
            if (StrUtil.isNotBlank(retNextToken)) {
                getOaWorkflowList(processCode, startTime, endTime, Long.parseLong(retNextToken), processIdList);
            }
        } catch (TeaException err) {
            log.error("getOaWorkflowList {}", err.getMessage());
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

    public String getUserUnionId(String userId) throws ApiException {
        String accessToken = getAccessToken();
        DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/v2/user/get");
        OapiV2UserGetRequest req = new OapiV2UserGetRequest();
        req.setUserid(userId);  // 传入userId
        OapiV2UserGetResponse rsp = client.execute(req, accessToken);

        // 返回结果中包含unionId字段
        return rsp.getResult().getUnionid();  // 获取unionId
    }

}