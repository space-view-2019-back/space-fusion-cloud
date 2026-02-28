package com.ht.cloud.thread;

import cn.hutool.core.thread.ThreadUtil;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.model.bo.DataTransmissionHandleBO;
import com.ht.cloud.model.bo.DataTransmissionMessageBO;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 数传处理线程
 */
@Slf4j
public class DataTransMonitorThread extends Thread {

    /**
     * 任务ID
     */
    private Long taskId;

    /**
     * 实时数传缓存KEY
     */
    private String dataCacheKey;

    /**
     * 实时数传推送KEY
     */
    private String dataPushTopic;

    /**
     * 循环标识
     */
    private final AtomicBoolean running = new AtomicBoolean(true);

    private IRedisService redisService;

    public DataTransMonitorThread(Long satelliteId, Long taskId) {
        super();
        this.taskId = taskId;
        this.dataCacheKey = String.format(SatRedisGlobalConstant.LIST_SMC_INFORMATION_TRANS_DATA, taskId);
        this.dataPushTopic = SatRocketMQGlobalConstant.TOPIC_DATA_TRANSMISSION_MSG.concat(String.valueOf(satelliteId));
        this.redisService = ServiceUtil.instance.getRedisService();
    }

    @Override
    public void run() {
        while (running.get()) {
            try {
                getRedisDataSendToMq(taskId, taskId);
                ThreadUtil.safeSleep(200L);
            } catch (Exception e) {
                log.error("实时数传数据发送失败==》》"+taskId, e);
            }
        }
    }

    private void getRedisDataSendToMq(Long satId, Object taskId) {
        long dataSize = redisService.lSize(dataCacheKey);
        if (dataSize > 0) {
            long operateSize = Math.min(dataSize, 1500);
            List<DataTransmissionMessageBO> transDataList = new ArrayList<>();
            List<Object> dataList = redisService.lRange(dataCacheKey, 0, operateSize - 1);
            dataList.forEach(transData -> {
                transDataList.add(JacksonUtil.parseObject(transData.toString(), DataTransmissionMessageBO.class));
            });
            if (transDataList.getLast().isEndNotification()) {
                running.set(Boolean.FALSE);
            }
            log.info("{} >>>>正在通知MQ处理实时数传..{}条", satId, operateSize);
            DataTransmissionHandleBO dataTransmissionHandleBO = new DataTransmissionHandleBO();
            dataTransmissionHandleBO.setDataTransmissionMessages(transDataList);
            ServiceUtil.instance.getRocketMQService().syncSendOrderly(dataPushTopic, dataTransmissionHandleBO);
            redisService.ltrim(dataCacheKey, operateSize);
        }
    }

}
