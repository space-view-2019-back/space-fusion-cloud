package com.ht.cloud.netty.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 消息类型注解
 * 
 * 标记DTO类对应的JT/T 808/794消息ID
 * 使用此注解后，DTO会自动注册到通用Handler中，无需手动创建Handler
 * 
 * 使用示例：
 * <pre>
 * @Data
 * @MessageType(messageId = 0x0200, description = "位置信息汇报")
 * public class Msg0200LocationInfo {
 *     @ByteField(offset = 0, type = DataType.DWORD)
 *     private long alarmFlag;
 *     // ...
 * }
 * </pre>
 * 
 * @author GPS解析系统
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface MessageType {
    
    /**
     * 消息ID（如0x0200）
     * 
     * 常见消息ID：
     * - 0x0100: 终端注册
     * - 0x0102: 终端鉴权
     * - 0x0200: 位置信息汇报
     * - 0x0704: 定位数据批量上传
     * - 0x0801: 多媒体数据上传
     */
    int value();
    
    /**
     * 消息描述（用于日志和文档）
     */
    String description() default "";
    
    /**
     * 协议版本
     * 例如：JT/T 808-2019, JT/T 794-2019
     */
    String protocol() default "JT/T 808";
}

