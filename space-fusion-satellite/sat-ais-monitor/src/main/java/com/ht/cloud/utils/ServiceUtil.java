package com.ht.cloud.utils;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.sf.core.utils.JacksonUtil;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.config.ForwardConfig;
import com.ht.cloud.controller.AisDataController;
import com.ht.cloud.model.bo.ais.AisHandleInfo;
import com.ht.cloud.service.*;
import com.ht.cloud.tcp.CxwNettyClient;
import com.ht.cloud.thread.*;
import com.ht.cloud.udp.UdpClient;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.service.IRedisService;
import dk.tbsalling.aismessages.ais.messages.types.AISMessageType;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import  com.ht.cloud.model.entity.*;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@Getter
@Component
public class ServiceUtil {

    /* 用于调用 @Autowired注入的参数 */
    public static ServiceUtil instance;
    private static UdpClient UDP_CLIENT;

    @Autowired
    public IRedisService redisService;
    @Autowired
    public IBSatelliteService satelliteService;
    @Autowired
    public IBAisHistoryService aisHistoryService;
    @Autowired
    public IRAisPushHistoryService aisPushHistoryService;
    @Autowired
    public IBFtpConfigService ftpConfigService;
    public String tempPath = "";
    // 卫星AIS处理线程池集合
    public Map<String, ExecutorService> newSingleThreadPoolMap = new HashMap<>();

    /* 船讯网推送线程池 */
    public ExecutorService newSingleThreadPool = Executors.newSingleThreadExecutor();
    @Autowired
    private ForwardConfig forwardConfig;

    @Autowired
    private AisDataController aisDataController;
    @Setter
    private CxwNettyClient cxwNettyClient;

    @Autowired
    public IBVoyageDataService voyageDataService;

    @Autowired
    public IBAisTotalService aisTotalService;

    @Autowired
    public IBVoyagePointDataService voyagePointDataService;

    @Autowired
    public IBVoyageGpsDataService voyageGpsDataService;

    private ConcurrentHashMap<String, BVoyageGpsData> cacheGpsDataMap = new ConcurrentHashMap<>();

    private ConcurrentHashMap<String, BVoyageData> cacheVoyageDataMap = new ConcurrentHashMap<>();

    private VoyageDataThread voyageDataThread;

    private VoyagePointDataThread voyagePointDataThread;

    public static UdpClient getUdpClient() {
        return UDP_CLIENT;
    }

    public static void setUdpClient(UdpClient udpClient) {
        UDP_CLIENT = udpClient;
    }

    @PostConstruct
    public void init() {
        instance = this;
        initTempPath();
        initQxMsgTypeList();
        initPointAndVoyageCache();
        initParseQueue();
        initDataThread();
        initAisThreadMap();
//        initTcpClient();
//        aisPushHistoryService.pushExceptionData();
        initHandleQueue();
    }

    private void initTcpClient() {
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            new CxwNettyClient(forwardConfig.getTcpConfig()).connect();
        });
    }

    private void initUdpClient() {
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            new UdpClient(forwardConfig.getTcpConfig()).start();
        });
    }

    private void initTempPath() {
        try {
            File tempFile = File.createTempFile("test", ".dat");
            tempPath = tempFile.getParent() + File.separator;
            tempFile.deleteOnExit();
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }

    private void initAisThreadMap() {
        satelliteService.getAisSatelliteList().forEach(item -> {
            log.info("初始化【{}】AIS处理线程池", item.getCnName());
            newSingleThreadPoolMap.put(item.getEnName(), Executors.newSingleThreadExecutor());
        });
    }


//    @Scheduled(cron = "0 */5 * * * ?")
//    public void expPushHandle() {
//        //发现异常推送，进行定时
//        aisPushHistoryService.lambdaQuery().eq(RAisPushHistory::getExpHandle,Boolean.TRUE).list().forEach(item->{
//            log.info("定时续推处理");
//        });
//    }

    private void initHandleQueue() {
        log.error("初始化【未处理】的ais数据");
        Map<Object, Object> handleQueueMap = redisService.hGetAll(SatRedisGlobalConstant.HASH_SMS_AIS_MONITOR_AIS_PUSH_QUEUE);
        if (CollectionUtil.isNotEmpty(handleQueueMap)) {
            handleQueueMap.values().forEach(queueVal -> {
                AisHandleInfo handleInfo = JacksonUtil.parseObject(queueVal.toString(), AisHandleInfo.class);
                ServiceUtil.instance.getNewSingleThreadPoolMap().get(handleInfo.getAisExtractConfig().getSatEnName()).execute(new AisDataHandleThread(handleInfo));
            });
        }
    }

    @Scheduled(cron = "0 0 */8 * * ?")
    public void runReceiveMonitoryThread() {
        VirtualThreadExecutorSingleton.getInstance().execute(new AisReceiveMonitoryThread());
    }

    private void initPointAndVoyageCache() {
        List<BVoyageData> voyageDataList = voyageDataService.lambdaQuery().select(BVoyageData::getMmsi, BVoyageData::getTimestamp).list();
        log.info("初始化【船只信息】缓存 {} 条", voyageDataList.size());
        voyageDataList.forEach(data -> {
            cacheVoyageDataMap.put(data.getMmsi(), data);
        });
        List<BVoyagePointData> pointDataList = voyagePointDataService.lambdaQuery().select(BVoyagePointData::getMmsi, BVoyagePointData::getUpdateTime).list();
        log.info("初始化【船只POT】缓存 {} 条", pointDataList.size());
        pointDataList.forEach(data -> {
            cacheGpsDataMap.put(data.getMmsi(), data.transCacheGps());
        });
    }

    private void initParseQueue() {
        log.error("初始化【待解析】的ais数据");
        Map<Object, Object> handleQueueMap = redisService.hGetAll(SatRedisGlobalConstant.HASH_SMS_AIS_HANDLE_AIS_PARSE_QUEUE);
        if (CollectionUtil.isNotEmpty(handleQueueMap)) {
            handleQueueMap.values().forEach(queueVal -> {
                AisHandleInfo handleInfo = JacksonUtil.parseObject(queueVal.toString(), AisHandleInfo.class);
                newSingleThreadPool.execute(new AisDataParseThread(handleInfo));
            });
        }
    }

    private void initDataThread() {

        voyageDataThread = new VoyageDataThread();
        voyageDataThread.start();

        voyagePointDataThread = new VoyagePointDataThread();
        voyagePointDataThread.start();
    }

    private void initQxMsgTypeList() {
        for (AISMessageType messageType : AISMessageType.values()) {
            if (!messageType.equals(AISMessageType.Error)) {
                AisExtractUtil.getQxAisTypeList().add(messageType.getCode());
            }
        }
    }

}
