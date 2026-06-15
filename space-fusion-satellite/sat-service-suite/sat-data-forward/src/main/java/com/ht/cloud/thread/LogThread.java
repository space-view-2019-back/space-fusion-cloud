package com.ht.cloud.thread;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.thread.ThreadUtil;
import com.ht.cloud.util.CacheUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

@Slf4j
public class LogThread extends Thread {

    private volatile long updateTime;
    private String logPath;
    private volatile boolean running = true;
    // 异步日志队列，putLog()只入队（纳秒级），run()线程异步消费并写磁盘
    private final ConcurrentLinkedQueue<String> logQueue = new ConcurrentLinkedQueue<>();
    // 批量写入阈值，减少磁盘I/O次数
    private static final int BATCH_SIZE = 200;

    public LogThread(String logPath) {
        super();
        this.logPath = logPath + File.separator + String.format("udp_log_%s.txt",
            LocalDateTimeUtil.format(LocalDateTime.now(), DatePattern.CHINESE_DATE_TIME_PATTERN));
        log.info("创建日志 {} ", this.logPath);
        FileUtil.newFile(logPath);
        resetTime();
    }

    private void resetTime() {
        updateTime = System.currentTimeMillis();
    }

    @Override
    public void run() {
        int splitMillis = 60 * 5 * 1000;
        while (running && System.currentTimeMillis() - updateTime < splitMillis) {
            // 从队列批量取出数据，减少磁盘I/O次数
            List<String> batch = new ArrayList<>(BATCH_SIZE);
            String item;
            int count = 0;
            while ((item = logQueue.poll()) != null && count < BATCH_SIZE) {
                batch.add(item);
                count++;
            }
            if (!batch.isEmpty()) {
                try {
                    FileUtil.appendUtf8Lines(batch, logPath);
                } catch (Exception e) {
                    log.error("日志文件写入错误！！！", e);
                }
            } else {
                // 队列无数据时短暂休眠，避免空转占用CPU
                ThreadUtil.safeSleep(50);
            }
        }
        // 退出前消费队列中残留数据
        drainQueue();
        log.info("完成日志分割 {} ", logPath);
        // 只移除自己的条目，避免误删其他日志线程
        CacheUtil.getLogThreadMap().remove("udp-log");
    }

    /**
     * 入队操作（非阻塞，纳秒级），调用方（Handler/业务线程）不会被磁盘I/O阻塞
     */
    public void putLog(String packData) {
        updateTime = System.currentTimeMillis();
        String dataMsg = String.format("[%s]#%s",
            LocalDateTimeUtil.format(LocalDateTime.now(), DatePattern.NORM_DATETIME_MS_PATTERN), packData);
        logQueue.offer(dataMsg);
    }

    private void drainQueue() {
        List<String> remaining = new ArrayList<>();
        String item;
        while ((item = logQueue.poll()) != null) {
            remaining.add(item);
        }
        if (!remaining.isEmpty()) {
            try {
                FileUtil.appendUtf8Lines(remaining, logPath);
            } catch (Exception e) {
                log.error("日志文件写入错误！！！", e);
            }
        }
    }

    public void shutdown() {
        running = false;
    }
}