package com.ht.cloud.netty.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 字节字段注解
 * 用于标记DTO字段对应的字节偏移量和数据类型
 * 适用于 JT/T 808、JT/T 794 等字节流协议
 * 
 * 使用示例：
 * <pre>
 * @ByteField(offset = 0, type = DataType.DWORD, description = "报警标志")
 * private long alarmFlag;
 * 
 * @ByteField(offset = 18, type = DataType.WORD, scale = 10.0, description = "速度")
 * private double speed; // 原始值÷10得到km/h
 * </pre>
 * 
 * @author GPS解析系统
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ByteField {
    
    /**
     * 字节偏移量（从0开始）
     * 指定该字段在字节数组中的起始位置
     */
    int offset();
    
    /**
     * 数据类型
     * 指定如何解析字节数据
     */
    DataType type();
    
    /**
     * 字段长度（对于BCD、STRING、BYTES类型需要指定）
     * 对于BYTE、WORD、DWORD类型，此参数会被忽略
     */
    int length() default 0;
    
    /**
     * 缩放因子（用于数值类型的转换）
     * 实际值 = 原始值 / scale
     * 
     * 示例：
     * - 速度字段：原始值单位是0.1km/h，scale=10，得到km/h
     * - 经纬度字段：原始值需要÷1000000，scale=1000000.0
     */
    double scale() default 1.0;
    
    /**
     * 字段描述（可选，用于日志和文档）
     */
    String description() default "";
    
    /**
     * 是否必需字段
     * 如果为true，解析失败时会返回null
     */
    boolean required() default false;
    
    /**
     * 数据类型枚举
     * 定义JT/T 808协议中常用的数据类型
     */
    enum DataType {
        /** 1字节无符号整数 (BYTE, 0-255) */
        BYTE,
        
        /** 2字节无符号整数，大端序 (WORD, 0-65535) */
        WORD,
        
        /** 4字节无符号整数，大端序 (DWORD, 0-4294967295) */
        DWORD,
        
        /** BCD编码（如时间：YY-MM-DD-hh-mm-ss） */
        BCD,
        
        /** 字符串（GBK或UTF-8编码） */
        STRING,
        
        /** 原始字节数组 */
        BYTES
    }
}

