package com.ht.cloud.util;


import com.ht.cloud.controller.DataTransmissionController;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SatImageProcessorService;
import com.ht.cloud.service.feign.SatInformationService;
import com.ht.cloud.service.feign.SatTelemetryConsumerFeignService;
import com.sf.core.service.IRedisService;
import com.sf.mq.service.IRocketMQService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * @program: sat-manager-cloud
 * @description: 用于调用Service与数据缓存
 * @author: JiachengLai
 * @create: 2021-03-19
 **/

@Component
public class ServiceUtil {
    /* 用于调用 @Autowired注入的参数 */
    public static ServiceUtil serviceUtil;

    @Autowired
    public IRedisService redisService;

    @Autowired
    public SatTelemetryConsumerFeignService satTelemetryConsumerFeignService;

    @Autowired
    public IBDataTransmissionTaskService dataTransmissionTaskService;

    @Autowired
    public IDCustomizedEnumerate23Service customizedEnumerate23Service;

    @Autowired
    public IBProviderTcpService providerTcpService;

    @Autowired
    public IDEnumerateService enumerateService;

    @Autowired
    public IBSatelliteService satelliteService;

    @Autowired
    public IBDataTransmissionFrameLogService dataTransmissionFrameLogService;

    @Autowired
    public IBDataTransmissionFrameConfigService dataTransmissionFrameConfigService;

    @Autowired
    public DataTransmissionController dataTransmissionController;

    @Autowired
    public SatInformationService satInformationService;

    @Autowired
    public SatImageProcessorService satImageProcessorServices;

    @Autowired
    public IBTaskDataService taskDataService;

    @Autowired
    public IRocketMQService rocketMQService;

    @Autowired
    public IBFtpConfigService ftpConfigService;

    public Map<Long, ExecutorService> newSingleThreadPoolMap = new HashMap<>();

    @Autowired
    public IBDataTransmissionQualityLogService dataTransmissionQualityLogService;

    @PostConstruct
    public void init() {
        serviceUtil = this;
        satelliteService.list().forEach(item -> {
            newSingleThreadPoolMap.put(item.getId(), Executors.newSingleThreadExecutor());
        });
    }

    public static IRedisService getRedisService() {
        return ServiceUtil.serviceUtil.redisService;
    }

    public static String getRootPath() {
        return File.separator + "sat_data" + File.separator;
    }

}
