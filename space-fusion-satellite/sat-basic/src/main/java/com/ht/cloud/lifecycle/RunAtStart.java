package com.ht.cloud.lifecycle;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.thread.ThreadUtil;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.TelemetryFrameDataMessage;
import com.ht.cloud.model.entity.BAnomalyAnalyzeTask;
import com.ht.cloud.model.entity.BProvider;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.TaskProcessStatusEnum;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import com.ht.cloud.service.*;
import com.ht.cloud.thread.AnomalyAnalyzeThread;
import com.ht.cloud.utils.ServiceUtil;
import com.ht.cloud.utils.emposat.EmposatClient;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.HexUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;


@Slf4j
@Component
public class RunAtStart implements ApplicationRunner {

    @Autowired
    private IQuartzService taskService;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBProviderService providerService;

    @Autowired
    private IBStationService stationService;
    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IDCustomDictService customDictService;

    @Autowired
    private IBAnomalyAnalyzeTaskService anomalyAnalyzeTaskService;

    @Override
    public void run(ApplicationArguments args) {
        this.runQuartzTask();
        initEmposatClient();
        initStationProvider();
//        initParamType();
//        initAnomalyAnalyzeTask();
//        testPush();
    }

//    private void testPush() {
//        byte[] datas  = new byte[2];
//        datas[0] = 1;
//        datas[1] = 2;
//        Long satId = Long.valueOf("1719910148746375168");
//        AtomicLong test =  new AtomicLong(0);
//        while (true){
//            TelemetryFrameDataMessage tcpData = new TelemetryFrameDataMessage(
//                    satId, HexUtil.hexToBytes("1719910148746375168"),
//                    new TelemetryParseConfig(test.incrementAndGet(), DateUtil.toTimestamp(LocalDateTime.now()), TelemetryParseConfig.DataTypeEnum.REALTIME, false));
//            ServiceUtil.instance.getRocketMQService().syncSendOrderly(SatRocketMQGlobalConstant.TOPIC_TELEMETRY_FRAME_DATA_MSG.concat(satId.toString()), tcpData);
//            ThreadUtil.sleep(1000);
//        }
//
//    }

    private void initAnomalyAnalyzeTask() {
        LocalDateTime now = LocalDateTime.now();
        List<BAnomalyAnalyzeTask> anomalyAnalyzeTasks = anomalyAnalyzeTaskService.lambdaQuery().in(BAnomalyAnalyzeTask::getHandleStatus, Arrays.asList(TaskProcessStatusEnum.PROCESSING, TaskProcessStatusEnum.PENDING)).between(BAnomalyAnalyzeTask::getCreatedAt, now.minusDays(3), now).list();
        if (CollectionUtil.isNotEmpty(anomalyAnalyzeTasks)) {
            anomalyAnalyzeTasks.forEach(item -> {
                ServiceUtil.instance.getNewSingleThreadPool().execute(new AnomalyAnalyzeThread(item.getId()));
            });

        }
    }

    /**
     * 初始化Emposat客户端，从数据库d_custom_dict读取EMPOSAT_REQUEST配置
     */
    private void initEmposatClient() {
        EmposatClient.init(customDictService);
    }

    private void initStationProvider() {
        Map<Long, BProvider> proMap = providerService.lambdaQuery().list().stream().collect(Collectors.toMap(BProvider::getId, e -> e));
        Map<String, String> staProMap = new HashMap<>();
        Map<String, String> staBitMap = new HashMap<>();
        stationService.lambdaQuery().list().stream().forEach(station -> {
            if (null != station.getProviderId()) {
                staProMap.put(station.getId().toString(), JacksonUtil.toJsonString(proMap.get(station.getProviderId())));
            }
            if (StrUtil.isNotBlank(station.getBitMark())) {
                staBitMap.put(station.getBitMark(), JacksonUtil.toJsonString(station));
            }
        });
        redisService.hSetAll(SatRedisGlobalConstant.HASH_SMC_TASK_STATION_PROVIDER, staProMap);
        redisService.hSetAll(SatRedisGlobalConstant.HASH_SMC_COMMON_STATION, staBitMap);
    }

    /**
     * 启动定时任务
     */
    private void runQuartzTask() {
        taskService.timingTask();
        log.info("=============Quartz Task Start Success!===============");
    }

//    @Scheduled(cron = "0 0 0/6 * * ?")
    public void runAnomalyAnalyzeTask() {
        LocalDateTime now = LocalDateTime.now();
        satelliteService.lambdaQuery().eq(BSatellite::getStatus, Boolean.TRUE).list().forEach(item -> {
            BAnomalyAnalyzeTask anomalyAnalyzeTask = new BAnomalyAnalyzeTask(item.getId(), now.plusHours(6), now, SatSystemGlobalConstant.DEF_PARENT_ID);
            anomalyAnalyzeTaskService.save(anomalyAnalyzeTask);
            ServiceUtil.instance.getNewSingleThreadPool().execute(new AnomalyAnalyzeThread(anomalyAnalyzeTask.getId()));
        });
    }

}
