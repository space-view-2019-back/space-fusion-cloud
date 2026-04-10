package com.ht.cloud.service.gps;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;

/**
 * 鉴权码管理服务（内存存储版本）
 * 
 * 负责生成、存储、验证鉴权码
 * 
 * 鉴权码存储策略：
 * 1. 内存存储：使用ConcurrentHashMap，设置过期时间（30天）
 * 2. 定期清理：使用定时任务清理过期的鉴权码
 * 3. 设备重新注册时覆盖旧鉴权码
 * 4. 连接断开不清除鉴权码（设备可能重连）
 * 
 * 注意：内存存储意味着服务重启后鉴权码会丢失，设备需要重新注册
 * 
 * @author GPS解析系统
 */
@Slf4j
@Service
public class AuthCodeService {
    
    /**
     * 鉴权码存储
     * Key: 设备号
     * Value: 鉴权码
     */
    private static final Map<String, String> AUTH_CODE_MAP = new ConcurrentHashMap<>();
    
    /**
     * 鉴权码过期时间存储
     * Key: 设备号
     * Value: 过期时间戳（毫秒）
     */
    private static final Map<String, Long> AUTH_CODE_EXPIRE_MAP = new ConcurrentHashMap<>();
    
    /**
     * 鉴权码过期时间（30天，单位：毫秒）
     */
    private static final long AUTH_CODE_EXPIRE_MILLIS = TimeUnit.DAYS.toMillis(30);
    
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
            Thread thread = new Thread(r, "AuthCode-Cleanup");
            thread.setDaemon(true);
            return thread;
        });
        
        // 每小时执行一次清理任务
        cleanupScheduler.scheduleAtFixedRate(this::cleanupExpiredAuthCodes, 
                1, 1, TimeUnit.HOURS);
        
        log.info("鉴权码管理服务已启动（内存存储模式），定时清理任务已启动");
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
        log.info("鉴权码管理服务已关闭");
    }
    
    /**
     * 清理过期的鉴权码
     */
    private void cleanupExpiredAuthCodes() {
        try {
            long now = System.currentTimeMillis();
            int cleanedCount = 0;
            
            for (Map.Entry<String, Long> entry : AUTH_CODE_EXPIRE_MAP.entrySet()) {
                if (entry.getValue() < now) {
                    String phoneNumber = entry.getKey();
                    AUTH_CODE_MAP.remove(phoneNumber);
                    AUTH_CODE_EXPIRE_MAP.remove(phoneNumber);
                    cleanedCount++;
                    log.debug("清理过期鉴权码: 设备={}", phoneNumber);
                }
            }
            
            if (cleanedCount > 0) {
                log.info("清理过期鉴权码完成: 清理数量={}, 剩余数量={}", 
                        cleanedCount, AUTH_CODE_MAP.size());
            }
        } catch (Exception e) {
            log.error("清理过期鉴权码时发生异常", e);
        }
    }
    
    /**
     * 生成鉴权码
     * 
     * @param phoneNumber 设备号（手机号）
     * @return 鉴权码
     */
    public String generateAuthCode(String phoneNumber) {
        // 生成鉴权码（UUID去掉横线）
        String authCode = UUID.randomUUID().toString().replace("-", "");
        
        // 存储到内存
        AUTH_CODE_MAP.put(phoneNumber, authCode);
        
        // 设置过期时间
        long expireTime = System.currentTimeMillis() + AUTH_CODE_EXPIRE_MILLIS;
        AUTH_CODE_EXPIRE_MAP.put(phoneNumber, expireTime);
        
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
            // 检查是否过期
            Long expireTime = AUTH_CODE_EXPIRE_MAP.get(phoneNumber);
            if (expireTime == null) {
                log.warn("鉴权码不存在: 设备={}", phoneNumber);
                return false;
            }
            
            if (expireTime < System.currentTimeMillis()) {
                log.warn("鉴权码已过期: 设备={}", phoneNumber);
                // 清理过期数据
                AUTH_CODE_MAP.remove(phoneNumber);
                AUTH_CODE_EXPIRE_MAP.remove(phoneNumber);
                return false;
            }
            
            String storedAuthCode = AUTH_CODE_MAP.get(phoneNumber);
            if (storedAuthCode == null) {
                log.warn("鉴权码不存在: 设备={}", phoneNumber);
                return false;
            }
            
            boolean valid = storedAuthCode.equals(authCode);
            
            if (valid) {
                log.info("鉴权码验证成功: 设备={}", phoneNumber);
                // 验证成功后刷新过期时间
                long newExpireTime = System.currentTimeMillis() + AUTH_CODE_EXPIRE_MILLIS;
                AUTH_CODE_EXPIRE_MAP.put(phoneNumber, newExpireTime);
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
            // 检查是否过期
            Long expireTime = AUTH_CODE_EXPIRE_MAP.get(phoneNumber);
            if (expireTime != null && expireTime < System.currentTimeMillis()) {
                log.debug("鉴权码已过期: 设备={}", phoneNumber);
                AUTH_CODE_MAP.remove(phoneNumber);
                AUTH_CODE_EXPIRE_MAP.remove(phoneNumber);
                return null;
            }
            
            return AUTH_CODE_MAP.get(phoneNumber);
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
            AUTH_CODE_MAP.remove(phoneNumber);
            AUTH_CODE_EXPIRE_MAP.remove(phoneNumber);
            log.info("删除鉴权码: 设备={}", phoneNumber);
            
            // TODO: 实际项目中应该同时从数据库删除
            // deviceAuthMapper.deleteAuthCode(phoneNumber);
            
        } catch (Exception e) {
            log.error("删除鉴权码时发生异常: 设备={}", phoneNumber, e);
        }
    }
    
    /**
     * 获取所有鉴权码数量（用于监控）
     * 
     * @return 鉴权码总数
     */
    public int getAuthCodeCount() {
        return AUTH_CODE_MAP.size();
    }
}


