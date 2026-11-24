package com.ht.cloud.thread;

import cn.hutool.core.thread.ThreadUtil;
import com.ht.cloud.model.vo.TcpConfigDetail;
import com.ht.cloud.tcp.NettyTcpServer;
import com.ht.cloud.util.CacheUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
public class DelayFrameThread extends Thread{

    private String sateCode;
    private final Queue<String> dataQueue;
    // 队列长度计数器：入队+1，出队-1，始终等于当前积压帧数
    // 不用 dataQueue.size()，因为 ConcurrentLinkedQueue.size() 是 O(n) 链表遍历，高频调用会退化成 O(n^2)
    private final AtomicInteger queueSize = new AtomicInteger();
    // 日志打印阈值：每 N 帧打印一次队列容量
    private static final int LOG_STEP = 100;
    private long updateTime;

    public DelayFrameThread(String sateCode) {
        super();
        this.sateCode = sateCode;
        this.dataQueue = new ConcurrentLinkedQueue<>(); // 使用并发队列
        resetTime();
    }

    public void addData(String data) {
        resetTime();
        dataQueue.add(data); // 将数据加入队列
        // 计数器与队列共用，入队+1
        logQueueCapacity("++",true);
    }

    /**
     * 打印延时帧队列容量
     * 当前积压帧数取自计数器，O(1)，入队、推送等场景均可实时打印
     *
     * @param scene 场景描述，用于区分日志来源
     */
    private void logQueueCapacity(String scene , boolean add) {
        if (queueSize.addAndGet(add ? 1 : -1) % 100 == 0) {
            log.info("[{}][{}] 延时帧队列容量: 当前积压 {} 帧",sateCode,  scene, queueSize.get());
        }
    }

    /**
     * 重置推送计时。CacheUtil.writeFrame 传入空数据时调用，表示收到实时帧，推送窗口重新计时
     */
    public void resetTime(){
        updateTime = System.currentTimeMillis();
    }

    @Override
    public void run() {
        int splitMillis = 20  * 1000 ;
        /* 超过20秒，开始推送数据 */
        while (System.currentTimeMillis() - updateTime < splitMillis) {
            ThreadUtil.safeSleep(500);
        }
        startPushTcpData();
    }

    private void startPushTcpData() {
        log.info("[开始]推送延时数据 {}, 数量共{}",sateCode,queueSize.get());
        NettyTcpServer tcpServer =  CacheUtil.getServerMap().get(sateCode);
        TcpConfigDetail configDetail = tcpServer.getSatCodeMap().get(sateCode);
        while (!dataQueue.isEmpty()) {
            String pollData = dataQueue.poll();
            tcpServer.writeMsg(configDetail,pollData);
            logQueueCapacity("--",false);
        }
        log.info("[完成]推送延时数据 {}",sateCode);
        CacheUtil.getDelayFrameThreadMap().remove(sateCode);
    }

}
