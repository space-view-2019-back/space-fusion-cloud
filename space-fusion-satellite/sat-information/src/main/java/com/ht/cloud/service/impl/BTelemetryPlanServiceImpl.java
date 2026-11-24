package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.dao.mapper.BTelemetryPlanMapper;
import com.ht.cloud.model.bo.*;
import com.ht.cloud.model.bo.quality.QualityInfoBo;
import com.ht.cloud.model.bo.quality.QualityTimeBo;
import com.ht.cloud.model.dto.SatelliteErrorMonitorDTO;
import com.ht.cloud.model.dto.algorithmCalc.OutsideCallBackParamDataDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.*;
import com.ht.cloud.model.vo.NettyMessage;
import com.ht.cloud.service.*;
import com.ht.cloud.utils.*;
import com.ht.cloud.utils.MarkdownUtil;
import com.ht.cloud.vo.FrameQualityTagVo;
import com.ht.cloud.vo.FrameQualityVo;
import com.ht.cloud.websocket.WebSocketSession;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2020-09-28
 */
@Slf4j
@Service
public class BTelemetryPlanServiceImpl extends ServiceImpl<BTelemetryPlanMapper, BTelemetryPlan> implements IBTelemetryPlanService {
    @Autowired
    private BTelemetryPlanMapper telemetryPlanMapper;
    @Autowired
    private IRedisService redisService;
    @Autowired
    private IBTaskDataService taskDataService;
    @Autowired
    private IBStationService stationService;
    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private ISTelemetryPlanLogService telemetryPlanLogService;

    @Override
    public List<BTelemetryPlan> queryStartTimeIsNullTelemetryPlan(Integer beforMinutes, Integer afterMinutes) {
        LocalDateTime endTime = LocalDateTime.now().plusMinutes(afterMinutes);
        LocalDateTime startTime = LocalDateTime.now().minusMinutes(beforMinutes);
        return telemetryPlanMapper.queryStartTimeIsNullTelemetryPlan(startTime, endTime);
    }

    /**
     * 卫星假出境，暂停指令发送
     *
     * @param planId 当前圈次ID
     */
    @Override
    public void suspendSendInstructions(Long planId, Long providerId, BSatellite satellite) {
        /* 通知指令微服务，暂停执行指令队列*/
        ServiceUtil.instance.getRocketMQService().asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_INSTRUCTION_STATUS_MSG, new InstructionQueueMessage(planId, ThreadStatusEnum.PAUSED));
        log.info("卫星ID {},圈次指令Id  {},已推送至MQ，等待暂停", satellite.getCnName(), planId);
    }

    @Override
    public void sendTelemetrySummary(String qualityInfo, BSatellite satellite, Long telemetryPlanId, LocalDateTime start, LocalDateTime end) {
        FrameQualityVo qualityVo = JacksonUtil.parseObject(qualityInfo, FrameQualityVo.class);
        if (CollectionUtil.isEmpty(qualityVo.getTimeList())) {
            return;
        }

        AtomicInteger rightCount = new AtomicInteger(0),
                emptyCount = new AtomicInteger(0);

        qualityVo.getRightList().forEach(rightCount::getAndAdd);
        qualityVo.getEmptyList().forEach(emptyCount::getAndAdd);
        Integer allTotalCount = rightCount.get() + emptyCount.get();

        StringBuffer content = new StringBuffer();
        content.append("#### " + telemetryPlanId + "圈次统计").append("\n\n")
                .append(MarkdownUtil.generateBoldContent("开始时间") + "  ").append(DateUtil.formatByDefault(start))
                .append("\n\n").append(MarkdownUtil.generateBoldContent("结束时间") + "  ")
                .append(DateUtil.formatByDefault(end)).append("\n\n");
        content.append(MarkdownUtil.generateBoldContent("总收到遥测帧") + "  ").append(allTotalCount).append("\n\n")
                .append("> 有效帧：").append(NumberUtil.percentage(rightCount, allTotalCount)).append("\n\n")
                .append("> 空帧：").append(NumberUtil.percentage(emptyCount, allTotalCount)).append("\n\n");
        /*过滤已经移除的，按更新时间，插入时间升序*/
        List<RTelemetryPlanInstruction> insLIst = ServiceUtil.instance.getTelemetryPlanInstructionService().lambdaQuery()
                .eq(RTelemetryPlanInstruction::getTelemetryPlanId, telemetryPlanId)
                .ne(RTelemetryPlanInstruction::getSendStatus, InstructionStatusEnum.REMOVE.getStatus())
                .orderByAsc(RTelemetryPlanInstruction::getUpdateTime)
                .orderByAsc(RTelemetryPlanInstruction::getInsertTime).list();
        if (CollectionUtil.isNotEmpty(insLIst)) {
            content.append(MarkdownUtil.generateBoldContent("上注指令总数") + "  ").append(insLIst.size())
                    .append("\n\n");
            for (int index = 0; index < insLIst.size(); index++) {
                RTelemetryPlanInstruction insInfo = insLIst.get(index);
                content.append("> ").append(index + 1).append(". ").append(insInfo.getDescription())
                        .append("  (").append(insInfo.getResendCount()).append(" 次 )\n");
            }
        } else {
            content.append(MarkdownUtil.generateBoldContent("当前圈次未发送指令"));
        }
        DingTalkMessage msg = new DingTalkMessage(satellite.getId(), satellite.getCnName(), content.toString(),
                DingTalkLogEnum.TELEMETRY_SUMMARY);
        ServiceUtil.instance.getRocketMQService().asyncSendOrderly(
                SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(msg.getSatelliteId())), msg);
    }

    @Override
    public void uploadTelemetryToObs(Long teTelemetryId, String providerName, BSatellite satellite, String stationMark, LocalDateTime time) throws IOException {
        String redisKey = String.format(SatRedisGlobalConstant.LIST_SMC_INFORMATION_TELEMETRY_DATA, satellite.getCnName(), stationMark);
        long dataSize = redisService.lSize(redisKey);
        File tempFile = File.createTempFile("temp", ".dat");// 创建临时文件
        BufferedOutputStream outBuffer = new BufferedOutputStream(new FileOutputStream(tempFile));
        if (dataSize > 0) {
            log.info(">>>>正在写入遥测dat..{}条", dataSize);
            List<Object> telemetryDataList = redisService.lRange(redisKey, 0, dataSize - 1);
            for (Object telemetryData : telemetryDataList) {
                outBuffer.write(HexUtil.hexToBytes(telemetryData.toString()));
            }
            redisService.del(redisKey);
        }
        BStation station = stationService.lambdaQuery().eq(BStation::getBitMark, stationMark).last(SatSystemGlobalConstant.LAST_ONE).one();
        outBuffer.flush();
        outBuffer.close();
        // 上传至OBS
        String frameDatFileName = String.format("planFrameData_%s_%s_%s_%s.dat",
                providerName, (ObjectUtil.isNotNull(station) ? station.getName() : "未知"),
                satellite.getCnName(),
                LocalDateTimeUtil.format(time, DatePattern.CHINESE_DATE_TIME_PATTERN));
        String bucketFilePath = String.format("plan_frame_dat/%s/%s", satellite.getEnName(), frameDatFileName);
        log.info("遥测dat写入完成,开始上传至OBS##{}", bucketFilePath);
        final String bucketName = "qxsjcloud";
        HWOBSUtil.multipartUpload(bucketName, bucketFilePath, tempFile);
        log.info("{}上传完成,开始写入任务数据表", bucketFilePath);
        // dat信息更新
        BTaskData data = new BTaskData(
                station.isAos() ? TaskDataTypeEnum.TELEMETRY_AOS_FRAME_FILE : TaskDataTypeEnum.TELEMETRY_FRAME_FILE,
                frameDatFileName, FileUtil.size(tempFile),
                FilePathTypeEnum.OBS, bucketName, bucketFilePath,
                TaskDataStatusEnum.HANDLE_SUCCESS,
                LocalDateTime.now(), LocalDateTime.now(),
                TaskTypeEnum.TELEMETRY_PLAN, teTelemetryId,
                IdUtil.getSnowflake(0, 0).nextId());
        data.setSatelliteId(satellite.getId());
        taskDataService.save(data);
        log.info("{} ##dat信息更新完成", teTelemetryId);
        // 删除临时文件
        tempFile.deleteOnExit();
    }

    @Override
    public void receiveStart(TelemetryReceiveBO receiveInfo, BStation receiveStation, NettyMessage msg) {
        BSatellite satellite = msg.getSatellite();
        BProvider provider = receiveInfo.getProvider();
        com.ht.cloud.model.entity.BProviderTcp providerTcp = receiveInfo.getProviderTcp();
        LocalDateTime now = DateUtil.nowWithoutMillisecond();
        if (ObjectUtil.isEmpty(receiveInfo.getCurrentPlan())) {
            /* 找到本圈次 */
            List<BTelemetryPlan> plans = ServiceUtil.instance.getTelemetryPlanService().lambdaQuery()
                    .eq(BTelemetryPlan::getSatelliteId, satellite.getId())
                    .between(BTelemetryPlan::getScheduledStartTime, now.minusMinutes(15), now.plusMinutes(15))
                    .isNull(BTelemetryPlan::getActualEndTime)
                    .eq(BTelemetryPlan::getStatus, TaskStatusEnum.NORMAL.getStatus())
                    .orderByAsc(BTelemetryPlan::getScheduledStartTime).list();

            BTelemetryPlan currentPlan = null;
            if (plans.size() == 0) {
                // 该圈次不是计划中圈次
                currentPlan = new BTelemetryPlan();
                currentPlan.setScheduledStartTime(now);
                currentPlan.setScheduledEndTime(now.plusMinutes(30));
                currentPlan.setActualStartTime(now);
                currentPlan.setIsAutoAdd(true);
                currentPlan.setSatelliteId(satellite.getId());
                currentPlan.setReceiveStationId(0L);
                currentPlan.setSendStationId(0L);
                if (ObjectUtil.isNotEmpty(receiveStation)) {
                    currentPlan.setReceiveStationId(receiveStation.getId());
                    currentPlan.setSendStationId(receiveStation.getId());
                }
                String enName = satellite.getEnName().toUpperCase();
                currentPlan.setCode(enName + "_" + DateUtil.format(now, "yyMMddHHmm"));
                currentPlan.setUpdateTime(now);
                currentPlan.setIsAutoAdd(true);
                ServiceUtil.instance.getTelemetryPlanService().save(currentPlan);
                log.info("{} ,{}该圈次不是计划中圈次，已自动添加", satellite.getCnName(), currentPlan.getId());
            } else {
                currentPlan = plans.get(0);
                // 该圈次是计划中圈次，记录遥测开始时间
                ServiceUtil.instance.getTelemetryPlanService().lambdaUpdate().eq(BTelemetryPlan::getId, currentPlan.getId())
                        .set(currentPlan.getActualStartTime() == null, BTelemetryPlan::getActualStartTime, now)
                        .set(BTelemetryPlan::getActualEndTime, null).set(BTelemetryPlan::getUpdateTime, now).update();
                log.info("{} ,{}是计划中圈次，记录遥测开始时间", satellite.getCnName(), currentPlan.getId());
            }
            currentPlan.setActualStartTime(now);
            receiveInfo.setCurrentPlan(currentPlan);
            /* 杨太原要求#按接收站点锁定发令站 */
            String stationKey = String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_RECEIVE_STATION, currentPlan.getSatelliteId());
            BStation station = ServiceUtil.instance.getStationService().getById(receiveStation.getId());
            if (null != station) {
                ServiceUtil.instance.getRedisService().set(stationKey.concat("lock"), station.getProviderId());
                ServiceUtil.instance.getRedisService().set(stationKey.concat("send"), station.getBitMark());
            }
            String telemetryKey = String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_SATELLITE_TELEMETRY_PLAN, satellite.getId());
            ServiceUtil.instance.getRedisService().set(telemetryKey, currentPlan.getId());
            // 清除上圈报警
            String satelliteErrorParamKey = String.format(SatRedisGlobalConstant.HASH_SMC_TELEMETRY_SATELLITE_ERROR_PARAM, satellite.getId());
            ServiceUtil.instance.getRedisService().del(satelliteErrorParamKey);
        }
        BProviderTcp insInfo = ServiceUtil.instance.getProviderTcpService().getProviderTcp(providerTcp.getProviderId(), satellite.getId(), ProviderTcpTypeEnum.SEND_INSTRUCTION);
        if (ObjectUtil.isNotEmpty(insInfo)) {
            notifySendIns(satellite, provider, receiveInfo.getCurrentPlan());
        }

    }


    @Override
    public void receiveEnd(TelemetryReceiveBO receiveInfo, BStation receiveStation) {
        BSatellite satellite = receiveInfo.getSatellite();
        BTelemetryPlan currentPlan = receiveInfo.getCurrentPlan();
        LocalDateTime endTime = LocalDateTimeUtil.of(receiveInfo.getUpdateTime());

        currentPlan.setActualEndTime(endTime);
        // 超过十分钟，认为已经出境，需要中断指令发送
        /* 通知指令微服务，中止执行指令队列*/
        ServiceUtil.instance.getRocketMQService().asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_INSTRUCTION_STATUS_MSG, new InstructionQueueMessage(currentPlan.getId(), ThreadStatusEnum.STOPPED));
        log.info("卫星ID {},圈次指令Id  {},已推送至MQ，等待中止操作", satellite.getCnName(), currentPlan.getCode());

        // 存放最新地面站标识
        String stationKey = String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_RECEIVE_STATION, satellite.getId());
        String tStaKey = String.format(SatRedisGlobalConstant.HASH_SMC_INFORMATION_RECEIVE_STATION, currentPlan.getId());
        String telemetryKey = String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_SATELLITE_TELEMETRY_PLAN, satellite.getId());

        // 当圈次的遥测统计、上注指令统计等信息
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            // 保存指令图日志
            try {
                String qualityLog = getTelemetryQualityVo(currentPlan.getId().toString(), endTime);
                telemetryPlanLogService.save(new STelemetryPlanLog(currentPlan.getId(), qualityLog, TelemetryLogType.QUALITY));
                redisService.del(String.format(SatRedisGlobalConstant.HASH_SMC_TELEMETRY_QUALITY_INFO, currentPlan.getId()));
                ServiceUtil.instance.getTelemetryPlanService().sendTelemetrySummary(qualityLog, satellite, currentPlan.getId(), currentPlan.getActualStartTime(), endTime);
            } catch (Exception e) {
                log.error("{}#保存指令图日志异常", satellite.getCnName(), e);
            }
        });

        ServiceUtil.instance.getTelemetryPlanService().lambdaUpdate()
                .set(BTelemetryPlan::getActualEndTime, endTime)
                .set(ObjectUtil.isNotNull(receiveStation), BTelemetryPlan::getReceiveStationId, ObjectUtil.isNotNull(receiveStation) ? receiveStation.getId() : null)
                .set(BooleanUtil.isTrue(currentPlan.getIsAutoAdd()), BTelemetryPlan::getScheduledEndTime, endTime)
                .eq(BTelemetryPlan::getId, currentPlan.getId()).update();

        String satelliteReceiveKey = String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_RECEIVE_SATELLITE_MARK, satellite.getId());


        // 判断是否需要进行图像生成
//        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
//            BSatellite.ALNESFrameParseConfig alnesFrameParseConfig = satelliteService.getById(satellite.getId()).getAlnesFrameParseConfig();
//            if (ObjectUtil.isNotNull(alnesFrameParseConfig)
//                    && StrUtil.isNotBlank(alnesFrameParseConfig.getImagePackageFlag())) {
//                ServiceUtil.instance.getSatTelemetryFeignService().imageGenerate(currentPlan);
//            }
//        });
        // 移除订阅
        String subscribeKey = String.format(SatRedisGlobalConstant.HASH_SMC_HEALTHMONITOR_TELEMETRY_SUBSCRIBE, currentPlan.getId());
        Map<Object, Object> subscribeMap = ServiceUtil.instance.getRedisService().hGetAll(subscribeKey);
        if (CollectionUtil.isNotEmpty(subscribeMap)) {
            subscribeMap.values().forEach(item -> {
                ServiceUtil.instance.getSatTelemetryConsumerFeignService().cancelSubscribe(Long.valueOf(item.toString()));
            });
            ServiceUtil.instance.getRedisService().del(subscribeKey);
        }

        ServiceUtil.instance.getRedisService().del(Arrays.asList(telemetryKey
                , stationKey.concat("lock")
                , stationKey.concat("send")
                , stationKey
                , tStaKey
                , satelliteReceiveKey
        ));

        receiveInfo.getStationMap().forEach((stationMark, insertTime) -> {
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                try {
                    String providerName = "未知";
                    if (ObjectUtil.isNotNull(receiveInfo.getProvider())) {
                        providerName = receiveInfo.getProvider().getName();
                    }
                    ServiceUtil.instance.getTelemetryPlanService().uploadTelemetryToObs(currentPlan.getId(), providerName, satellite, stationMark, insertTime);
                } catch (Exception e) {
                    log.error("遥测数据上传失败{}#{}", currentPlan.getId(), stationMark);
                }
            });
        });

        // 回调调用算法
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            try {
                OutsideCallBackParamDataDTO outsideCallBackDto = new OutsideCallBackParamDataDTO();
                outsideCallBackDto.setSatelliteId(satellite.getId());
                outsideCallBackDto.setTelemetryActualStartTime(currentPlan.getActualStartTime());
                outsideCallBackDto.setTelemetryActualEndTime(endTime);
                CommonResponse<?> commonResponse = ServiceUtil.instance.getSatTelemetryFeignService().outsideCallBack(outsideCallBackDto);
                if (!commonResponse.isStatus()) {
                    log.error("#{} 接收结束回调调用算法失败", satellite.getCnName());
                }
            } catch (Exception e) {
                log.error("{}# 接收结束回调调用算法异常", satellite.getCnName(), e);
            }
        });

        //判断是否需要进行轨道更新
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            try {
                ServiceUtil.instance.getSatTelemetryFeignService().autoCalc(currentPlan.getId());
            } catch (Exception e) {
                log.error("{}#轨道更新异常", satellite.getCnName(), e);
            }
        });

        //判断是否需要进行轨道更新
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            try {
                satelliteErrorMonitor(satellite);
                ServiceUtil.instance.getSatTelemetryFeignService().autoCalc(currentPlan.getId());
            } catch (Exception e) {
                log.error("{}#轨道更新异常", satellite.getCnName(), e);
            }
        });
    }

    private void satelliteErrorMonitor(BSatellite satellite) {
        CommonResponse<String> commonResponse = ServiceUtil.instance.getSatBasicFeignService().customDictGet("SATELLITE_ERROR_MONITOR_CFG");
        log.info("获取卫星监视返回 {}", commonResponse);
        SatelliteErrorMonitorDTO satelliteErrorMonitorDTO =  JacksonUtil.parseObject(commonResponse.getInfo(), SatelliteErrorMonitorDTO.class);

        if (commonResponse.isStatus() &&
                ObjectUtil.isNotNull(satelliteErrorMonitorDTO) &&
                satelliteErrorMonitorDTO.getSatelliteNames().contains(satellite.getCnName())) {
            LocalDateTime now = LocalDateTime.now();
            List<SDingTalkLog> dingTalkLogs = ServiceUtil.instance.getDingTalkLogService().lambdaQuery()
                    .eq(SDingTalkLog::getSatelliteId, satellite.getId())
                    .eq(SDingTalkLog::getType, DingTalkLogEnum.PARAM_ERROR)
                    .between(SDingTalkLog::getInsertTime, now.minusMinutes(5), now.plusMinutes(5))
                    .select(SDingTalkLog::getContent).list();
            log.info("异常参数报警共 {} 条", dingTalkLogs.size());
            if (CollectionUtil.isNotEmpty(dingTalkLogs)) {
                StringBuilder msgData = new StringBuilder();
                dingTalkLogs.forEach(item->{
                    msgData.append(item.getContent())
                            .append("\n");
                });
                //参数消息（提示词单独入库，此处只存异常参数内容）
                String paramInfo = msgData.toString();
                String prompt = satelliteErrorMonitorDTO.getPrompt();
                msgData .append(prompt);

                String monitorResult = QxBoHttpUtil.errorMonitor(satelliteErrorMonitorDTO, msgData.toString());
                SSatelliteErrorMonitorLog errorMonitorLog = new SSatelliteErrorMonitorLog();
                errorMonitorLog.setSatelliteId(satellite.getId());
                errorMonitorLog.setParamInfo(paramInfo);
                errorMonitorLog.setMonitorResult(monitorResult);
                errorMonitorLog.setCreateAt(LocalDateTime.now());
                errorMonitorLog.setPrompt(prompt);
                ServiceUtil.instance.getSatelliteErrorMonitorLogService().save(errorMonitorLog);

            }
        }

    }

    @Override
    public void pushTelemetryQualityVo(String telemetryPlanId) {
        String pushJson = getTelemetryQualityVo(telemetryPlanId, LocalDateTime.now());
        WebSocketMessage socketMessage = WebSocketMessage.makeJson(WebSocketPushTypeEnum.TELEMETRY_QUALITY, telemetryPlanId, pushJson);
        WebSocketSession.sendMessage(socketMessage);
    }

    @Override
    public String getTelemetryQualityVo(String telemetryPlanId, LocalDateTime endTime) {
        BTelemetryPlan telemetryPlan = getById(Long.valueOf(telemetryPlanId));
        if (ObjectUtil.isNotNull(telemetryPlan.getActualEndTime())) {
            STelemetryPlanLog telemetryPlanLog = telemetryPlanLogService.lambdaQuery().eq(STelemetryPlanLog::getTelemetryPlanId, Long.valueOf(telemetryPlanId))
                    .eq(STelemetryPlanLog::getType, TelemetryLogType.QUALITY).one();
            if (ObjectUtil.isNotNull(telemetryPlanLog)) {
                return telemetryPlanLog.getLogInfo();
            }
        } else if (ObjectUtil.isNotNull(telemetryPlan.getActualStartTime())) {
            String redisKey = String.format(SatRedisGlobalConstant.HASH_SMC_TELEMETRY_QUALITY_INFO, telemetryPlanId);
            Map<Object, Object> redObjMap = redisService.hGetAll(redisKey);
            List<QualityTimeBo> qualityTimeBos = new ArrayList<>();
            redObjMap.forEach((time, value) -> {
                qualityTimeBos.add(new QualityTimeBo(String.valueOf(time), JacksonUtil.parseObject(value, QualityInfoBo.class)));
            });
            if (CollectionUtil.isEmpty(qualityTimeBos)) {
                return StrUtil.EMPTY_JSON;
            }
            qualityTimeBos.sort(Comparator.comparing(QualityTimeBo::getTime));
            Map<LocalDateTime, QualityTimeBo> frameQualityVoMap = qualityTimeBos.stream().collect(Collectors.toMap(QualityTimeBo::getTime, Function.identity()));
            FrameQualityVo qualityVo = new FrameQualityVo();
            LocalDateTime startTime = qualityTimeBos.getFirst().getTime();
            long betweenSeconds = Duration.between(startTime, qualityTimeBos.getLast().getTime()).getSeconds();
            for (int seconds = 0; seconds <= betweenSeconds; seconds++) {
                LocalDateTime currentTime = startTime.plusSeconds(seconds);
                QualityTimeBo qualityTimeBo = frameQualityVoMap.get(currentTime);
                // 追加时间线
                qualityVo.getTimeList().add(LocalDateTimeUtil.formatNormal(currentTime));
                int empty = 1, right = 0;
                // 类型判定
                if (ObjectUtil.isNotNull(qualityTimeBo)) {
                    QualityInfoBo qualityInfoBo = qualityTimeBo.getQualityInfo();
                    Map<QualityTypeEnum, List<QualityTypeEnum>> qualityTypeGroup = qualityInfoBo.getTypeList().stream().collect(Collectors.groupingBy(Function.identity()));
                    if (qualityTypeGroup.containsKey(QualityTypeEnum.TELEMETRY_FRAME_SUCCESS)) {
                        empty = 0;
                        right = qualityTypeGroup.get(QualityTypeEnum.TELEMETRY_FRAME_SUCCESS).size();
                        qualityInfoBo.getTypeList().removeIf(QualityTypeEnum.TELEMETRY_FRAME_SUCCESS::equals);
                    }
                    if (CollectionUtil.isNotEmpty(qualityInfoBo.getTypeList())) {
                        qualityVo.getTags().add(new FrameQualityTagVo(seconds, qualityInfoBo.getTypeList()));
                    }
                }
                qualityVo.getEmptyList().add(empty);
                qualityVo.getRightList().add(right);
            }
            return qualityVo.toJson();
        }
        return StrUtil.EMPTY_JSON;
    }

    private void notifySendIns(BSatellite satellite, BProvider provider, BTelemetryPlan telemetryPlan) {
        log.info("{} 通知指令MQ，获取圈次指令", satellite.getCnName());
        // 正常圈次,由信息交互直接唤醒指令发送,自动响应的圈次,由其他的微服务唤起发送指令
        if (!telemetryPlan.getUploadFlag()) {
            /* 通知指令微服务，开始执行指令队列 */
            ServiceUtil.instance.getRocketMQService().asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_INSTRUCTION_STATUS_MSG, new InstructionQueueMessage(provider.getId(), telemetryPlan.getId(), satellite.getId()));
            log.info("普通圈次，卫星 {},圈次指令Id  {},已推送至MQ，等待前判", satellite.getCnName(), telemetryPlan.getCode());
        } else {
            log.info("数据上注圈次，等待唤醒指令微服务");
        }
    }

}
