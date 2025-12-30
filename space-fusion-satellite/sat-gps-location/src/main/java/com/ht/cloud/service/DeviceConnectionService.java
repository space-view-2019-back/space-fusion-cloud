package com.ht.cloud.service;

import io.netty.channel.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * 设备连接管理服务
 * 
 * 负责管理设备的连接状态和Channel
 * 
 * 管理策略：
 * 1. Channel映射：内存Map（设备号→Channel）
 * 2. 在线状态：Redis（设备号→最后心跳时间）
 * 3. 连接断开：清理Channel和在线状态
 * 4. 不清除鉴权码（设备可能重连）
 * 
 * @author GPS解析系统
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeviceConnectionService {
    
    private final RedisTemplate<String, Object> redisTemplate;
    
    /**
     * 设备Channel映射表
     * Key: 设备号（手机号）
     * Value: Netty Channel
     */
    private static final ConcurrentHashMap<String, Channel> DEVICE_CHANNELS = new ConcurrentHashMap<>();
    
    /**
     * Channel到设备号的反向映射
     * 用于连接断开时快速查找设备号
     */
    private static final ConcurrentHashMap<Channel, String> CHANNEL_DEVICES = new ConcurrentHashMap<>();
    
    /**
     * Redis key前缀
     */
    private static final String ONLINE_PREFIX = "gps:online:";
    private static final String AUTH_STATUS_PREFIX = "gps:auth_status:";
    
    /**
     * 在线状态过期时间（5分钟，心跳间隔一般30-60秒）
     */
    private static final long ONLINE_EXPIRE_MINUTES = 5;
    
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
            String key = ONLINE_PREFIX + phoneNumber;
            long currentTime = System.currentTimeMillis();
            redisTemplate.opsForValue().set(key, currentTime, ONLINE_EXPIRE_MINUTES, TimeUnit.MINUTES);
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
            String key = ONLINE_PREFIX + phoneNumber;
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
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
            String key = AUTH_STATUS_PREFIX + phoneNumber;
            redisTemplate.opsForValue().set(key, true, 1, TimeUnit.DAYS);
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
            String key = AUTH_STATUS_PREFIX + phoneNumber;
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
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
            
            // 清理在线状态
            try {
                String onlineKey = ONLINE_PREFIX + phoneNumber;
                redisTemplate.delete(onlineKey);
                
                String authKey = AUTH_STATUS_PREFIX + phoneNumber;
                redisTemplate.delete(authKey);
                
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
}


