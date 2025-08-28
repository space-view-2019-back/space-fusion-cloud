package com.ht.cloud.thread;

import cn.hutool.core.thread.ThreadUtil;
import com.ht.cloud.model.vo.TcpConfigDetail;
import com.ht.cloud.tcp.NettyTcpServer;
import com.ht.cloud.util.CacheUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

@Slf4j
public class DelayFrameThread extends Thread{

    private String sateCode;
    private final Queue<String> dataQueue;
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
        log.info("add DelayFrame {}",data);
    }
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
        log.info("[开始]推送延时数据 {}",sateCode);
        NettyTcpServer tcpServer =  CacheUtil.getServerMap().get(sateCode);
        TcpConfigDetail configDetail = tcpServer.getSatCodeMap().get(sateCode);
        while (!dataQueue.isEmpty()) {
            String pollData = dataQueue.poll();
            tcpServer.writeMsg(configDetail,pollData);
        }
        log.info("[完成]推送延时数据 {}",sateCode);
        CacheUtil.getDelayFrameThreadMap().remove(sateCode);
    }

}
