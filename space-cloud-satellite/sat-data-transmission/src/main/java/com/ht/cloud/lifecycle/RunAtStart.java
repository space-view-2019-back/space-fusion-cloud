package com.ht.cloud.lifecycle;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.controller.DataTransmissionController;
import com.ht.cloud.model.bo.DingTalkMessage;
import com.ht.cloud.model.dto.TaskDataHandleDTO;
import com.ht.cloud.model.dto.TaskDataHandleTypeDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.*;
import com.ht.cloud.service.*;
import com.ht.cloud.thread.DataHandleInfo;
import com.ht.cloud.thread.DataHandleThread;
import com.ht.cloud.util.ServiceUtil;
import com.obs.services.model.ObsObject;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.HWOBSUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2021-04-07
 **/


@Slf4j
@Component
public class RunAtStart implements ApplicationRunner {

    @Autowired
    IBDataTransmissionFrameConfigService dataTransmissionFrameConfigService;

    @Autowired
    private IBTaskDataService taskDataService;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBStationService stationService;

    @Autowired
    private IDEnumerateService enumerateService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBDataTransmissionTaskService dataTransmissionTaskService;

    @Autowired
    private IBFileHistoryService historyService;

    @Autowired
    private DataTransmissionController dataTransmissionController;

    @Override
    public void run(ApplicationArguments args) {
//        this.initHandleQueue();
//        historyService.clearFtpFileLock();
//        this.enumerateService.initCacheMap();

    }


    private void initHandleQueue() {
        Map<Object, Object> handleQueueMap = redisService.hGetAll(RedisGlobalConstant.HASH_SMC_DATATRANSMISSION_QUEUE);
        if (CollectionUtil.isNotEmpty(handleQueueMap)) {
            handleQueueMap.values().forEach(queueVal -> {
                DataHandleInfo handleInfo = JacksonUtil.parseObject(queueVal.toString(), DataHandleInfo.class);
                log.info("系统初始化添加》》》》");
                ServiceUtil.serviceUtil.newSingleThreadPoolMap.get(handleInfo.getHandleConfig().getSatelliteId()).execute(new DataHandleThread(JacksonUtil.parseObject(queueVal.toString(), DataHandleInfo.class)));
            });
        }
    }


    @Scheduled(cron = "0/30 * * * * ?")
    public void scanFtpFile() {
        historyService.scanFtpFile();
    }

    @Scheduled(cron = "0/30 * * * * ?")
    public void scanObsFile() {
        List<ObsObject> obsObjList = HWOBSUtil.listObjects("data-transmission-raw-data", null, true);
        obsObjList.sort(Comparator.comparing(a -> a.getMetadata().getLastModified()));
        for (ObsObject obsObject : obsObjList) {
            // [0] 卫星名称 [1] 文件名
            String[] obsObjInfo = obsObject.getObjectKey().split("/");
            if (obsObjInfo.length != 2) {
                continue;
            }
            boolean needAnalysis = true;
            String datName = obsObjInfo[1], satName = obsObjInfo[0].toUpperCase();
            if (SatSystemGlobalConstant.LIVE.equals(satName)) {
                needAnalysis = true;
                datName = obsObjInfo[2];
                satName = obsObjInfo[1].toUpperCase();
            }
            if (!datName.matches("[A-Za-z0-9-]{3,8}_[A-Z0-9]{8}_SC_[0-9]{8}_[0-9]{6}_[0-9]{3,5}_[0-9]{4}.dat")
                    && !datName.matches(".*.R0.dat")) {
                continue;
            }
            String redisKey = "SMC:IMAGE:SCANOBS:" + satName;
            Object redisVal = redisService.get(redisKey);
            Long checkTime = null;
            Long obsTime = Long.valueOf(DateUtil.format(obsObject.getMetadata().getLastModified(), "yyyyMMddHHmmss"));
            List<BSatellite> querySatList = satelliteService.lambdaQuery().like(BSatellite::getEnName, satName).list();
            if (CollectionUtil.isNotEmpty(querySatList)) {
                BSatellite satInfo = querySatList.get(0);
                if (ObjectUtil.isNotEmpty(redisVal)) {
                    checkTime = Long.valueOf(redisVal.toString());
                } else {
                    BTaskData taskData = taskDataService.lambdaQuery().eq(BTaskData::getSatelliteId, satInfo.getId()).eq(BTaskData::getType, TaskDataTypeEnum.DATA_TRANSMISSION_TASK_FILE)
                            .orderByDesc(BTaskData::getInsertTime).last(SatSystemGlobalConstant.LAST_ONE).one();
                    if (ObjectUtil.isNotNull(taskData)) {
                        String lastTime = DateUtil.format(taskData.getInsertTime(), "yyyyMMddHHmmss");
                        checkTime = Long.valueOf(lastTime);
                        redisService.set(redisKey, lastTime);
                    }
                }
                // 缓存时间之前，不需要入库
                if (ObjectUtil.isNotNull(checkTime) && checkTime >= obsTime) {
                    continue;
                }
                try {
                    log.info("开始解析==》》!!!!!!{}", datName);
                    generateDataTask(needAnalysis, satInfo, obsObject, datName);
                } catch (Exception e) {
                    log.error(e.getMessage(), e);
                }
            }
            redisService.set(redisKey, DateUtil.format(obsObject.getMetadata().getLastModified(), "yyyyMMddHHmmss"));
        }
    }

    private void generateDataTask(boolean needAnalysis, BSatellite satellite, ObsObject obsObject, String fileName) {
        String[] fileInfo = fileName.split("_");
        BStation station = null;
        LocalDateTime start = null, end = null;
        Integer periodNum = null;
        LocalDateTime taskStartTime = null;
        String dingMsgFmt = "数传文件:%s,%s到%s未匹配到数传记录,请留意！！！";
        String dingMsg = null;
        BDataTransmissionTask curTask = null;
        if (!satellite.getEnName().contains("DFHY")) {
            /*国标类型的数传文件格式，需要用圈号去匹配时间 */
            if (fileName.matches(".*.R0.dat")) {
                periodNum = Integer.valueOf(fileInfo[2]);
                taskStartTime = LocalDateTime.now();
                dingMsgFmt = "数传文件:%s,圈号【%s】未匹配到数传记录,请留意！！！";
                dingMsg = String.format(dingMsgFmt, fileName, periodNum);
            } else {
                String bitMark = fileInfo[1];
                taskStartTime = DateUtil.parseLocalDateTime(fileInfo[3] + fileInfo[4], "yyyyMMddHHmmss");
                log.info("检测到数传文件名中存在地面站标识{}..", bitMark);
                List<BStation> stations = this.stationService.lambdaQuery().eq(BStation::getBitMark, bitMark).list();
                if (CollectionUtil.isNotEmpty(stations)) {
                    station = stations.get(0);
                    log.info("数传文件中的地面站标识{}在数据库中存在，为{}", bitMark, station.getName());
                } else {
                    log.info("数传文件中的地面站标识{}在数据库中不存在!!!", bitMark);
                }
                DEnumerate enumCfg = enumerateService.lambdaQuery().eq(DEnumerate::getLabel, "DataTransIntervalTime").one();
                Map<Long, Integer> cfgMap = JacksonUtil.parseObject(enumCfg.getValue(), new TypeReference<Map<Long, Integer>>() {
                });
                int threshold = 30;
                if (null != cfgMap.get(satellite.getId())) {
                    threshold = cfgMap.get(satellite.getId());
                }
                start = taskStartTime.minusMinutes(threshold);
                end = taskStartTime.plusMinutes(threshold);
                dingMsg = String.format(dingMsgFmt, fileName, LocalDateTimeUtil.formatNormal(start), LocalDateTimeUtil.formatNormal(end));
            }
            List<BDataTransmissionTask> transmissionTasks = this.dataTransmissionTaskService.lambdaQuery()
                    .eq(BDataTransmissionTask::getSatelliteId, satellite.getId())
                    .eq(ObjectUtil.isNotNull(station), BDataTransmissionTask::getStationId, station == null ? -1L : station.getId())
                    .eq(ObjectUtil.isNotNull(periodNum), BDataTransmissionTask::getPeriodNum, periodNum)
                    .between(ObjectUtil.isNotNull(start), BDataTransmissionTask::getScheduledStartTime, start, end)
                    .orderByDesc(BDataTransmissionTask::getScheduledStartTime)
                    .list();
            if (CollectionUtil.isEmpty(transmissionTasks)) {
                log.error(dingMsg);
                DingTalkMessage dingTalkMsg = new DingTalkMessage(satellite.getId(), satellite.getCnName() + " " + DingTalkLogEnum.DATA_TRANS_MATCH_ERROR.getDesc(),
                        dingMsg, DingTalkLogEnum.DATA_TRANS_MATCH_ERROR);
                ServiceUtil.serviceUtil.rocketMQService.asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(dingTalkMsg.getSatelliteId())), dingTalkMsg);
                return;
            }
            curTask = transmissionTasks.get(0);
            if (transmissionTasks.size() > 1) {
                LocalDateTime checkTime = taskStartTime;
                curTask = transmissionTasks.stream()
                        .sorted(Comparator.comparing((e1) -> Math.abs(Duration.between(e1.getScheduledStartTime(), checkTime).getSeconds())))
                        .collect(Collectors.toList())
                        .get(0);
            }
        } else {
            taskStartTime = LocalDateTime.now();
            curTask = new BDataTransmissionTask();
            curTask.setId(IdUtil.getSnowflakeNextId());
            curTask.setSatelliteId(satellite.getId());
            curTask.setDescription("");
            curTask.setCode(satellite.getEnName().toUpperCase() + "_" + DateUtil.format(taskStartTime, "yyMMddHHmm"));
            curTask.setDescription("OBS-数传文件解析自动创建的圈次");
            curTask.setScheduledStartTime(taskStartTime);
            curTask.setScheduledEndTime(taskStartTime.plusMinutes(30));
            curTask.setScheduledDuration(1800);
            curTask.setActualStartTime(taskStartTime);
            curTask.setActualEndTime(taskStartTime.plusMinutes(30));
            curTask.setActualDuration(1800);
            curTask.setMaxElevation(0.0F);
            curTask.setMinElevation(0.0F);
            curTask.setUpdateTime(LocalDateTime.now());
            curTask.setCreateTime(curTask.getUpdateTime());
            curTask.setDatFileParseFlag(0);
            curTask.setInstructionSendFlag(0);
            curTask.setDatFilePath(StrUtil.EMPTY);
            this.dataTransmissionTaskService.save(curTask);
        }
        try {
            List<TaskDataHandleTypeDTO> dbHandleTypes = JacksonUtil.parseObject(satellite.getHandleDataConfig(), new TypeReference<List<TaskDataHandleTypeDTO>>() {
            });
            dbHandleTypes.sort(Comparator.comparing(TaskDataHandleTypeDTO::getHandleType));
            dbHandleTypes.remove(new TaskDataHandleTypeDTO(TaskDataTypeEnum.TELEMETRY_FRAME_FILE.getType()));
            /*任务数据入库*/
            BTaskData data = new BTaskData(
                    TaskDataTypeEnum.DATA_TRANSMISSION_TASK_FILE,
                    fileName, obsObject.getMetadata().getContentLength(),
                    FilePathTypeEnum.OBS, "data-transmission-raw-data", obsObject.getObjectKey(),
                    TaskDataStatusEnum.WAITING,
                    LocalDateTime.now(), LocalDateTime.now(),
                    TaskTypeEnum.DATA_TRANSMISSION_TASK, curTask.getId(),
                    IdUtil.getSnowflake(0, 0).nextId());
            data.setHandleConfig(JacksonUtil.toJsonString(dbHandleTypes.get(0)));
            data.setSatelliteId(curTask.getSatelliteId());
            taskDataService.save(data);
            if (!needAnalysis) {
                log.info("实时数传{}，无序再次解析", fileName);
                ServiceUtil.serviceUtil.taskDataService.updateTaskDataStatus(data.getId(), null, TaskDataStatusEnum.HANDLE_SUCCESS);
            } else {
                ServiceUtil.serviceUtil.taskDataService.updateTaskDataStatus(data.getId(), null, TaskDataStatusEnum.WAITING);
                log.info("{} 保存文件#{}至数据管理", satellite.getCnName(), fileName);
                TaskDataHandleTypeDTO dataTransCfg = dbHandleTypes.get(0);
                dataTransCfg.setName(dataTransCfg.getName() + "_自动");
                dataTransCfg.setSelected(Arrays.asList(data.getId()));
                dataTransmissionController.manualHandle(new TaskDataHandleDTO(null, data.getGroupId(), data.getId(), satellite.getId(), dbHandleTypes));
            }
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }

}
