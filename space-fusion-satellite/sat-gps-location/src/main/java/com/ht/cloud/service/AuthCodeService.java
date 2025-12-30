package com.ht.cloud.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 鉴权码管理服务
 * 
 * 负责生成、存储、验证鉴权码
 * 
 * 鉴权码存储策略（行业标准做法）：
 * 1. Redis缓存：用于快速验证，设置过期时间（30天）
 * 2. 数据库：持久化存储（实际项目中应该实现）
 * 3. 设备重新注册时覆盖旧鉴权码
 * 4. 连接断开不清除鉴权码（设备可能重连）
 * 
 * @author GPS解析系统
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthCodeService {
    
    private final RedisTemplate<String, Object> redisTemplate;
    
    /**
     * Redis key前缀
     */
    public static final String AUTH_CODE_PREFIX = "gps:auth:";
    
    /**
     * 鉴权码过期时间（30天）
     */
    private static final long AUTH_CODE_EXPIRE_DAYS = 30;
    
    /**
     * 生成鉴权码
     * 
     * @param phoneNumber 设备号（手机号）
     * @return 鉴权码
     */
    public String generateAuthCode(String phoneNumber) {
        // 生成鉴权码（UUID去掉横线）
        String authCode = UUID.randomUUID().toString().replace("-", "");
        
        // 存储到Redis
        String key = AUTH_CODE_PREFIX + phoneNumber;
        redisTemplate.opsForValue().set(key, authCode, AUTH_CODE_EXPIRE_DAYS, TimeUnit.DAYS);
        
        log.info("生成鉴权码: 设备={}, 鉴权码={}", phoneNumber, authCode);
        
        // TODO: 实际项目中应该同时存储到数据库
        // deviceAuthMapper.saveAuthCode(phoneNumber, authCode);
        
        return authCode;
    }
    
    /**
     * 验证鉴权码
     * 
     * @param phoneNumber 设备号
     * @param authCode 鉴权码
     * @return true=验证成功, false=验证失败
     */
    public boolean validateAuthCode(String phoneNumber, String authCode) {
        try {
            String key = AUTH_CODE_PREFIX + phoneNumber;
            Object storedAuthCode = redisTemplate.opsForValue().get(key);
            
            if (storedAuthCode == null) {
                log.warn("鉴权码不存在: 设备={}", phoneNumber);
                return false;
            }
            
            boolean valid = storedAuthCode.toString().equals(authCode);
            
            if (valid) {
                log.info("鉴权码验证成功: 设备={}", phoneNumber);
                // 验证成功后刷新过期时间
                redisTemplate.expire(key, AUTH_CODE_EXPIRE_DAYS, TimeUnit.DAYS);
            } else {
                log.warn("鉴权码验证失败: 设备={}, 期望={}, 实际={}", 
                        phoneNumber, storedAuthCode, authCode);
            }
            
            return valid;
            
        } catch (Exception e) {
            log.error("验证鉴权码时发生异常: 设备={}", phoneNumber, e);
            return false;
        }
    }
    
    /**
     * 获取鉴权码
     * 
     * @param phoneNumber 设备号
     * @return 鉴权码，不存在返回null
     */
    public String getAuthCode(String phoneNumber) {
        try {
            String key = AUTH_CODE_PREFIX + phoneNumber;
            Object authCode = redisTemplate.opsForValue().get(key);
            return authCode != null ? authCode.toString() : null;
        } catch (Exception e) {
            log.error("获取鉴权码时发生异常: 设备={}", phoneNumber, e);
            return null;
        }
    }
    
    /**
     * 删除鉴权码（注销设备时使用）
     * 
     * @param phoneNumber 设备号
     */
    public void deleteAuthCode(String phoneNumber) {
        try {
            String key = AUTH_CODE_PREFIX + phoneNumber;
            redisTemplate.delete(key);
            log.info("删除鉴权码: 设备={}", phoneNumber);
            
            // TODO: 实际项目中应该同时从数据库删除
            // deviceAuthMapper.deleteAuthCode(phoneNumber);
            
        } catch (Exception e) {
            log.error("删除鉴权码时发生异常: 设备={}", phoneNumber, e);
        }
    }
}


