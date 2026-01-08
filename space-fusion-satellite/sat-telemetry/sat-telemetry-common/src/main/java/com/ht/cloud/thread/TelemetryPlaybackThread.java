package com.ht.cloud.thread;

import cn.hutool.core.util.NumberUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.factory.TelemetryFrameFactory;
import com.ht.cloud.model.bo.TelemetryFrameDataMessage;
import com.ht.cloud.model.entity.BFrameData;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.model.enums.PlaybackSpeedEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.model.vo.FrameUnpackResult;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import com.ht.cloud.service.ITDBFrameDataService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.ThreadUtil;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
public class TelemetryPlaybackThread extends Thread {

    private final Object lock = new Object();

    /**
     * 遥测帧队列
     */
    private final Queue<BFrameData> queueList = new LinkedList<>();


    /**
     * 圈次遥测帧(缓存)
     */
    private List<BFrameData> frameDataList;

    /**
     * 圈次信息
     */
    @Getter
    private final BTelemetryPlan telemetryPlan;


    /**
     * 速率
     */
    private final AtomicReference<PlaybackSpeedEnum> speedAtomic = new AtomicReference(PlaybackSpeedEnum.ONE);


    /**
     * 是否暂停
     */
    private volatile boolean isPaused = false;

    /**
     * 线程 KEY
     */
    @Getter
    private String threadKey;

    /**
     * 最后运行时间
     */
    private volatile Long lastRunTime;

    public TelemetryPlaybackThread(LoginUserInfo userInfo, BTelemetryPlan telemetryPlan) {
        super();
        this.telemetryPlan = telemetryPlan;
        setName(userInfo + ",回放线程:" + telemetryPlan.getCode());
        this.threadKey = userInfo.getUserId().toString();
        CacheManager.getTelemetryPlaybackThreadMap().put(threadKey, this);
        initThread();
    }

    public void changePlaybackSpeed(PlaybackSpeedEnum playbackSpeed) {
        log.info("速率切换{} ====》》》{}", speedAtomic.get(), playbackSpeed);
        speedAtomic.set(playbackSpeed);
    }


    /**
     * 获取回放比例
     *
     * @return
     */
    public double getPlayRate() {
        return NumberUtil.div(frameDataList.size() - queueList.size(), frameDataList.size(), 4);
    }

    private void initThread() {
        this.frameDataList = SpringUtil.getBean(ITDBFrameDataService.class).query(telemetryPlan.getSatelliteId(), telemetryPlan.getId(), TimeTypeEnum.INSERT_TIME, Boolean.FALSE, telemetryPlan.getActualStartTime(), telemetryPlan.getActualEndTime());
        log.info("{} 遥测帧数 {}，{}", getName(), frameDataList.size(), speedAtomic.get());
        addToQueue();
    }

    // 暂停回放
    public void pausePlayback() {
        synchronized (lock) {
            isPaused = true;
            System.out.println("Playback paused.");
        }
    }

    // 继续回放
    public void resumePlayback() {
        synchronized (lock) {
            isPaused = false;
            lock.notifyAll();
            log.info("{} 暂停", getName());
        }
    }

    // 重置队列
    public void resetQueue() {
        synchronized (lock) {
            log.info("{} 重置", getName());
        }
    }

    // 添加数据到队列
    public void addToQueue() {
        synchronized (queueList) {
            queueList.addAll(frameDataList);
        }
    }

    @Override
    public void run() {
        try {
            while (true) {
                synchronized (lock) {
                    // 如果暂停，等待
                    while (isPaused) {
                        lock.wait();
                    }
                }
                // 打印队列中的数据
                synchronized (queueList) {
                    if (!queueList.isEmpty()) {
                        BFrameData frameData = queueList.poll();
                        TelemetryFrameDataMessage frameDataMessage = new TelemetryFrameDataMessage(
                                telemetryPlan.getSatelliteId(), frameData.getData(),
                                new TelemetryParseConfig(frameData.getTaskId(), frameData.getInsertTime(), TelemetryParseConfig.DataTypeEnum.ONLY_UNPACK_PACKAGE, false));
                        try {
                            /* 遥测帧解析 */
                            FrameUnpackResult frameUnpackResult = TelemetryFrameFactory.makeTelemetryFrame(frameDataMessage).unpack();
                            // 推送给指定用户
                        } catch (Exception e) {
                            log.error(String.format("[%s]解析遥测帧异常！MQ MessageId[%s]", frameData.getInsertTime()));
                        }
                        lastRunTime = System.currentTimeMillis();
                        ThreadUtil.safeSleep(speedAtomic.get().getMillis());
                    } else {
                        log.info("{} 回放完毕!!");
                        CacheManager.getTelemetryPlaybackThreadMap().remove(threadKey);
                        break;
                    }
                }
            }
        } catch (InterruptedException e) {
            log.error("回放线程错误 {}", getName());
            Thread.currentThread().interrupt();
        } catch (Exception e) {
           throw new InvalidParamException(e.getMessage());
        }
    }

}
