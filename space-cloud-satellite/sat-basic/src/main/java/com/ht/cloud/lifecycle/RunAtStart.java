package com.ht.cloud.lifecycle;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.entity.BAnomalyAnalyzeTask;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.model.entity.BProvider;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.ParamTypeEnum;
import com.ht.cloud.model.enums.TaskProcessStatusEnum;
import com.ht.cloud.model.vo.param.HandleParamVo;
import com.ht.cloud.service.*;
import com.ht.cloud.thread.AnomalyAnalyzeThread;
import com.ht.cloud.thread.SyncAitBasicDataThread;
import com.ht.cloud.utils.SatHttpUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;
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
    private IBParamService paramService;

    @Autowired
    private IBPackageService packageService;

    @Autowired
    private IDEnumerateService enumerateService;

    @Autowired
    private IBSatelliteService satelliteService;


    @Autowired
    private IBAnomalyAnalyzeTaskService anomalyAnalyzeTaskService;

    @Override
    public void run(ApplicationArguments args) {
        this.runQuartzTask();
        initStationProvider();
//        initParamType();
        initAnomalyAnalyzeTask();
    }

    private void initAnomalyAnalyzeTask() {
        LocalDateTime now = LocalDateTime.now();
        List<BAnomalyAnalyzeTask> anomalyAnalyzeTasks = anomalyAnalyzeTaskService.lambdaQuery().in(BAnomalyAnalyzeTask::getHandleStatus, Arrays.asList(TaskProcessStatusEnum.PROCESSING, TaskProcessStatusEnum.PENDING)).between(BAnomalyAnalyzeTask::getCreatedAt, now.minusDays(3), now).list();
        if (CollectionUtil.isNotEmpty(anomalyAnalyzeTasks)) {
            anomalyAnalyzeTasks.forEach(item -> {
                ServiceUtil.instance.getNewSingleThreadPool().execute(new AnomalyAnalyzeThread(item.getId()));
            });

        }
    }

    private void initParamType() {
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            packageService.lambdaQuery().eq(BPackage::getSatelliteId, 1719910407815847938L).list().forEach(item -> {
                List<HandleParamVo> paramVoList = paramService.getHandleParamList(item.getId());
                log.info("同步【{}】下的参数分类,共{}个", item.showCode(), paramVoList.size());
                String requestUrl = enumerateService.getByLabel("ANALYSIS_HUB_URL").getValue();
                String retInfo = SatHttpUtil.executePostJson(requestUrl + "params/classify", paramVoList);
                if (StrUtil.isNotBlank(retInfo)) {
                    Map<Long, String> retMap = JacksonUtil.jsonToMap(retInfo, Long.class, String.class);
                    Map<Long, Integer> transMap = new HashMap<>();
                    List<HandleParamVo> handleParamVoList = new ArrayList<>();
                    retMap.forEach((key, val) -> {
                        handleParamVoList.add(HandleParamVo.makeHandle(key, ParamTypeEnum.getEnumByType(val)));
                    });
                    paramService.batchUpdateParams(handleParamVoList);
                }
            });
        });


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
        redisService.hSetAll(RedisGlobalConstant.HASH_SMC_TASK_STATION_PROVIDER, staProMap);
        redisService.hSetAll(RedisGlobalConstant.HASH_SMC_COMMON_STATION, staBitMap);
    }

    /**
     * 启动定时任务
     */
    private void runQuartzTask() {
//        taskService.timingTask();
        log.info("=============Quartz Task Start Success!===============");
    }

    @Scheduled(cron = "0 0 0 * * ?")
    public void runAnomalyAnalyzeTask() {
        LocalDateTime now = LocalDateTime.now();
        satelliteService.lambdaQuery().eq(BSatellite::getStatus, Boolean.TRUE).list().forEach(item -> {
            BAnomalyAnalyzeTask anomalyAnalyzeTask = new BAnomalyAnalyzeTask(item.getId(), now.plusDays(1), now, SatSystemGlobalConstant.DEF_PARENT_ID);
            anomalyAnalyzeTaskService.save(anomalyAnalyzeTask);
            ServiceUtil.instance.getNewSingleThreadPool().execute(new AnomalyAnalyzeThread(anomalyAnalyzeTask.getId()));
        });
    }

    @Scheduled(cron = "0 0 1 * * ?")
    public void syncAitBasicDataThread() {
        VirtualThreadExecutorSingleton.getInstance().execute(new SyncAitBasicDataThread());
    }

}
