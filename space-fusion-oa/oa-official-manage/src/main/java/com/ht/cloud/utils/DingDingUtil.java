package com.ht.cloud.utils;


import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.RandomUtil;
import com.aliyun.dingtalkcalendar_1_0.models.CreateEventRequest;
import com.aliyun.dingtalkcalendar_1_0.models.CreateEventResponse;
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
import java.time.LocalDateTime;
import java.util.*;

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

    private static List<CreateEventRequest.CreateEventRequestUiConfigs> calendarsUiConfigs = Arrays.asList(
            new CreateEventRequest.CreateEventRequestUiConfigs().setUiName("updateEventButton").setUiStatus("hide"),
            new CreateEventRequest.CreateEventRequestUiConfigs().setUiName("deleteEventButton").setUiStatus("hide"),
            new CreateEventRequest.CreateEventRequestUiConfigs().setUiName("transferEventButton").setUiStatus("hide"),
            // new CreateEventRequest.CreateEventRequestUiConfigs().setUiName("attendee").setUiStatus("hide"),
            new CreateEventRequest.CreateEventRequestUiConfigs().setUiName("comment").setUiStatus("hide")
    );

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
                        .setReceiverUserIdList(list)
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
            DingTalkClient client = new DefaultDingTalkClient("https://oapi.dingtalk.com/topapi/im/chat/scencegroup/interactivecard/callback/register");
            OapiImChatScencegroupInteractivecardCallbackRegisterRequest req = new OapiImChatScencegroupInteractivecardCallbackRegisterRequest();
            req.setCallbackRouteKey("PROCESS_STATUS_ROUTE");
            // req.setCallbackUrl("http://10.67.206.150:32101/oa-official-manage/process/auth");
            req.setCallbackUrl("https://b09c-120-229-69-84.ngrok-free.app/oa-official-manage/process/auth");
            req.setForceUpdate(true);
            //{"errcode":0,"errmsg":"ok","result":{"callbackUrl":"https:\/\/16ee-120-229-36-131.ngrok-free.app\/oa-official-manage\/process\/auth"},"success":true,"request_id":"16kn7nlglpvni"}
            OapiImChatScencegroupInteractivecardCallbackRegisterResponse rsp = client.execute(req, getAccessToken());
            log.info("注册回调结果{} ",rsp.getBody());
        } catch (ApiException e) {
            e.printStackTrace();
        }
    }

    public com.aliyun.dingtalkcalendar_1_0.Client createCalendarsClient() throws Exception {
        com.aliyun.teaopenapi.models.Config config = new com.aliyun.teaopenapi.models.Config();
        config.protocol = "https";
        config.regionId = "central";
        return new com.aliyun.dingtalkcalendar_1_0.Client(config);
    }

    /**
     创建钉钉日历事件并添加参与者
     @param hostDingUnionId 主持人钉钉unionId，用于标识事件创建者身份
     @param joinDingUnionIdList 参与者钉钉unionId列表，用于添加事件参与成员
     @param reamTimeList 提醒时间列表（单位：分钟），设置多个提前提醒时间点
     @param startTime 事件开始时间（本地时区时间）
     @param endTime 事件结束时间（本地时区时间）
     @param theme  日程主题
     @param description 日程描述
     @param location 会议地点名称，用于设置事件位置信息
     @return 返回创建成功的事件唯一标识ID
     */
    public String addCalendarsEvents(String hostDingUnionId, List<String> joinDingUnionIdList, List<Integer> reamTimeList
            , LocalDateTime startTime, LocalDateTime endTime, String theme, String description
            , String location) {
        try {
            // 获取access_token
            String accessToken = getAccessToken();
            com.aliyun.dingtalkcalendar_1_0.Client client = createCalendarsClient();

            com.aliyun.dingtalkcalendar_1_0.models.CreateEventHeaders createEventHeaders = new com.aliyun.dingtalkcalendar_1_0.models.CreateEventHeaders();
            createEventHeaders.xAcsDingtalkAccessToken = accessToken;

            // 会议地点
            CreateEventRequest.CreateEventRequestLocation locationCfg = new CreateEventRequest.CreateEventRequestLocation().setDisplayName(location);

            // 会议时间
            CreateEventRequest.CreateEventRequestEnd end = new CreateEventRequest.CreateEventRequestEnd()
                    .setDateTime(LocalDateTimeUtil.format(endTime, DatePattern.UTC_SIMPLE_PATTERN) + "+08:00")
                    .setTimeZone("Asia/Shanghai");

            CreateEventRequest.CreateEventRequestStart start = new CreateEventRequest.CreateEventRequestStart()
                    .setDateTime(LocalDateTimeUtil.format(startTime, DatePattern.UTC_SIMPLE_PATTERN) + "+08:00")
                    .setTimeZone("Asia/Shanghai");

            // 添加参与人
            CreateEventRequest.CreateEventRequestAttendees attendees = new CreateEventRequest.CreateEventRequestAttendees()
                    .setId(hostDingUnionId)
                    .setIsOptional(false);

            // 创建会议
            com.aliyun.dingtalkcalendar_1_0.models.CreateEventRequest createEventRequest = new com.aliyun.dingtalkcalendar_1_0.models.CreateEventRequest()
                    .setSummary(theme)
                    .setDescription(description)
                    .setStart(start)
                    .setEnd(end)
                    .setIsAllDay(false)
                    .setAttendees(Collections.singletonList(attendees))
                    .setUiConfigs(calendarsUiConfigs)
                    .setLocation(locationCfg)
                    .setAttendees(joinDingUnionIdList.stream().map(item -> new CreateEventRequest.CreateEventRequestAttendees()
                            .setId(item)
                            .setIsOptional(false)).toList())
                    .setReminders(
                            reamTimeList.stream().map(item -> new CreateEventRequest.CreateEventRequestReminders()
                                    .setMethod("dingtalk")
                                    .setMinutes(item)).toList());
            CreateEventResponse createEventResponse =  client.createEventWithOptions(hostDingUnionId, "primary", createEventRequest, createEventHeaders, new com.aliyun.teautil.models.RuntimeOptions());
            return createEventResponse.getBody().getId();
        } catch (Exception e) {
            log.error("日程添加失败 {}", theme);
        }
        return null;
    }

    /**
     * 取消指定钉钉用户的日程事件
     *
     * @param hostDingUnionId 主办者的钉钉unionId，用于标识日程所有者
     * @param eventId 需要取消的日程事件唯一标识
     * @return boolean 操作结果：true表示请求成功（注意：返回true仅表示请求发送成功，不代表服务端实际处理结果）
     */
    public boolean cancelCalendarsEvents(String hostDingUnionId,String eventId) {
        try {
            // 获取access_token
            String accessToken = getAccessToken();
            com.aliyun.dingtalkcalendar_1_0.Client client = createCalendarsClient();
            com.aliyun.dingtalkcalendar_1_0.models.DeleteEventHeaders createEventHeaders = new com.aliyun.dingtalkcalendar_1_0.models.DeleteEventHeaders();
            createEventHeaders.xAcsDingtalkAccessToken = accessToken;
            client.deleteEventWithOptions(hostDingUnionId, "primary",eventId ,createEventHeaders, new com.aliyun.teautil.models.RuntimeOptions());
            return true;
        } catch (Exception e) {
            log.error("日程删除失败 {}", eventId);
        }
        return false;
    }


    public static void main(String[] args_) throws Exception {
        DingDingUtil dingDingUtil = new DingDingUtil();
        // dingDingUtil.callbackUrl();
        dingDingUtil.cancelCalendarsEvents("gKiPRQbBMsl6oJIvjefw7tAiEiE","YVBRdncrZWNyelkrNjdoTUxYa2ZUQT09");
    }

    public static com.aliyun.dingtalktodo_1_0.Client createClient() throws Exception {
        com.aliyun.teaopenapi.models.Config config = new com.aliyun.teaopenapi.models.Config();
        config.protocol = "https";
        config.regionId = "central";
        return new com.aliyun.dingtalktodo_1_0.Client(config);
    }

    // public static void main(String[] args_) throws Exception {
    //     DingDingUtil dingDingUtil = new DingDingUtil();
    //     com.aliyun.dingtalktodo_1_0.Client client = dingDingUtil.createClient();
    //
    //     com.aliyun.dingtalktodo_1_0.models.CreateTodoTaskHeaders createPersonalTodoTaskHeaders = new com.aliyun.dingtalktodo_1_0.models.CreateTodoTaskHeaders();
    //     createPersonalTodoTaskHeaders.xAcsDingtalkAccessToken = dingDingUtil.getAccessToken();
    //     com.aliyun.dingtalktodo_1_0.models.CreateTodoTaskRequest.CreateTodoTaskRequestNotifyConfigs notifyConfigs = new com.aliyun.dingtalktodo_1_0.models.CreateTodoTaskRequest.CreateTodoTaskRequestNotifyConfigs()
    //             .setDingNotify("1");
    //
    //     CreateTodoTaskRequest.CreateTodoTaskRequestContentFieldList contentFieldList0 = new CreateTodoTaskRequest.CreateTodoTaskRequestContentFieldList();
    //     CreateTodoTaskRequest.CreateTodoTaskRequestDetailUrl detailUrl = new CreateTodoTaskRequest.CreateTodoTaskRequestDetailUrl()
    //             .setAppUrl("https://www.dingtalk.com")
    //             .setPcUrl("https://www.dingtalk.com");
    //     CreateTodoTaskRequest createTodoTaskRequest = new CreateTodoTaskRequest()
    //             .setOperatorId("iPiS9PothVDiio6hQ0leLCOLgiEiE")
    //             .setSourceId(IdUtil.getSnowflakeNextIdStr())
    //             .setSubject("应用可以调用该接口发起一个钉钉待办任务应用可以调用该接口发起一个钉钉待办任务")
    //             .setCreatorId("iPiS9PothVDiio6hQ0leLCOLgiEiE")
    //             .setDescription("应用可以调用该接口发起一个钉钉待办任务，该待办事项会出现在钉钉客户端“待办”页面，需要注意的是，通过开放接口发起的待办，目前仅支持直接跳转ISV应用详情页（ISV在调该接口时需传入自身应用详情页链接）。")
    //             .setDueTime(1744699656000L)
    //             .setExecutorIds(java.util.Arrays.asList(
    //                     "iPiS9PothVDiio6hQ0leLCOLgiEiE"
    //             ))
    //             .setParticipantIds(java.util.Arrays.asList(
    //                     "iPiS9PothVDiio6hQ0leLCOLgiEiE"
    //             ))
    //             .setDetailUrl(detailUrl)
    //             .setContentFieldList(java.util.Arrays.asList(
    //                     contentFieldList0
    //             ))
    //             .setIsOnlyShowExecutor(true)
    //             .setPriority(20)
    //             .setNotifyConfigs(notifyConfigs);
    //
    //     // com.aliyun.dingtalktodo_1_0.models.CreateTodoTaskRequest createPersonalTodoTaskRequest = new com.aliyun.dingtalktodo_1_0.models.CreateTodoTaskRequest()
    //     //         .setSubject("待办标题")
    //     //         .setDescription("待办备注信息")
    //     //         .setDueTime(1744698756000L)
    //     //         .setExecutorIds(java.util.Arrays.asList(
    //     //                 "hZVdcwCktRtcFw6aTbgkYQiEiE"
    //     //         ))
    //     //         .setParticipantIds(java.util.Arrays.asList(
    //     //                 "hZVdcwCktRtcFw6aTbgkYQiEiE"
    //     //         ))
    //     //         .setNotifyConfigs(notifyConfigs);
    //     try {
    //         // client.createTodoTaskWithOptions("hZVdcwCktRtcFw6aTbgkYQiEiE",createPersonalTodoTaskRequest, createPersonalTodoTaskHeaders, new com.aliyun.teautil.models.RuntimeOptions());
    //         client.createTodoTaskWithOptions("iPiS9PothVDiio6hQ0leLCOLgiEiE", createTodoTaskRequest, createPersonalTodoTaskHeaders, new RuntimeOptions());
    //
    //     } catch (TeaException err) {
    //         if (!com.aliyun.teautil.Common.empty(err.code) && !com.aliyun.teautil.Common.empty(err.message)) {
    //             // err 中含有 code 和 message 属性，可帮助开发定位问题
    //         }
    //     } catch (Exception _err) {
    //         TeaException err = new TeaException(_err.getMessage(), _err);
    //         if (!com.aliyun.teautil.Common.empty(err.code) && !com.aliyun.teautil.Common.empty(err.message)) {
    //             // err 中含有 code 和 message 属性，可帮助开发定位问题
    //         }
    //     }
    //
    // }


}