package com.ht.cloud.util;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.ht.cloud.tcp.NettyTcpServer;
import com.ht.cloud.thread.DelayFrameThread;
import com.ht.cloud.thread.LogThread;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
public class CacheUtil {

    @Getter
    /* key  卫星标识  val-日志线程 */
    private static ConcurrentHashMap<String, LogThread> logThreadMap = new ConcurrentHashMap<>();

    @Getter
    /* key  卫星标识  val-延时数据缓存线程 */
    private static ConcurrentHashMap<String, DelayFrameThread> delayFrameThreadMap = new ConcurrentHashMap<>();


    /**
     * 遥测帧数据缓存，用于遥测帧去重
     * key-satelliteId
     * value-CaffeineCache<frame,flag>
     */
    private static final Cache<String, Boolean> satelliteIdFrameCacheMap = Caffeine.newBuilder().expireAfterAccess(Duration.ofMinutes(5)).build();

    // 使用ConcurrentHashMap替代HashMap，避免并发读写时死循环或数据丢失
    @Getter
    private static Map<String, NettyTcpServer> serverMap = new ConcurrentHashMap<>();

    /**
     * 写日志：使用computeIfAbsent保证原子操作，避免4个business线程并发创建多个LogThread
     */
    public static void writeLog(String logPath, String packData) {
        try {
            String lockKey = "udp-log";
            LogThread thread = logThreadMap.computeIfAbsent(lockKey, k -> {
                LogThread newThread = new LogThread(logPath);
                newThread.start();
                return newThread;
            });
            thread.putLog(packData);
        } catch (Exception e) {
            log.error("日志文件写入错误！！！", e);
        }
    }

    /**
     * 写延时帧：使用computeIfAbsent保证原子操作，避免并发创建多个DelayFrameThread
     */
    public static void writeFrame(String sateCode, String packData) {
        try {
            DelayFrameThread thread = delayFrameThreadMap.computeIfAbsent(sateCode, k -> {
                DelayFrameThread newThread = new DelayFrameThread(sateCode);
                newThread.start();
                return newThread;
            });
            if (StrUtil.isBlank(packData)) {
                thread.resetTime();
            } else {
                thread.addData(packData);
            }
        } catch (Exception e) {
            log.error("延时帧写入错误！！！", e);
        }
    }

    /**
     * 判断遥测帧是否重复
     */
    public static Boolean isFrameExist(String satelliteId, String frame) {
        String frameKey = satelliteId + "-" + frame;
        Boolean flag = satelliteIdFrameCacheMap.getIfPresent(frameKey);
        if (ObjectUtil.isNull(flag)) {
            satelliteIdFrameCacheMap.put(frameKey, true);
            return false;
        }
        return true;
    }
}