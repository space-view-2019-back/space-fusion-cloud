package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.bo.push.HyParamPush;
import com.ht.cloud.model.bo.push.HyParamPushDetail;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.model.entity.BProviderServiceNotify;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.hy.HuanYuApiEnum;
import com.ht.cloud.service.IBProviderServiceNotifyService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.utils.*;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;

@Slf4j
public class HyParamPushThread extends Thread {

    private Queue<List<BPackageData>> dataQueue;

    @Getter
    private volatile boolean paused;

    private Set<Long> pushParamIdSet;

    private Map<Long, String> pushSatelliteMap;

    private BProviderServiceNotify serviceNotify;


    public HyParamPushThread() {
        this.dataQueue = new ConcurrentLinkedQueue<>(); // 使用并发队列
        initThread();
    }


    private void initThread() {
        // 加载寰宇卫星两行标记
        this.pushSatelliteMap = SpringUtil.getBean(IBSatelliteService.class).pushHySatelliteMap();
        log.info("加载寰宇卫星两行标记 {}", pushSatelliteMap);
        // 获取寰宇授权参数
//        this.pushParamIdSet = SpringUtil.getBean(ISUserService.class).queryHyPushParamSet();
//        log.info("获取寰宇授权参数", pushParamIdSet.size());
//        this.serviceNotify = SpringUtil.getBean(IBProviderServiceNotifyService.class).lambdaQuery().eq(com.ht.cloud.model.entity.BProviderServiceNotify::getProviderId, 3L)
//                .eq(BProviderServiceNotify::getFunCode, HuanYuApiEnum.PARAM_PUSH.getFunCode()).one();
//        log.info("加载寰宇推送信息 {}", JacksonUtil.toJsonString(serviceNotify));
    }

    public void addData(List<BPackageData> dataList) {
        Long satelliteId = dataList.get(0).getBPackage().getSatelliteId();
        if (pushSatelliteMap.containsKey(satelliteId)) {
            dataQueue.add(dataList); // 将数据加入队列
            resumeThread();
        }
    }

    private void pauseThread() {
        this.paused = true;
    }

    private void resumeThread() {
        this.paused = false;
        synchronized (this) {
            notify();
        }
    }

    @Override
    public void run() {
        while (true) {
            if (dataQueue.isEmpty()) {
                pauseThread();
            }
            while (!dataQueue.isEmpty()) {
                List<BPackageData> pollDataList = dataQueue.poll();
                try {
                    handlePackageData(pollDataList);
                } catch (Exception e) {
                    log.error("通知【寰宇】失败");
                }
            }
            if (paused) {
                synchronized (this) {
                    try {
                        wait();
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    private void handlePackageData(List<BPackageData> pollDataList) {
        LocalDateTime now = LocalDateTime.now();
        Long satelliteId = pollDataList.get(0).getBPackage().getSatelliteId();
        pollDataList.stream().filter(BPackageData::getValid).collect(Collectors.groupingBy(BPackageData::getTypeEnum)).forEach((type, pkgDataGroupList) -> {
            HyParamPush paramPush = new HyParamPush(pushSatelliteMap.get(satelliteId), now, TelemetryTypeEnum.DELAYED.equals(type));
            pkgDataGroupList.forEach(pkgData -> {
                pkgData.getParamDataList().stream().filter(paramData -> pushParamIdSet.contains(paramData.getParamId())).forEach(paramData -> {
                    switch (paramData.getParaCode()) {
                        case "GD0005" -> {
                            paramPush.getParamList().add(new HyParamPushDetail(paramData.getParaCode(), DateUtil.formatByDefault(SatelliteTimeUtil.calcStarAttitudeDataTime(paramData.getParamValue().intValue(), 0))));
                        }

                        default -> {
                            paramPush.getParamList().add(HyParamPushDetail.transEty(paramData));
                        }
                    }
                });
            });

            if (CollectionUtil.isNotEmpty(paramPush.getParamList())) {
                SatHttpUtil.execute(serviceNotify, paramPush, null);
            }

        });
    }

}
