package com.ht.cloud.service.gps;

import io.netty.channel.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.Map;
import java.util.concurrent.*;

/**
 * 设备连接管理服务（内存存储版本）
 * 
 * 负责管理设备的连接状态和Channel
 * 
 * 管理策略：
 * 1. Channel映射：内存Map（设备号→Channel）
 * 2. 在线状态：内存Map（设备号→最后心跳时间）
 * 3. 鉴权状态：内存Map（设备号→鉴权状态）
 * 4. 连接断开：清理Channel和在线状态
 * 5. 定期清理：清理超时的在线状态
 * 6. 不清除鉴权码（设备可能重连）
 * 
 * @author GPS解析系统
 */
@Slf4j
@Service
public class DeviceConnectionService {
    
    /**
     * 设备Channel映射表
     * Key: 设备号（手机号）
     * Value: Netty Channel
     */
    private static final Map<String, Channel> DEVICE_CHANNELS = new ConcurrentHashMap<>();
    
    /**
     * Channel到设备号的反向映射
     * 用于连接断开时快速查找设备号
     */
    private static final Map<Channel, String> CHANNEL_DEVICES = new ConcurrentHashMap<>();
    
    /**
     * 在线状态存储
     * Key: 设备号
     * Value: 最后心跳时间戳（毫秒）
     */
    private static final Map<String, Long> ONLINE_STATUS_MAP = new ConcurrentHashMap<>();
    
    /**
     * 鉴权状态存储
     * Key: 设备号
     * Value: 鉴权状态（true=已鉴权）
     */
    private static final Map<String, Boolean> AUTH_STATUS_MAP = new ConcurrentHashMap<>();
    
    /**
     * 在线状态过期时间（5分钟，心跳间隔一般30-60秒）
     */
    private static final long ONLINE_EXPIRE_MILLIS = TimeUnit.MINUTES.toMillis(5);
    
    /**
     * 定时任务执行器，用于清理过期数据
     */
    private ScheduledExecutorService cleanupScheduler;
    
    /**
     * 初始化方法：启动定时清理任务
     */
    @PostConstruct
    public void init() {
        // 创建单线程的定时任务执行器
        cleanupScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "DeviceConnection-Cleanup");
            thread.setDaemon(true);
            return thread;
        });
        
        // 每分钟执行一次清理任务
        cleanupScheduler.scheduleAtFixedRate(this::cleanupExpiredOnlineStatus, 
                1, 1, TimeUnit.MINUTES);
        
        log.info("设备连接管理服务已启动（内存存储模式），定时清理任务已启动");
    }
    
    /**
     * 销毁方法：关闭定时任务
     */
    @PreDestroy
    public void destroy() {
        if (cleanupScheduler != null) {
            cleanupScheduler.shutdown();
            try {
                if (!cleanupScheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    cleanupScheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                cleanupScheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        log.info("设备连接管理服务已关闭");
    }
    
    /**
     * 清理过期的在线状态
     */
    private void cleanupExpiredOnlineStatus() {
        try {
            long now = System.currentTimeMillis();
            int cleanedCount = 0;
            
            for (Map.Entry<String, Long> entry : ONLINE_STATUS_MAP.entrySet()) {
                if (now - entry.getValue() > ONLINE_EXPIRE_MILLIS) {
                    String phoneNumber = entry.getKey();
                    ONLINE_STATUS_MAP.remove(phoneNumber);
                    cleanedCount++;
                    log.debug("清理过期在线状态: 设备={}", phoneNumber);
                }
            }
            
            if (cleanedCount > 0) {
                log.info("清理过期在线状态完成: 清理数量={}, 剩余在线数量={}", 
                        cleanedCount, ONLINE_STATUS_MAP.size());
            }
        } catch (Exception e) {
            log.error("清理过期在线状态时发生异常", e);
        }
    }
    
    /**
     * 绑定设备和Channel（注册成功或鉴权成功后调用）
     * 
     * @param phoneNumber 设备号
     * @param channel Netty Channel
     */
    public void bindDevice(String phoneNumber, Channel channel) {
        // 如果设备已存在旧连接，先关闭
        Channel oldChannel = DEVICE_CHANNELS.get(phoneNumber);
        if (oldChannel != null && oldChannel != channel && oldChannel.isActive()) {
            log.warn("设备 {} 存在旧连接，关闭旧连接", phoneNumber);
            oldChannel.close();
            CHANNEL_DEVICES.remove(oldChannel);
        }
        
        // 绑定新连接
        DEVICE_CHANNELS.put(phoneNumber, channel);
        CHANNEL_DEVICES.put(channel, phoneNumber);
        
        // 标记为已鉴权
        markAsAuthenticated(phoneNumber);
        
        // 标记为在线
        updateOnlineStatus(phoneNumber);
        
        log.info("设备连接绑定成功: 设备={}, 地址={}", phoneNumber, channel.remoteAddress());
    }
    
    /**
     * 更新设备在线状态（心跳时调用）
     * 
     * @param phoneNumber 设备号
     */
    public void updateOnlineStatus(String phoneNumber) {
        try {
            long currentTime = System.currentTimeMillis();
            ONLINE_STATUS_MAP.put(phoneNumber, currentTime);
            log.debug("更新设备在线状态: 设备={}", phoneNumber);
        } catch (Exception e) {
            log.error("更新设备在线状态失败: 设备={}", phoneNumber, e);
        }
    }
    
    /**
     * 检查设备是否在线
     * 
     * @param phoneNumber 设备号
     * @return true=在线, false=离线
     */
    public boolean isOnline(String phoneNumber) {
        try {
            Long lastHeartbeat = ONLINE_STATUS_MAP.get(phoneNumber);
            if (lastHeartbeat == null) {
                return false;
            }
            // 检查是否在过期时间内
            long now = System.currentTimeMillis();
            return (now - lastHeartbeat) <= ONLINE_EXPIRE_MILLIS;
        } catch (Exception e) {
            log.error("检查设备在线状态失败: 设备={}", phoneNumber, e);
            return false;
        }
    }
    
    /**
     * 标记设备为已鉴权状态
     * 
     * @param phoneNumber 设备号
     */
    public void markAsAuthenticated(String phoneNumber) {
        try {
            AUTH_STATUS_MAP.put(phoneNumber, true);
            log.info("设备鉴权成功: 设备={}", phoneNumber);
        } catch (Exception e) {
            log.error("标记设备鉴权状态失败: 设备={}", phoneNumber, e);
        }
    }
    
    /**
     * 检查设备是否已鉴权
     * 
     * @param phoneNumber 设备号
     * @return true=已鉴权, false=未鉴权
     */
    public boolean isAuthenticated(String phoneNumber) {
        try {
            Boolean status = AUTH_STATUS_MAP.get(phoneNumber);
            return Boolean.TRUE.equals(status);
        } catch (Exception e) {
            log.error("检查设备鉴权状态失败: 设备={}", phoneNumber, e);
            return false;
        }
    }
    
    /**
     * 获取设备的Channel
     * 
     * @param phoneNumber 设备号
     * @return Channel，不存在返回null
     */
    public Channel getChannel(String phoneNumber) {
        return DEVICE_CHANNELS.get(phoneNumber);
    }
    
    /**
     * 根据Channel获取设备号
     * 
     * @param channel Netty Channel
     * @return 设备号，不存在返回null
     */
    public String getPhoneNumber(Channel channel) {
        return CHANNEL_DEVICES.get(channel);
    }
    
    /**
     * 连接断开时清理（Netty Handler的channelInactive中调用）
     * 
     * @param channel Netty Channel
     */
    public void onDisconnect(Channel channel) {
        String phoneNumber = CHANNEL_DEVICES.remove(channel);
        if (phoneNumber != null) {
            DEVICE_CHANNELS.remove(phoneNumber);
            
            // 清理在线状态和鉴权状态
            try {
                ONLINE_STATUS_MAP.remove(phoneNumber);
                AUTH_STATUS_MAP.remove(phoneNumber);
                
                log.info("设备连接断开，已清理: 设备={}, 地址={}", phoneNumber, channel.remoteAddress());
            } catch (Exception e) {
                log.error("清理设备状态失败: 设备={}", phoneNumber, e);
            }
            
            // 注意：不清除鉴权码，设备可以使用原鉴权码重连
        }
    }
    
    /**
     * 获取在线设备数量
     */
    public int getOnlineDeviceCount() {
        return DEVICE_CHANNELS.size();
    }
    
    /**
     * 获取实际在线设备数量（排除超时的）
     */
    public int getActualOnlineDeviceCount() {
        long now = System.currentTimeMillis();
        return (int) ONLINE_STATUS_MAP.entrySet().stream()
                .filter(entry -> (now - entry.getValue()) <= ONLINE_EXPIRE_MILLIS)
                .count();
    }
    
    /**
     * 获取已鉴权设备数量
     */
    public int getAuthenticatedDeviceCount() {
        return AUTH_STATUS_MAP.size();
    }
}


