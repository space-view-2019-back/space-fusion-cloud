package com.ht.cloud.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.*;
import com.ht.cloud.model.bo.hy.ReqFilePush;
import com.ht.cloud.model.dto.HyPlanAppNotifyDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.ht.cloud.model.enums.TaskAddTypeEnum;
import com.ht.cloud.model.enums.TaskNotifyTypeEnum;
import com.ht.cloud.model.enums.TaskStatusEnum;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SatCustomized23FeignService;
import com.ht.cloud.utils.*;
import com.sf.core.annotation.SatPermission;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.JacksonUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 供应商接口
 */
@Tag(name = "providerController", description = "提供供应商相关的通知、任务管理、资源申请等功能")
@SatPermission(apiDesc = "供应商接口")
@RestController
@Slf4j
@RequestMapping("/provider")
public class ProviderController {

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBProviderService providerService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBStationService stationService;

    @Autowired
    private SatCustomized23FeignService satCustomized23FeignService;

    @Autowired
    private IBProviderServiceNotifyService providerServiceNotifyService;

    @Autowired
    private IBSecretkeyService secretkeyService;

    @Autowired
    private IBDataTransmissionTaskService dataTransmissionTaskService;

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    /**
     * 文件推送到达通知接口
     */
    @Operation(summary = "文件推送到达通知", description = "供应商调用此接口通知文件推送到达，触发FTP文件扫描")
    @SatPermission(apiDesc = "文件推送到达通知")
    @PostMapping(value = "/filePush/notify")
    public CommonResponse<Boolean> filePushNotify(@RequestParam String satelliteCatlogNum,
                                                  @RequestParam String fileName, @RequestParam Long fileSize, @RequestParam String filePath,
                                                  @RequestParam String md5) {
        log.info("customized 通知扫描FTP satelliteCatlogNum#{},fileName#{},fileSize#{},filePath#{},md5#{}", satelliteCatlogNum, fileName, fileSize, filePath, md5);
        try {
            satCustomized23FeignService.ftpFileScan();
        } catch (Exception e) {
            log.info(e.getMessage(), e);
        }
        return CommonResponse.success();
    }


    /**
     * 密钥更换
     */
    @Operation(summary = "密钥更换通知", description = "供应商通知密钥更换，系统会根据日期查找对应的密钥并更新到Redis")
    @SatPermission(apiDesc = "密钥更换")
    @PostMapping(value = "/secretKeyChange/notify")
    public CommonResponse<Object> secretKeyChangeNotify(String dateTime) {
        log.info("customized 通知更换密钥{}", dateTime);
        if (StringUtils.isEmpty(dateTime)) {
            return CommonResponse.error("日期不能为空！！");
        }
        try {
            LocalDateTime queryDate = LocalDateTimeUtil.parse(dateTime, "yyyy-MM-dd");
            BProvider provider = providerService.lambdaQuery().eq(BProvider::getEnName, "HuanYu").one();
            BSecretkey dbKey = secretkeyService.lambdaQuery().eq(BSecretkey::getEffectiveTime, queryDate).eq(BSecretkey::getIsEffect, true).one();
            if (null == dbKey) {
                return CommonResponse.error("当前日期无匹配密钥，请检查。。");
            }
            SecretKey keyInfo = new SecretKey(dbKey.getSecretkey());
            redisService.hSet(SatRedisGlobalConstant.HASH_SMC_INFORMATION_SECRET_KEY_PROVIDER_ID, provider.getId().toString(), JacksonUtil.toJsonString(keyInfo));
        } catch (Exception e) {
            return CommonResponse.error("日期格式错误！！");
        }
        return CommonResponse.success();
    }

    /**
     * 通知圈次开始
     */
    @Operation(summary = "通知圈次开始", description = "接收23所通知，查找并启动指定卫星的圈次指令队列")
    @SatPermission(apiDesc = "通知圈次开始")
    @PostMapping(value = "/notify/telemetryPlan/start")
    public CommonResponse<Object> notifyTelemetryPlanStart(Long satelliteId) {
        log.info("接收23所通知，查找圈次开始，卫星ID#{}", satelliteId);
        if (ObjectUtil.isEmpty(satelliteId)) {
            log.error("卫星ID不能为空");
            return CommonResponse.error("卫星ID不能为空");
        }
        LocalDateTime now = DateUtil.nowWithoutMillisecond();
        /* 找圈次 */
        List<BTelemetryPlan> plans = ServiceUtil.instance.getTelemetryPlanService().lambdaQuery()
                .eq(BTelemetryPlan::getSatelliteId, satelliteId)
                .ge(BTelemetryPlan::getScheduledStartTime, now.minusMinutes(15))
                .le(BTelemetryPlan::getScheduledEndTime, now.plusMinutes(15))
                .isNull(BTelemetryPlan::getActualEndTime)
                .eq(BTelemetryPlan::getStatus, TaskStatusEnum.NORMAL.getStatus())
                .orderByAsc(BTelemetryPlan::getScheduledStartTime).list();
        if (CollectionUtil.isEmpty(plans)) {
            log.error("未匹配到圈次....");
            return CommonResponse.error("未匹配到圈次");
        }
        BTelemetryPlan sendPlan = plans.get(0);
        BStation staInfo = stationService.lambdaQuery().eq(BStation::getId, sendPlan.getSendStationId()).one();
        if (ObjectUtil.isEmpty(staInfo)) {
            log.error("圈次#{},未配置指令发送站", sendPlan.getId());
            return CommonResponse.error("圈次未配置指令发送站");
        }
        if (ObjectUtil.isEmpty(staInfo.getProviderId())) {
            log.error("站点#{}信息配置错误", staInfo.getId());
            return CommonResponse.error("站点信息配置错误");
        }
        InstructionQueueMessage queueMessage = new InstructionQueueMessage(staInfo.getProviderId(), sendPlan.getId(), satelliteId);
        String stationKey = String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_RECEIVE_STATION, queueMessage.getSatelliteId());
        String notifyKey = String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_23DATA_TRANS_NOTIFY, satelliteId);

        redisService.set(notifyKey, JacksonUtil.toJsonString(queueMessage));
        redisService.set(stationKey.concat("lock"), staInfo.getProviderId());
        redisService.set(stationKey.concat("send"), staInfo.getBitMark());
        /* 通知指令微服务，开始执行指令队列 */
        ServiceUtil.instance.getRocketMQService().asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_INSTRUCTION_STATUS_MSG, queueMessage);
        log.info("接口执行指令队列：卫星ID#{},ProviderID#{} 圈次指令Id#{},已推送至MQ", satelliteId, staInfo.getProviderId(), sendPlan.getCode());
        return CommonResponse.success();
    }

    /**
     * 资源申请通知
     */
    @Operation(summary = "资源申请确认通知", description = "接收供应商的资源申请结果通知，更新测控任务或数传任务状态，并推送钉钉通知")
    @SatPermission(apiDesc = "资源申请通知")
    @PostMapping(value = "/confirmApplication")
    public CommonResponse<?> confirmApplication(@RequestBody @Valid HyPlanAppNotifyDTO appNotifyDTO) {
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            // 异常，设置圈次为取消，并增加异常日志，推送钉钉通知
            BTelemetryPlan telemetryPlan = telemetryPlanService.getById(appNotifyDTO.getApplicationId());

            String dingMessage = null, errorMsg = null;
            Long satelliteId = null;
            // 按测控处理
            if (ObjectUtil.isNotNull(telemetryPlan)) {
                dingMessage = String.format("测控任务：%s", telemetryPlan.getCode());
                satelliteId = telemetryPlan.getSatelliteId();
                if (!appNotifyDTO.getStatus()) {
                    errorMsg = "=>> 寰宇拒绝资源申请，原因为：" + appNotifyDTO.getDescription();
                    telemetryPlanService.lambdaUpdate().eq(BTelemetryPlan::getId, appNotifyDTO.getApplicationId())
                            .set(BTelemetryPlan::getStatus, 2)
                            .set(BTelemetryPlan::getDutyLog, telemetryPlan.getDutyLog() + errorMsg)
                            .update();
                }
            } else {
                // 按数传处理
                BDataTransmissionTask dataTransmissionTask = dataTransmissionTaskService.getById(appNotifyDTO.getApplicationId());
                if (ObjectUtil.isNotNull(dataTransmissionTask)) {
                    dingMessage = String.format("数传任务：%s", telemetryPlan.getCode());
                    satelliteId = telemetryPlan.getSatelliteId();
                    if (!appNotifyDTO.getStatus()) {
                        errorMsg = "=>> 寰宇拒绝资源申请，原因为：" + appNotifyDTO.getDescription();
                        dataTransmissionTaskService.lambdaUpdate().eq(BDataTransmissionTask::getId, appNotifyDTO.getApplicationId())
                                .set(BDataTransmissionTask::getStatus, 2)
                                .set(BDataTransmissionTask::getDutyLog, dataTransmissionTask.getDutyLog() + errorMsg)
                                .update();
                    }

                }
            }
            if (ObjectUtil.isNotNull(satelliteId)) {
                BSatellite satellite = satelliteService.getById(satelliteId);
                DingTalkMessage dingMsg = new DingTalkMessage(telemetryPlan.getSatelliteId(), "8511-寰宇计划资源申请通知-" + satellite.getCnName(),
                        dingMessage + ":" + (StrUtil.isNotBlank(errorMsg) ? errorMsg : "资源申请成功"), DingTalkLogEnum.PLAN_STATION_HY_APP);
                ServiceUtil.instance.getRocketMQService().asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(dingMsg.getSatelliteId())), dingMsg);
            }
        });
        return CommonResponse.success();
    }

    /**
     * 文件推送通知
     */
    @Operation(summary = "文件推送通知（推送至供应商）", description = "向供应商推送文件到达通知")
    @SatPermission(apiDesc = "文件推送通知")
    @PostMapping(value = "/info/filePush/notify")
    public CommonResponse<Boolean> infoFilePushNotify(@RequestBody List<ReqFilePush> pushList) {
        if (CollectionUtil.isEmpty(pushList)) {
            return CommonResponse.success();
        }
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            Map<String, BProviderServiceNotify> serviceMap = new HashMap<>();
//            List<SServiceLog> logList = new ArrayList<>();
            for (ReqFilePush push : pushList) {
                String key = push.getFunCode().concat(push.getProviderId().toString());
                BProviderServiceNotify service = serviceMap.get(key);
                if (null == service) {
                    service = providerServiceNotifyService.lambdaQuery().eq(BProviderServiceNotify::getProviderId, push.getProviderId())
                            .eq(BProviderServiceNotify::getFunCode, push.getFunCode()).one();
                    if (null == service) {
                        continue;
                    }
                }
                String resultInfo = SatHttpUtil.execute(service, push, String.class);
                log.info(resultInfo);
//              logList.add(ServiceLogUtil.getLogInfo(ServiceLogTypeEnum.INFORMATION_API_PUSH, new HttpMessage(service, push, resultInfo), 0L,0L));
            }
//            ServiceUtil.util.rocketMQService.asyncSendOrderly(RocketMQGlobalConstant.TOPIC_SERVICE_LOG_MSG, logList);
        });
        return CommonResponse.success();
    }

    /**
     * 任务通知
     */
    @Operation(summary = "任务通知", description = "接收供应商的任务通知，支持添加、更新、取消测控任务和数传任务")
    @SatPermission(apiDesc = "任务通知")
    @PostMapping(value = "/notifyTasks")
    public CommonResponse<Boolean> notifyTasks(@Valid @RequestBody NotifyTasks reqEty) {
        log.info("notifyTasks 參數==》》 {}", JacksonUtil.toJsonString(reqEty));
        Long curLoginId = StpUtil.getLoginIdAsLong();
        Set<String> satCodeSet = reqEty.getTasks().stream().map(item -> item.getSatelliteCode()).collect(Collectors.toSet());
        Set<String> stationCodeSet = reqEty.getTasks().stream().map(item -> item.getStationCode().replaceAll("0x", StrUtil.EMPTY)).collect(Collectors.toSet());
        Map<String, BSatellite> satelliteMap = satelliteService.getSatelliteAutoListHY();
        Map<String, Long> stationMap = stationService.lambdaQuery().in(BStation::getBitMark, stationCodeSet).eq(BStation::getProviderId, 3L).list().stream().collect(Collectors.toMap(BStation::getBitMark, BStation::getId, (v1, v2) -> v1));
        for (String checkSateCode : satCodeSet) {
            if (!satelliteMap.containsKey(checkSateCode)) {
                return CommonResponse.error("存在错误【卫星】:" + checkSateCode);
            }
        }
        if (CollectionUtil.isEmpty(stationMap)
                || stationCodeSet.size() != stationMap.keySet().size()) {
            log.info("{} 存在错误【站点】{}", stationCodeSet, stationMap.keySet());
            return CommonResponse.error("存在错误【站点】");
        }

        boolean isNeedCheckSize = !TaskNotifyTypeEnum.ADD.equals(reqEty.getType());
        List<NotifyTaskDetail> tasks = reqEty.getTasks();
        List<Long> checkTransIdList = tasks.stream().filter(item -> TaskAddTypeEnum.DATA_TRANSMISSION.equals(item.getType())
                || TaskAddTypeEnum.DATA_TRANSMISSION_TEST.equals(item.getType())).map(item -> item.getId()).collect(Collectors.toList());

        List<Long> checkPlanIdList = tasks.stream().filter(item -> TaskAddTypeEnum.TELEMETRY_PLAN.equals(item.getType())
                || TaskAddTypeEnum.TELEMETRY_PLAN_TEST.equals(item.getType())).map(item -> item.getId()).collect(Collectors.toList());

        Map<Long, BDataTransmissionTask> dataTransmissionTaskMap = null;
        Map<Long, BTelemetryPlan> telemetryPlanMap = null;
        if (CollectionUtil.isNotEmpty(checkTransIdList)) {
            dataTransmissionTaskMap = dataTransmissionTaskService.lambdaQuery().in(BDataTransmissionTask::getId, checkTransIdList).list().stream().collect(Collectors.toMap(item -> item.getId(), e -> e, (v1, v2) -> v1));
            if (isNeedCheckSize && (CollectionUtil.isEmpty(dataTransmissionTaskMap)
                    || checkTransIdList.size() != dataTransmissionTaskMap.keySet().size())) {
                log.info("{}【数传】调整/取消存在错误ID {}", JacksonUtil.toJsonString(checkTransIdList), dataTransmissionTaskMap.keySet());
                return CommonResponse.error("{}【数传】调整/取消存在错误ID {}");
            } else if (!isNeedCheckSize && CollectionUtil.isNotEmpty(dataTransmissionTaskMap)) {
                log.info("{}【数传】已存在 {}", JacksonUtil.toJsonString(checkTransIdList), dataTransmissionTaskMap.keySet());
                return CommonResponse.error("【数传】已存在:" + JacksonUtil.toJsonString(dataTransmissionTaskMap.keySet()));
            }
        }
        if (CollectionUtil.isNotEmpty(checkPlanIdList)) {
            telemetryPlanMap = telemetryPlanService.lambdaQuery().in(BTelemetryPlan::getId, checkPlanIdList).isNull(BTelemetryPlan::getActualStartTime).list().stream().collect(Collectors.toMap(item -> item.getId(), e -> e, (v1, v2) -> v1));
            if (isNeedCheckSize && (CollectionUtil.isEmpty(telemetryPlanMap)
                    || checkPlanIdList.size() != telemetryPlanMap.keySet().size())) {
                log.info("{}【测控】调整/取消存在错误ID {}", JacksonUtil.toJsonString(checkTransIdList), telemetryPlanMap.keySet());
                return CommonResponse.error("【测控】调整/取消存在错误ID");
            } else if (!isNeedCheckSize && CollectionUtil.isNotEmpty(telemetryPlanMap)) {
                log.info("{}【测控】已存在 {}", JacksonUtil.toJsonString(checkTransIdList), telemetryPlanMap.keySet());
                return CommonResponse.error("【测控】已存在:" + JacksonUtil.toJsonString(telemetryPlanMap.keySet()));
            }
        }

        switch (reqEty.getType()) {
            case ADD:
                addNotifyTasks(reqEty, satelliteMap, stationMap, reqEty.getTasks(), curLoginId);
                break;
            case UPDATE:
                updateNotifyTasks(reqEty, satelliteMap, stationMap, telemetryPlanMap, dataTransmissionTaskMap, reqEty.getTasks(), curLoginId);
                break;
            case CANCEL:
                cancelNotifyTasks(dataTransmissionTaskMap, telemetryPlanMap, curLoginId);
                break;
        }
        return CommonResponse.success();
    }

    /**
     * 取消任务通知
     */
    private void cancelNotifyTasks(Map<Long, BDataTransmissionTask> dataTransmissionTaskMap, Map<Long, BTelemetryPlan> telemetryPlanMap, Long curLoginId) {
        if (CollectionUtil.isNotEmpty(telemetryPlanMap)) {
            log.info("刪除測控任務 {}", telemetryPlanMap.keySet());
            telemetryPlanMap.values().forEach(item -> {
                sendDingNotify(item.getCode(), item.getSatelliteId(), "【测控】", TaskNotifyTypeEnum.CANCEL);
            });
            telemetryPlanService.lambdaUpdate().in(BTelemetryPlan::getId, telemetryPlanMap.keySet()).remove();
//            satBasicFeignService.saveScheduleJob(SaveAutoJobDto.builder()
//                    .curUserId(curLoginId)
//                    .planDataMap(telemetryPlanMap.values().stream().collect(Collectors.groupingBy(BTelemetryPlan::getSatelliteId)))
//                    .build());

        }
        if (CollectionUtil.isNotEmpty(dataTransmissionTaskMap)) {
            dataTransmissionTaskMap.values().forEach(item -> {
                sendDingNotify(item.getCode(), item.getSatelliteId(), "【数传】", TaskNotifyTypeEnum.CANCEL);
            });
            log.info("刪除數傳任務 {}", dataTransmissionTaskMap.keySet());
            dataTransmissionTaskService.lambdaUpdate().in(BDataTransmissionTask::getId, dataTransmissionTaskMap.keySet()).remove();
        }
    }

    /**
     * 发送钉钉通知
     */
    private void sendDingNotify(String code, Long satelliteId, String type, TaskNotifyTypeEnum notifyType) {
        StringBuffer msgData = new StringBuffer();
        msgData.append(MarkdownUtil.generateBoldContent(type));
        msgData.append("\n\n").append("> 任务代号：").append(code);
        DingTalkMessage dingMsg = new DingTalkMessage(satelliteId, "HY任务推送-" + notifyType.getDesc(),
                msgData.toString(), DingTalkLogEnum.HY_TASK_PUSH);
        ServiceUtil.instance.getRocketMQService().asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(dingMsg.getSatelliteId())), dingMsg);
    }

    /**
     * 更新任务通知
     */
    private void updateNotifyTasks(NotifyTasks reqEty, Map<String, BSatellite> satelliteMap, Map<String, Long> stationMap,
                                   Map<Long, BTelemetryPlan> telemetryPlanMap, Map<Long, BDataTransmissionTask> dataTransmissionTaskMap,
                                   List<NotifyTaskDetail> tasks, Long curLoginId) {
        List<BTelemetryPlan> addPlanList = new ArrayList<>();
        List<BDataTransmissionTask> addTransList = new ArrayList<>();
        tasks.forEach(item -> {
            item.setStationCode(item.getStationCode().replaceAll("0x", StrUtil.EMPTY));
            BSatellite satellite = satelliteMap.get(item.getSatelliteCode());
            String code = String.format("%s_%s", satellite.getEnName(), DateUtil.format(item.getStartTime(), "yyMMddHHmm"));
            Long duration = LocalDateTimeUtil.between(item.getStartTime(), item.getEndTime(), ChronoUnit.SECONDS);
            Long stationId = stationMap.getOrDefault(item.getStationCode(), 0L);
            StringBuffer msgData = new StringBuffer();
            // 数传
            if (TaskAddTypeEnum.DATA_TRANSMISSION.equals(item.getType())
                    || TaskAddTypeEnum.DATA_TRANSMISSION_TEST.equals(item.getType())) {
                BDataTransmissionTask addTrans = dataTransmissionTaskMap.get(item.getId());
                BeanUtil.copyProperties(item, addTrans);
                addTrans.setScheduledEndTime(item.getEndTime());
                addTrans.setScheduledStartTime(item.getStartTime());
                addTrans.setSatelliteId(satellite.getId());
                addTrans.setStationId(stationId);
                addTrans.setIsTest(item.getType().getIsTest());
                addTrans.setCode(code);
                addTrans.setScheduledDuration(duration.intValue());
                addTrans.setUpdateTime(LocalDateTime.now());
                addTrans.setIsTest(item.getType().getIsTest());
                addTrans.setDescription(addTrans.getDescription() + "," + reqEty.getDescription());
                addTransList.add(addTrans);
                msgData.append(MarkdownUtil.generateBoldContent("【数传】"));
            } else {
                BTelemetryPlan addPlan = telemetryPlanMap.get(item.getId());
                BeanUtil.copyProperties(item, addPlan);
                addPlan.setScheduledEndTime(item.getEndTime());
                addPlan.setScheduledStartTime(item.getStartTime());
                addPlan.setSatelliteId(satellite.getId());
                addPlan.setReceiveStationId(stationId);
                addPlan.setSendStationId(stationId);
                addPlan.setIsTest(item.getType().getIsTest());
                addPlan.setDescription(addPlan.getDescription() + "," + reqEty.getDescription());
                addPlan.setUpdateTime(LocalDateTime.now());
                addPlan.setCode(code);
                msgData.append(MarkdownUtil.generateBoldContent("【测控】"));
                addPlanList.add(addPlan);
            }
            if (stationId < 1) {
                msgData.append("，未知地面站：").append(item.getSatelliteCode()).append(item.getStationName());
            }
            msgData.append("\n\n").append("> 任务代号：").append(code).append("描述：").append(reqEty.getDescription());
            DingTalkMessage dingMsg = new DingTalkMessage(satellite.getId(), "HY任务推送-调整" + satellite.getCnName(),
                    msgData.toString(), DingTalkLogEnum.HY_TASK_PUSH);
            ServiceUtil.instance.getRocketMQService().asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(dingMsg.getSatelliteId())), dingMsg);
        });
        if (CollectionUtil.isNotEmpty(addPlanList)) {
            telemetryPlanService.saveOrUpdateBatch(addPlanList);
//            satBasicFeignService.saveScheduleJob(SaveAutoJobDto.builder()
//                    .curUserId(curLoginId)
//                    .planDataMap(addPlanList.stream().collect(Collectors.groupingBy(BTelemetryPlan::getSatelliteId)))
//                    .build());
            log.info("更新測控任務 {}", addPlanList.size());
        }
        if (CollectionUtil.isNotEmpty(addTransList)) {
            dataTransmissionTaskService.saveOrUpdateBatch(addTransList);
            log.info("更新數傳任務 {}", addPlanList.size());
        }
    }

    /**
     * 添加任务通知
     */
    private void addNotifyTasks(NotifyTasks reqEty, Map<String, BSatellite> satelliteMap, Map<String, Long> stationMap, List<NotifyTaskDetail> tasks, Long curLoginId) {
        List<BTelemetryPlan> addPlanList = new ArrayList<>();
        List<BDataTransmissionTask> addTransList = new ArrayList<>();

        tasks.forEach(item -> {
            StringBuffer msgData = new StringBuffer();
            item.setStationCode(item.getStationCode().replaceAll("0x", StrUtil.EMPTY));
            BSatellite satellite = satelliteMap.get(item.getSatelliteCode());
            String code = String.format("%s_%s", satellite.getEnName(), DateUtil.format(item.getStartTime(), "yyMMddHHmm"));
            Long duration = LocalDateTimeUtil.between(item.getStartTime(), item.getEndTime(), ChronoUnit.SECONDS);
            Long stationId = stationMap.getOrDefault(item.getStationCode(), 0L);
            // 数传
            if (TaskAddTypeEnum.DATA_TRANSMISSION.equals(item.getType())
                    || TaskAddTypeEnum.DATA_TRANSMISSION_TEST.equals(item.getType())) {
                BDataTransmissionTask addTrans = new BDataTransmissionTask();
                BeanUtil.copyProperties(item, addTrans);
                addTrans.setScheduledEndTime(item.getEndTime());
                addTrans.setScheduledStartTime(item.getStartTime());
                addTrans.setSatelliteId(satellite.getId());
                addTrans.setStationId(stationId);
                addTrans.setIsTest(item.getType().getIsTest());
                addTrans.setCode(code);
                addTrans.setIsTest(item.getType().getIsTest());
                addTrans.setDescription("寰宇数传：" + reqEty.getDescription());
                addTrans.setScheduledDuration(duration.intValue());
                addTrans.setUpdateTime(LocalDateTime.now());
                addTrans.setCreateTime(LocalDateTime.now());
                msgData.append(MarkdownUtil.generateBoldContent("【数传】"));
                addTransList.add(addTrans);
            } else {
                BTelemetryPlan addPlan = new BTelemetryPlan();
                BeanUtil.copyProperties(item, addPlan);
                addPlan.setScheduledEndTime(item.getEndTime());
                addPlan.setScheduledStartTime(item.getStartTime());
                addPlan.setSatelliteId(satellite.getId());
                addPlan.setReceiveStationId(stationId);
                addPlan.setSendStationId(stationId);
                addPlan.setIsTest(item.getType().getIsTest());
                addPlan.setCode(code);
                addPlan.setUpdateTime(LocalDateTime.now());
                addPlan.setDescription("寰宇圈次：" + reqEty.getDescription());
                msgData.append(MarkdownUtil.generateBoldContent("【测控】"));
                addPlanList.add(addPlan);
            }
            if (stationId < 1) {
                msgData.append("，未知地面站：").append(item.getStationName()).append("(").append(item.getStationCode()).append(")");
            }
            msgData.append("\n\n").append("> 任务代号：").append(code).append("描述：").append(reqEty.getDescription());
            DingTalkMessage dingMsg = new DingTalkMessage(satellite.getId(), "HY任务推送-添加" + satellite.getCnName(),
                    msgData.toString(), DingTalkLogEnum.HY_TASK_PUSH);
            ServiceUtil.instance.getRocketMQService().asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(dingMsg.getSatelliteId())), dingMsg);
        });
        if (CollectionUtil.isNotEmpty(addPlanList)) {
            log.info("添加測控任務 {}", addPlanList.size());
            telemetryPlanService.saveBatch(addPlanList);
//            satBasicFeignService.saveScheduleJob(SaveAutoJobDto.builder()
//                    .curUserId(curLoginId)
//                    .planDataMap(addPlanList.stream().collect(Collectors.groupingBy(BTelemetryPlan::getSatelliteId)))
//                    .build());
        }
        if (CollectionUtil.isNotEmpty(addTransList)) {
            log.info("添加數傳任務 {}", addTransList.size());
            dataTransmissionTaskService.saveBatch(addTransList);
        }

    }

    /**
     * 合并任务
     */
    @Operation(summary = "合并任务", description = "将多个测控圈次任务合并为一个任务")
    @SatPermission(apiDesc = "合并任务")
    @PostMapping(value = "/combineTasks")
    public CommonResponse<Object> combineTasks(@Valid @RequestBody CombineTasks reqEty) {
        log.info("combineTasks 參數==》》 {}", JacksonUtil.toJsonString(reqEty));
        BTelemetryPlan checkPlan = telemetryPlanService.getById(reqEty.getCombineId());
        if (ObjectUtil.isNotNull(checkPlan)) {
            log.info("【测控】合并圈次已存在");
            return CommonResponse.error("【测控】合并圈次已存在");
        }
        Map<Long, BTelemetryPlan> telemetryPlanMap = telemetryPlanService.lambdaQuery().in(BTelemetryPlan::getId, reqEty.getTaskIds()).isNull(BTelemetryPlan::getActualStartTime).list().stream().collect(Collectors.toMap(item -> item.getId(), e -> e, (v1, v2) -> v1));
        if (CollectionUtil.isEmpty(telemetryPlanMap)
                || reqEty.getTaskIds().size() != telemetryPlanMap.keySet().size()) {
            log.info("【测控】圈次存在错误ID");
            return CommonResponse.error("【测控】圈次存在错误ID");
        }
        List<BTelemetryPlan> telemetryPlans = telemetryPlanMap.values().stream().sorted(Comparator.comparing(BTelemetryPlan::getScheduledStartTime)).collect(Collectors.toList());
        BTelemetryPlan telemetryPlan = telemetryPlans.get(0);
        reqEty.getTaskIds().toArray(new Long[]{});
        return  CommonResponse.success();
//        return satBasicFeignService.combineTasks(telemetryPlan.getReceiveStationId(), telemetryPlan.getSendStationId(), reqEty.getTaskIds().toArray(new Long[]{}), reqEty.getCombineId());
    }

    /**
     * 拆分任务
     */
    @Operation(summary = "拆分任务", description = "将合并的测控圈次任务拆分为多个独立任务")
    @SatPermission(apiDesc = "拆分任务")
    @PostMapping(value = "/separateTasks")
    public CommonResponse<Object> separateTasks(@Valid @RequestBody SeparateTasks reqEty) {
        log.info("separateTasks 參數==》》 {}", JacksonUtil.toJsonString(reqEty));
        BTelemetryPlan telemetryPlan = telemetryPlanService.lambdaQuery()
                .eq(BTelemetryPlan::getId, reqEty.getCombineId())
                .isNull(BTelemetryPlan::getActualStartTime)
                .isNotNull(BTelemetryPlan::getMergeDetail).last(SatSystemGlobalConstant.LAST_ONE).one();
        if (ObjectUtil.isEmpty(telemetryPlan)) {
            log.info("【测控】圈次存在错误ID");
            return CommonResponse.error("【测控】圈次存在错误ID");
        }
        return  CommonResponse.success();
//        return satBasicFeignService.separateTasks(reqEty.getCombineId());
    }

}
