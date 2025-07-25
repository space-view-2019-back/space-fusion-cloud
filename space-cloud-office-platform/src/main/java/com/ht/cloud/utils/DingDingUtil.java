package com.ht.cloud.utils;


import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import com.aliyun.dingtalkcalendar_1_0.models.*;
import com.aliyun.dingtalkim_1_0.models.*;
import com.aliyun.dingtalktodo_1_0.models.CreateTodoTaskRequest;
import com.aliyun.dingtalkworkflow_1_0.models.GetProcessInstanceResponse;
import com.aliyun.dingtalkworkflow_1_0.models.GetProcessInstanceResponseBody;
import com.aliyun.dingtalkworkflow_1_0.models.ListProcessInstanceIdsResponse;
import com.aliyun.dingtalkworkflow_1_0.models.ListProcessInstanceIdsResponseBody;
import com.aliyun.tea.TeaConverter;
import com.aliyun.tea.TeaException;
import com.aliyun.tea.TeaPair;
import com.aliyun.teaopenapi.models.Config;
import com.aliyun.teautil.models.RuntimeOptions;
import com.dingtalk.api.DefaultDingTalkClient;
import com.dingtalk.api.DingTalkClient;
import com.dingtalk.api.request.OapiGettokenRequest;
import com.dingtalk.api.response.OapiGettokenResponse;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.sf.core.utils.DateUtil;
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
        sendCardMessage(cardParamMap, new HashMap<>(), receiverUserIdList, cardTemplateId);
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
                        .setOutTrackId(cardParamMap.getOrDefault("outId", IdUtil.getSnowflakeNextIdStr()));
                client.sendInteractiveCardWithOptions(sendInteractiveCardRequest, sendInteractiveCardHeaders, new RuntimeOptions());
            } catch (Exception err) {
                err.printStackTrace();
            }
        });
    }

    public void updateCardMessage(String outTrackId, Map<String, String> updateCardParamMap) {
        try {
            com.aliyun.dingtalkim_1_0.Client client = createKimClient();
            UpdateInteractiveCardHeaders updateInteractiveCardHeaders = new UpdateInteractiveCardHeaders();
            updateInteractiveCardHeaders.xAcsDingtalkAccessToken = getAccessToken();
            UpdateInteractiveCardRequest.UpdateInteractiveCardRequestCardOptions cardOptions = new UpdateInteractiveCardRequest.UpdateInteractiveCardRequestCardOptions()
                    .setUpdateCardDataByKey(false)
                    .setUpdatePrivateDataByKey(true);

            UpdateInteractiveCardRequest.UpdateInteractiveCardRequestCardData cardData = new UpdateInteractiveCardRequest.UpdateInteractiveCardRequestCardData()
                    .setCardParamMap(updateCardParamMap);

            UpdateInteractiveCardRequest updateInteractiveCardRequest = new UpdateInteractiveCardRequest()
                    .setOutTrackId(outTrackId)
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

    public com.aliyun.dingtalkcalendar_1_0.Client createCalendarsClient() throws Exception {
        com.aliyun.teaopenapi.models.Config config = new com.aliyun.teaopenapi.models.Config();
        config.protocol = "https";
        config.regionId = "central";
        return new com.aliyun.dingtalkcalendar_1_0.Client(config);
    }

    /**
     * 创建钉钉日历事件并添加参与者
     *
     * @param hostDingUnionId     主持人钉钉unionId，用于标识事件创建者身份
     * @param joinDingUnionIdList 参与者钉钉unionId列表，用于添加事件参与成员
     * @param reamTimeList        提醒时间列表（单位：分钟），设置多个提前提醒时间点
     * @param startTime           事件开始时间（本地时区时间）
     * @param endTime             事件结束时间（本地时区时间）
     * @param theme               日程主题
     * @param description         日程描述
     * @param location            会议地点名称，用于设置事件位置信息
     * @return 返回创建成功的事件唯一标识ID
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

            Map<String, String> extraMap = new HashMap<>();
            extraMap.put("noChatNotification", "false");
            extraMap.put("noPushNotification", "false");

            // 创建会议
            com.aliyun.dingtalkcalendar_1_0.models.CreateEventRequest createEventRequest = new com.aliyun.dingtalkcalendar_1_0.models.CreateEventRequest()
                    .setSummary(theme)
                    .setDescription(description)
                    .setStart(start)
                    .setEnd(end)
                    .setExtra(extraMap)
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
            CreateEventResponse createEventResponse = client.createEventWithOptions(hostDingUnionId, "primary", createEventRequest, createEventHeaders, new com.aliyun.teautil.models.RuntimeOptions());
            return createEventResponse.getBody().getId();
        } catch (Exception e) {
            e.printStackTrace();
            log.error("日程添加失败 {}", theme);
        }
        return null;
    }

    /**
     * 钉钉日程修改
     *
     * @param hostDingUnionId     主持人钉钉unionId，用于标识事件创建者身份
     * @param joinDingUnionIdList 参与者钉钉unionId列表，用于添加事件参与成员
     * @param reamTimeList        提醒时间列表（单位：分钟），设置多个提前提醒时间点
     * @param startTime           事件开始时间（本地时区时间）
     * @param endTime             事件结束时间（本地时区时间）
     * @param theme               日程主题
     * @param description         日程描述
     * @param location            会议地点名称，用于设置事件位置信息
     * @return 返回创建成功的事件唯一标识ID
     */
    public String updateCalendarsEvents(String eventId, String hostDingUnionId, List<String> joinDingUnionIdList, List<Integer> reamTimeList
            , LocalDateTime startTime, LocalDateTime endTime, String theme, String description
            , String location) {
        try {
            // 获取access_token
            String accessToken = getAccessToken();
            com.aliyun.dingtalkcalendar_1_0.Client client = createCalendarsClient();
            com.aliyun.dingtalkcalendar_1_0.models.PatchEventHeaders createEventHeaders = new com.aliyun.dingtalkcalendar_1_0.models.PatchEventHeaders();
            createEventHeaders.xAcsDingtalkAccessToken = accessToken;

            // 会议地点
            PatchEventRequest.PatchEventRequestLocation locationCfg = new PatchEventRequest.PatchEventRequestLocation().setDisplayName(location);

            // 会议时间
            PatchEventRequest.PatchEventRequestEnd end = new PatchEventRequest.PatchEventRequestEnd()
                    .setDateTime(LocalDateTimeUtil.format(endTime, DatePattern.UTC_SIMPLE_PATTERN) + "+08:00")
                    .setTimeZone("Asia/Shanghai");

            PatchEventRequest.PatchEventRequestStart start = new PatchEventRequest.PatchEventRequestStart()
                    .setDateTime(LocalDateTimeUtil.format(startTime, DatePattern.UTC_SIMPLE_PATTERN) + "+08:00")
                    .setTimeZone("Asia/Shanghai");
            // 添加参与人
            PatchEventRequest.PatchEventRequestAttendees attendees = new PatchEventRequest.PatchEventRequestAttendees()
                    .setId(hostDingUnionId)
                    .setIsOptional(false);

            Map<String, String> extraMap = new HashMap<>();
            extraMap.put("noChatNotification", "false");
            extraMap.put("noPushNotification", "false");
            // 创建会议
            com.aliyun.dingtalkcalendar_1_0.models.PatchEventRequest createEventRequest = new com.aliyun.dingtalkcalendar_1_0.models.PatchEventRequest()
                    .setId(eventId)
                    .setSummary(theme)
                    .setDescription(description)
                    .setStart(start)
                    .setEnd(end)
                    .setExtra(extraMap)
                    .setIsAllDay(false)
                    .setAttendees(Collections.singletonList(attendees))
                    .setLocation(locationCfg)
                    .setAttendees(joinDingUnionIdList.stream().map(item -> new PatchEventRequest.PatchEventRequestAttendees()
                            .setId(item)
                            .setIsOptional(false)).toList())
                    .setReminders(
                            reamTimeList.stream().map(item -> new PatchEventRequest.PatchEventRequestReminders()
                                    .setMethod("dingtalk")
                                    .setMinutes(item)).toList());

            PatchEventResponse patchEventResponse = client.patchEventWithOptions(hostDingUnionId, "primary", eventId, createEventRequest, createEventHeaders, new com.aliyun.teautil.models.RuntimeOptions());
            return patchEventResponse.getBody().getId();
        } catch (Exception e) {
            e.printStackTrace();
            log.error("日程更新失败 {}", theme);
        }
        return null;
    }

    /**
     * 添加日程参与者
     *
     * @param eventId         事件ID
     * @param hostDingUnionId 主持人
     * @param addUnionIdList  添加人列表
     * @return
     */
    public String addCalendarsUser(String eventId, String hostDingUnionId, List<String> addUnionIdList) {
        try {
            // 获取access_token
            String accessToken = getAccessToken();
            com.aliyun.dingtalkcalendar_1_0.Client client = createCalendarsClient();
            com.aliyun.dingtalkcalendar_1_0.models.AddAttendeeHeaders addAttendeeHeaders = new com.aliyun.dingtalkcalendar_1_0.models.AddAttendeeHeaders();
            addAttendeeHeaders.xAcsDingtalkAccessToken = accessToken;

            List<AddAttendeeRequest.AddAttendeeRequestAttendeesToAdd> attendeesToAdd = addUnionIdList.stream().map(item -> new AddAttendeeRequest.AddAttendeeRequestAttendeesToAdd()
                    .setId(item)
                    .setIsOptional(false)).toList();
            com.aliyun.dingtalkcalendar_1_0.models.AddAttendeeRequest addAttendeeRequest = new com.aliyun.dingtalkcalendar_1_0.models.AddAttendeeRequest()
                    .setAttendeesToAdd(attendeesToAdd);
            client.addAttendeeWithOptions(hostDingUnionId, "primary", eventId, addAttendeeRequest, addAttendeeHeaders, new com.aliyun.teautil.models.RuntimeOptions());
        } catch (Exception e) {
            e.printStackTrace();
            log.error("添加日程参与者失败 {}", eventId);

        }
        return null;
    }

    /**
     * 删除日程参与者
     *
     * @param eventId           事件ID
     * @param hostDingUnionId   主持人
     * @param removeUnionIdList 移除人列表
     * @return
     */
    public String removeCalendarsUser(String eventId, String hostDingUnionId, List<String> removeUnionIdList) {
        try {
            // 获取access_token
            String accessToken = getAccessToken();
            com.aliyun.dingtalkcalendar_1_0.Client client = createCalendarsClient();
            com.aliyun.dingtalkcalendar_1_0.models.RemoveAttendeeHeaders addAttendeeHeaders = new com.aliyun.dingtalkcalendar_1_0.models.RemoveAttendeeHeaders();
            addAttendeeHeaders.xAcsDingtalkAccessToken = accessToken;
            List<RemoveAttendeeRequest.RemoveAttendeeRequestAttendeesToRemove> attendeesToRemove = removeUnionIdList.stream().map(item -> new RemoveAttendeeRequest.RemoveAttendeeRequestAttendeesToRemove()
                    .setId(item)).toList();
            com.aliyun.dingtalkcalendar_1_0.models.RemoveAttendeeRequest addAttendeeRequest = new com.aliyun.dingtalkcalendar_1_0.models.RemoveAttendeeRequest()
                    .setAttendeesToRemove(attendeesToRemove);
            client.removeAttendeeWithOptions(hostDingUnionId, "primary", eventId, addAttendeeRequest, addAttendeeHeaders, new com.aliyun.teautil.models.RuntimeOptions());
        } catch (Exception e) {
            e.printStackTrace();
            log.error("删除日程参与者失败 {}", eventId);
        }
        return null;
    }

    /**
     * 取消指定钉钉用户的日程事件
     *
     * @param hostDingUnionId 主办者的钉钉unionId，用于标识日程所有者
     * @param eventId         需要取消的日程事件唯一标识
     * @return boolean 操作结果：true表示请求成功（注意：返回true仅表示请求发送成功，不代表服务端实际处理结果）
     */
    public boolean cancelCalendarsEvents(String hostDingUnionId, String eventId) {
        try {
            // 获取access_token
            String accessToken = getAccessToken();
            com.aliyun.dingtalkcalendar_1_0.Client client = createCalendarsClient();
            com.aliyun.dingtalkcalendar_1_0.models.DeleteEventHeaders createEventHeaders = new com.aliyun.dingtalkcalendar_1_0.models.DeleteEventHeaders();
            createEventHeaders.xAcsDingtalkAccessToken = accessToken;
            client.deleteEventWithOptions(hostDingUnionId, "primary", eventId, createEventHeaders, new com.aliyun.teautil.models.RuntimeOptions());
            return true;
        } catch (Exception e) {
            log.error("日程删除失败 {}", eventId);
        }
        return false;
    }


    public static void main(String[] args_) throws Exception {
        DingDingUtil dingDingUtil = new DingDingUtil();
        // dingDingUtil.callbackUrl();
//        dingDingUtil.removeCalendarsUser("bnIvT3BMQjI2cHZHeTdYSjVaUTB0dz09","AwFDTSE3iPk4yPff1CXGckAiEiE",Arrays.asList("hZVdcwCktRtcFw6aTbgkYQiEiE"));
//        dingDingUtil.getOaWorkflowList("PROC-4C1502D7-B676-4869-9B01-AD9D84D4B5FB", LocalDateTime.now().minusMonths(1), LocalDateTime.now());
//        dingDingUtil.getProcessInstance("dJvBOE9KRxiwHZuKp8WeJw08561750734854");
    }

    public static com.aliyun.dingtalktodo_1_0.Client createClient() throws Exception {
        com.aliyun.teaopenapi.models.Config config = new com.aliyun.teaopenapi.models.Config();
        config.protocol = "https";
        config.regionId = "central";
        return new com.aliyun.dingtalktodo_1_0.Client(config);
    }

    public static void main3(String[] args_) throws Exception {

        DingDingUtil dingDingUtil = new DingDingUtil();
        com.aliyun.dingtalkim_1_0.Client client = dingDingUtil.createKimClient();

        Map<String, String> cardParamMap = new HashMap<>();
        cardParamMap.put("meeting_title", "11");
        cardParamMap.put("outId", IdUtil.getSnowflakeNextIdStr());

        dingDingUtil.sendCardMessage(cardParamMap, Collections.singletonList("012366631420944375"), "3376c628-a94c-4b56-b60a-526a9b9c39fb.schema");


        UpdateInteractiveCardHeaders updateInteractiveCardHeaders = new UpdateInteractiveCardHeaders();
        updateInteractiveCardHeaders.xAcsDingtalkAccessToken = dingDingUtil.getAccessToken();

        UpdateInteractiveCardRequest.UpdateInteractiveCardRequestCardOptions cardOptions = new UpdateInteractiveCardRequest.UpdateInteractiveCardRequestCardOptions()
                .setUpdateCardDataByKey(false)
                .setUpdatePrivateDataByKey(true);
        java.util.Map<String, String> privateDataValueKeyCardParamMap = TeaConverter.buildMap(
                new TeaPair("meeting_title", "22222")
                // new TeaPair("status", "测试1111"),
                // new TeaPair("statusImage", ProcessStatusEnum.COMPLETED.imageName())
        );
        PrivateDataValue privateDataValueKey = new PrivateDataValue()
                .setCardParamMap(privateDataValueKeyCardParamMap);

        Map<String, PrivateDataValue> privateData = new HashMap<>();
        privateData.put("privateDataValueKey", privateDataValueKey);

        java.util.Map<String, String> cardDataCardParamMap = TeaConverter.buildMap(
                new TeaPair("meeting_title", "测试")
        );

        UpdateInteractiveCardRequest.UpdateInteractiveCardRequestCardData cardData = new UpdateInteractiveCardRequest.UpdateInteractiveCardRequestCardData()
                .setCardParamMap(cardDataCardParamMap);

        UpdateInteractiveCardRequest updateInteractiveCardRequest = new UpdateInteractiveCardRequest()
                .setOutTrackId(cardParamMap.get("outId"))
                // .setPrivateData(privateData)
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
    }


    public static void main4(String[] args_) throws Exception {
        DingDingUtil dingDingUtil = new DingDingUtil();
        com.aliyun.dingtalktodo_1_0.Client client = dingDingUtil.createClient();

        com.aliyun.dingtalktodo_1_0.models.CreateTodoTaskHeaders createPersonalTodoTaskHeaders = new com.aliyun.dingtalktodo_1_0.models.CreateTodoTaskHeaders();
        createPersonalTodoTaskHeaders.xAcsDingtalkAccessToken = dingDingUtil.getAccessToken();
        com.aliyun.dingtalktodo_1_0.models.CreateTodoTaskRequest.CreateTodoTaskRequestNotifyConfigs notifyConfigs = new com.aliyun.dingtalktodo_1_0.models.CreateTodoTaskRequest.CreateTodoTaskRequestNotifyConfigs()
                .setDingNotify("1");

        CreateTodoTaskRequest.CreateTodoTaskRequestContentFieldList contentFieldList0 = new CreateTodoTaskRequest.CreateTodoTaskRequestContentFieldList();
        CreateTodoTaskRequest.CreateTodoTaskRequestDetailUrl detailUrl = new CreateTodoTaskRequest.CreateTodoTaskRequestDetailUrl()
                .setAppUrl("https://www.dingtalk.com")
                .setPcUrl("https://www.dingtalk.com");
        CreateTodoTaskRequest createTodoTaskRequest = new CreateTodoTaskRequest()
                .setOperatorId("iPiS9PothVDiio6hQ0leLCOLgiEiE")
                .setSourceId(IdUtil.getSnowflakeNextIdStr())
                .setSubject("应用可以调用该接口发起一个钉钉待办任务应用可以调用该接口发起一个钉钉待办任务")
                .setCreatorId("iPiS9PothVDiio6hQ0leLCOLgiEiE")
                .setDescription("应用可以调用该接口发起一个钉钉待办任务，该待办事项会出现在钉钉客户端“待办”页面，需要注意的是，通过开放接口发起的待办，目前仅支持直接跳转ISV应用详情页（ISV在调该接口时需传入自身应用详情页链接）。")
                .setDueTime(1744798756000L)
                .setExecutorIds(java.util.Arrays.asList(
                        "hZVdcwCktRtcFw6aTbgkYQiEiE"
                ))
                .setParticipantIds(java.util.Arrays.asList(
                        "hZVdcwCktRtcFw6aTbgkYQiEiE"
                ))
                .setDetailUrl(detailUrl)
                .setContentFieldList(java.util.Arrays.asList(
                        contentFieldList0
                ))
                .setIsOnlyShowExecutor(true)
                .setPriority(20)
                .setNotifyConfigs(notifyConfigs);

        CreateTodoTaskRequest.CreateTodoTaskRequestDetailUrl createTodoTaskRequestDetailUrl = new CreateTodoTaskRequest.CreateTodoTaskRequestDetailUrl();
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
                .setNotifyConfigs(notifyConfigs);
        try {
            // client.createTodoTaskWithOptions("hZVdcwCktRtcFw6aTbgkYQiEiE",createPersonalTodoTaskRequest, createPersonalTodoTaskHeaders, new com.aliyun.teautil.models.RuntimeOptions());
            //
            client.createTodoTaskWithOptions("hZVdcwCktRtcFw6aTbgkYQiEiE", createTodoTaskRequest, createPersonalTodoTaskHeaders, new RuntimeOptions());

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
     * 使用 Token 初始化账号Client
     *
     * @return Client
     * @throws Exception
     */
    public static com.aliyun.dingtalkworkflow_1_0.Client createWorkflow_1Client() throws Exception {
        com.aliyun.teaopenapi.models.Config config = new com.aliyun.teaopenapi.models.Config();
        config.protocol = "https";
        config.regionId = "central";
        return new com.aliyun.dingtalkworkflow_1_0.Client(config);
    }

    public List<String> getOaWorkflowList(String processCode, LocalDateTime startTime, LocalDateTime endTime) {
        List<String> processIdList = new ArrayList<>();
        try {
            getOaWorkflowList(processCode, startTime, endTime, 0L, processIdList);
        } catch (Exception e) {
            log.error("getOaWorkflowList ERROR", e);
        }
        return processIdList;
    }

    public void getOaWorkflowList(String processCode, LocalDateTime startTime, LocalDateTime endTime, Long nextToken, List<String> processIdList) throws Exception {
        com.aliyun.dingtalkworkflow_1_0.Client client = createWorkflow_1Client();
        com.aliyun.dingtalkworkflow_1_0.models.ListProcessInstanceIdsHeaders listProcessInstanceIdsHeaders = new com.aliyun.dingtalkworkflow_1_0.models.ListProcessInstanceIdsHeaders();
        listProcessInstanceIdsHeaders.xAcsDingtalkAccessToken = getAccessToken();

        com.aliyun.dingtalkworkflow_1_0.models.ListProcessInstanceIdsRequest listProcessInstanceIdsRequest = new com.aliyun.dingtalkworkflow_1_0.models.ListProcessInstanceIdsRequest()
                .setProcessCode(processCode)
                .setStartTime(DateUtil.getUnixTime(startTime))
                .setEndTime(DateUtil.getUnixTime(endTime))
                .setNextToken(nextToken)
                .setMaxResults(20L);
        try {
            ListProcessInstanceIdsResponse response = client.listProcessInstanceIdsWithOptions(listProcessInstanceIdsRequest, listProcessInstanceIdsHeaders, new com.aliyun.teautil.models.RuntimeOptions());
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

    public void getProcessInstance(String processInstanceId) throws Exception {
        com.aliyun.dingtalkworkflow_1_0.Client client = createWorkflow_1Client();
        com.aliyun.dingtalkworkflow_1_0.models.GetProcessInstanceHeaders getProcessInstanceHeaders = new com.aliyun.dingtalkworkflow_1_0.models.GetProcessInstanceHeaders();
        getProcessInstanceHeaders.xAcsDingtalkAccessToken = getAccessToken();
        com.aliyun.dingtalkworkflow_1_0.models.GetProcessInstanceRequest getProcessInstanceRequest = new com.aliyun.dingtalkworkflow_1_0.models.GetProcessInstanceRequest()
                .setProcessInstanceId(processInstanceId);
        try {
            GetProcessInstanceResponse instanceResponse = client.getProcessInstanceWithOptions(getProcessInstanceRequest, getProcessInstanceHeaders, new com.aliyun.teautil.models.RuntimeOptions());
            GetProcessInstanceResponseBody.GetProcessInstanceResponseBodyResult responseBodyResult = instanceResponse.getBody().getResult();
            responseBodyResult.getApproverUserIds();
            log.info("{}",JacksonUtil.toJsonString(responseBodyResult));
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