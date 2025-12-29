package com.ht.cloud.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * GPS数据缓存服务
 * 示例：在Netty Handler中使用Spring依赖注入
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GpsDataCacheService {
    
    private final RedisTemplate<String, Object> redisTemplate;
    
    private static final String GPS_DATA_PREFIX = "gps:location:";
    private static final long CACHE_EXPIRE_HOURS = 24;
    
    /**
     * 缓存GPS位置数据
     * 
     * @param deviceId 设备ID
     * @param latitude 纬度
     * @param longitude 经度
     */
    public void cacheLocation(String deviceId, Double latitude, Double longitude) {
        try {
            String key = GPS_DATA_PREFIX + deviceId;
            String value = String.format("lat:%f,lon:%f", latitude, longitude);
            
            redisTemplate.opsForValue().set(key, value, CACHE_EXPIRE_HOURS, TimeUnit.HOURS);
            
            log.debug("GPS位置数据已缓存: deviceId={}, lat={}, lon={}", deviceId, latitude, longitude);
        } catch (Exception e) {
            log.error("缓存GPS位置数据失败: deviceId={}", deviceId, e);
        }
    }
    
    /**
     * 获取设备最后位置
     * 
     * @param deviceId 设备ID
     * @return 位置信息字符串，格式: "lat:xxx,lon:xxx"
     */
    public String getLastLocation(String deviceId) {
        try {
            String key = GPS_DATA_PREFIX + deviceId;
            Object value = redisTemplate.opsForValue().get(key);
            
            return value != null ? value.toString() : null;
        } catch (Exception e) {
            log.error("获取设备最后位置失败: deviceId={}", deviceId, e);
            return null;
        }
    }
    
    /**
     * 记录设备在线状态
     * 
     * @param deviceId 设备ID
     */
    public void markDeviceOnline(String deviceId) {
        try {
            String key = "gps:online:" + deviceId;
            redisTemplate.opsForValue().set(key, System.currentTimeMillis(), 5, TimeUnit.MINUTES);
            
            log.debug("设备在线状态已更新: deviceId={}", deviceId);
        } catch (Exception e) {
            log.error("更新设备在线状态失败: deviceId={}", deviceId, e);
        }
    }
    
    /**
     * 检查设备是否在线
     * 
     * @param deviceId 设备ID
     * @return true表示在线
     */
    public boolean isDeviceOnline(String deviceId) {
        try {
            String key = "gps:online:" + deviceId;
            Object value = redisTemplate.opsForValue().get(key);
            return value != null;
        } catch (Exception e) {
            log.error("检查设备在线状态失败: deviceId={}", deviceId, e);
            return false;
        }
    }
}

