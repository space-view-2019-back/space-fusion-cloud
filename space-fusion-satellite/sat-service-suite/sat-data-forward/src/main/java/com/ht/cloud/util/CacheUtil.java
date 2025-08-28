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
import java.util.HashMap;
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

    /**
     * tcp 缓存Map
     */
    @Getter
    private static Map<String, NettyTcpServer> serverMap = new HashMap<>();

    public static void writeLog(String logPath, String packData) {
        try {
            String lockKey = "udp-log";
            LogThread thread = logThreadMap.get(lockKey);
            if (ObjectUtil.isEmpty(thread)) {
                /*开启一个线程去监视数据*/
                thread = new LogThread(logPath);
                logThreadMap.put(lockKey, thread);
                thread.start();
            }
            thread.putLog(packData);
        } catch (Exception e) {
            log.error("日志文件写入错误！！！", e);
        }
    }
    public static void writeFrame(String sateCode, String packData) {
        try {
            DelayFrameThread thread = delayFrameThreadMap.get(sateCode);
            if (ObjectUtil.isEmpty(thread)) {
                /*开启一个线程去监视数据*/
                thread = new DelayFrameThread(sateCode);
                delayFrameThreadMap.put(sateCode, thread);
                thread.start();
            }
            if(StrUtil.isBlank(packData)){
                thread.resetTime();
            }else {
                thread.addData(packData);
            }
        } catch (Exception e) {
            log.error("日志文件写入错误！！！", e);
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
        log.info("FrameExist==>>>> {}", frameKey);
        return true;
    }
}
