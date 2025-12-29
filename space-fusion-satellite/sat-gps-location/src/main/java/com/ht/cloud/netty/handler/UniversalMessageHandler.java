package com.ht.cloud.netty.handler;

import com.ht.cloud.netty.GpsDataParser;
import com.ht.cloud.netty.annotation.MessageType;
import com.ht.cloud.netty.dto.AdditionalInfo;
import com.ht.cloud.netty.dto.Msg0200LocationInfo;
import com.ht.cloud.netty.parser.ByteFieldParser;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 通用注解驱动消息处理器
 * 
 * 自动扫描所有带 @MessageType 注解的DTO类
 * 根据消息ID自动解析，无需为每个消息创建Handler
 * 
 * 支持 JT/T 808 和 JT/T 794 的所有消息类型
 * 
 * @author GPS解析系统
 */
@Slf4j
public class UniversalMessageHandler {
    
    /**
     * 消息类型注册表
     * Key: 消息ID (如0x0200)
     * Value: 对应的DTO类
     */
    private static final Map<Integer, Class<?>> MESSAGE_TYPE_REGISTRY = new HashMap<>();
    
    /**
     * 消息描述映射
     */
    private static final Map<Integer, String> MESSAGE_DESCRIPTIONS = new HashMap<>();
    
    // 静态初始化，自动扫描并注册所有消息类型
    static {
        scanAndRegisterMessageTypes();
    }
    
    /**
     * 扫描并注册所有带 @MessageType 注解的DTO类
     */
    private static void scanAndRegisterMessageTypes() {
        try {
            // 获取DTO包路径
            String packageName = "com.ht.cloud.netty.dto";
            String packagePath = packageName.replace('.', '/');
            ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
            URL resource = classLoader.getResource(packagePath);
            
            if (resource == null) {
                log.warn("未找到DTO包: {}", packageName);
                return;
            }
            
            File directory = new File(resource.getFile());
            if (!directory.exists()) {
                log.warn("DTO目录不存在: {}", directory.getAbsolutePath());
                return;
            }
            
            // 扫描所有.class文件
            File[] files = directory.listFiles((dir, name) -> name.endsWith(".class"));
            if (files == null) {
                return;
            }
            
            for (File file : files) {
                String className = packageName + "." + file.getName().replace(".class", "");
                try {
                    Class<?> clazz = Class.forName(className);
                    MessageType annotation = clazz.getAnnotation(MessageType.class);
                    
                    if (annotation != null) {
                        int messageId = annotation.value();
                        MESSAGE_TYPE_REGISTRY.put(messageId, clazz);
                        MESSAGE_DESCRIPTIONS.put(messageId, annotation.description());
                        
                        log.info("注册消息类型: 0x{} -> {} ({})", 
                                String.format("%04X", messageId),
                                clazz.getSimpleName(),
                                annotation.description());
                    }
                } catch (ClassNotFoundException e) {
                    log.debug("跳过类: {}", className);
                }
            }
            
            log.info("消息类型注册完成，共注册 {} 个消息类型", MESSAGE_TYPE_REGISTRY.size());
            
        } catch (Exception e) {
            log.error("扫描消息类型时发生异常", e);
        }
    }
    
    /**
     * 手动注册消息类型
     */
    public static void registerMessageType(Class<?> dtoClass) {
        MessageType annotation = dtoClass.getAnnotation(MessageType.class);
        if (annotation != null) {
            int messageId = annotation.value();
            MESSAGE_TYPE_REGISTRY.put(messageId, dtoClass);
            MESSAGE_DESCRIPTIONS.put(messageId, annotation.description());
            log.info("手动注册消息类型: 0x{} -> {}", 
                    String.format("%04X", messageId), dtoClass.getSimpleName());
        }
    }
    
    /**
     * 解析消息体（通用方法）
     * 
     * @param messageId 消息ID
     * @param body 消息体字节数组
     * @param gpsData GPS数据对象
     * @return 解析后的DTO对象
     */
    public static Object parseMessageBody(int messageId, byte[] body, GpsDataParser.GpsData gpsData) {
        // 根据消息ID查找对应的DTO类
        Class<?> dtoClass = MESSAGE_TYPE_REGISTRY.get(messageId);
        
        if (dtoClass == null) {
            log.debug("未注册消息ID 0x{} 的DTO类", String.format("%04X", messageId));
            return null;
        }
        
        try {
            // 使用ByteFieldParser自动解析
            Object result = ByteFieldParser.parse(body, dtoClass);
            
            if (result == null) {
                log.error("消息解析失败: 0x{}", String.format("%04X", messageId));
                return null;
            }
            
            // 特殊处理：位置信息需要解析附加信息
            if (messageId == 0x0200 && body.length > 28 && result instanceof Msg0200LocationInfo) {
                Msg0200LocationInfo locationInfo = (Msg0200LocationInfo) result;
                List<AdditionalInfo> additionalInfoList = AdditionalInfoParser.parse(body, 28);
                locationInfo.setAdditionalInfoList(additionalInfoList);
            }
            
            log.debug("消息解析成功: 0x{} -> {}", 
                    String.format("%04X", messageId), 
                    dtoClass.getSimpleName());
            
            return result;
            
        } catch (Exception e) {
            log.error("解析消息 0x{} 时发生异常", String.format("%04X", messageId), e);
            return null;
        }
    }
    
    /**
     * 检查是否支持某个消息ID
     */
    public static boolean supports(int messageId) {
        return MESSAGE_TYPE_REGISTRY.containsKey(messageId);
    }
    
    /**
     * 获取消息描述
     */
    public static String getMessageDescription(int messageId) {
        return MESSAGE_DESCRIPTIONS.getOrDefault(messageId, "未知消息");
    }
    
    /**
     * 获取所有已注册的消息ID
     */
    public static Map<Integer, Class<?>> getRegisteredMessageTypes() {
        return new HashMap<>(MESSAGE_TYPE_REGISTRY);
    }
}

