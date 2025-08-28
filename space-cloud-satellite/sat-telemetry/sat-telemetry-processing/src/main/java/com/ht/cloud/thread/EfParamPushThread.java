package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.bo.push.EfParamPush;
import com.ht.cloud.model.bo.push.EfParamPushDetail;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.model.entity.BProviderServiceNotify;
import com.ht.cloud.model.enums.hy.HuanYuApiEnum;
import com.ht.cloud.service.IBProviderServiceNotifyService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.utils.*;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.SpringUtil;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;

@Slf4j
public class EfParamPushThread extends Thread {

    private Queue<List<BPackageData>> dataQueue;

    @Getter
    private volatile boolean paused;

    private Set<Long> pushParamIdSet;

    private Map<Long, String> pushSatelliteMap;

    private BProviderServiceNotify serviceNotify;


    public EfParamPushThread() {
        this.dataQueue = new ConcurrentLinkedQueue<>(); // 使用并发队列
        initThread();
    }

    private void initThread() {
        // 加载8511卫星两行标记
        this.pushSatelliteMap = SpringUtil.getBean(IBSatelliteService.class).pushEfSatelliteMap();
        log.info("加载8511卫星两行标记 {}", pushSatelliteMap);
        // 获取8511授权参数
//        this.pushParamIdSet = SpringUtil.getBean(ISUserService.class).queryEfPushParamSet();
        log.info("获取8511授权参数", pushParamIdSet.size());
        this.serviceNotify = SpringUtil.getBean(IBProviderServiceNotifyService.class).lambdaQuery().eq(BProviderServiceNotify::getProviderId, 99L)
                .eq(BProviderServiceNotify::getFunCode, HuanYuApiEnum.PARAM_PUSH.getFunCode()).one();
//        log.info("加载8511推送信息 {}", JacksonUtil.toJsonString(serviceNotify));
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
                    log.error("通知【8511】宇失败");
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
        List<BPackageData> livePkgDataList = pollDataList.stream().filter(pkgData -> pkgData.getValid()).collect(Collectors.toList());
        if (CollectionUtil.isNotEmpty(livePkgDataList)) {
            BPackageData firstPkgData = livePkgDataList.get(0);
            Long satelliteId = firstPkgData.getBPackage().getSatelliteId();
            String satelliteTime = DateUtil.formatByDefault(firstPkgData.getSatelliteTime());
            EfParamPush paramPush = new EfParamPush(pushSatelliteMap.get(satelliteId), satelliteTime);
            // 包推送
            livePkgDataList.stream().filter(pkgData -> pushParamIdSet.contains(pkgData.getPackageId())).forEach(pkgData -> {
                pkgData.getParamDataList().forEach(paramData -> {
                    paramPush.getParamList().add(EfParamPushDetail.transEty(paramData));
                });
            });
            // 个别参数推送
            livePkgDataList.forEach(pkgData -> {
                pkgData.getParamDataList().stream().filter(paramData -> pushParamIdSet.contains(paramData.getParamId())).forEach(paramData -> {
                    paramPush.getParamList().add(EfParamPushDetail.transEty(paramData));
                });
            });
            if (CollectionUtil.isNotEmpty(paramPush.getParamList())) {
                SatHttpUtil.execute(serviceNotify, paramPush.aesData(), null);
            }
        }
    }
}
