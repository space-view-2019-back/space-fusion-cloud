package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.entity.BVoyageGpsData;
import com.ht.cloud.model.entity.BVoyagePointData;
import com.ht.cloud.utils.ServiceUtil;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;

@Slf4j
public class VoyagePointDataThread extends Thread {
    private Queue<BVoyageGpsData> dataQueue;

    @Getter
    private volatile boolean paused;

    private ConcurrentHashMap<String, BVoyageGpsData> saveDataMap = new ConcurrentHashMap<>();

    public VoyagePointDataThread() {
        this.dataQueue = new ConcurrentLinkedQueue<>(); // 使用并发队列
        this.paused = false;
    }

    public void addData(List<BVoyageGpsData> dataList) {
        dataQueue.addAll(dataList); // 将数据加入队列
        resumeThread();
        log.info("添加船只信息到【船只POT】==>> 数量 {}", dataList.size());
    }

    private void pauseThread() {
        this.paused = true;
        if (!saveDataMap.isEmpty()) {
            log.info("缓存【船只POT】入库..船只信息更新{}条", saveDataMap.size());
            CollectionUtil.split(saveDataMap.keySet(), 500).forEach(removeList -> {
                ServiceUtil.instance.getVoyagePointDataService().lambdaUpdate().in(BVoyagePointData::getMmsi, removeList).remove();
            });
            List<BVoyagePointData> pointDataList = saveDataMap.values().stream().map(BVoyageGpsData::transPoint).collect(Collectors.toList());
            ServiceUtil.instance.getVoyagePointDataService().saveBatch(pointDataList);
            saveDataMap.clear();
            log.info("【船只POT】更新@@完成");
        }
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
                log.info("【船只POT】队列为空，暂停..");
                pauseThread();
            }
            while (!dataQueue.isEmpty()) {
                BVoyageGpsData curData = dataQueue.poll();
                // 没有最新的数据，直接放缓存
                BVoyageGpsData cacheData = ServiceUtil.instance.getCacheGpsDataMap().get(curData.getMmsi());
                if (ObjectUtil.isNull(cacheData) || cacheData.getTimestamp().isBefore(curData.getTimestamp())) {
                    ServiceUtil.instance.getCacheGpsDataMap().put(curData.getMmsi(), curData);
                    saveDataMap.put(curData.getMmsi(), curData);
                }
            }
            if (paused) {
                synchronized (this) {
                    try {
                        log.info("【船只POT】队列处理完成，等待数据写入");
                        wait();
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }
}
