package com.ht.cloud.netty.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 位字段注解
 * 用于从一个数值字段的指定位提取布尔值或小整数
 * 适用于 JT/T 808 协议中的状态位、报警位等位字段解析
 * 
 * 使用示例：
 * <pre>
 * // 先定义源字段
 * @ByteField(offset = 4, type = DataType.DWORD)
 * private long status;
 * 
 * // 然后从源字段提取位
 * @BitField(sourceField = "status", bitOffset = 0, description = "ACC状态")
 * private boolean accOn; // 提取status的bit0
 * 
 * @BitField(sourceField = "status", bitOffset = 1, description = "定位状态")
 * private boolean positioned; // 提取status的bit1
 * </pre>
 * 
 * @author GPS解析系统
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface BitField {
    
    /**
     * 源字段名称（要从哪个字段提取位）
     * 该字段必须是被 @ByteField 标注的数值类型字段
     */
    String sourceField();
    
    /**
     * 位偏移量（从0开始）
     * bit0 是最低位，bit31 是最高位（对于DWORD类型）
     * 
     * JT/T 808 状态位示例（表17）：
     * - bit0: ACC状态
     * - bit1: 定位状态
     * - bit2: 南纬标志
     * - bit3: 西经标志
     * - bit10: 油路状态
     */
    int bitOffset();
    
    /**
     * 位长度（默认1位）
     * - 1位：提取布尔值（0=false, 1=true）
     * - 多位：提取整数值（例如bit10-12提取3位表示加密方式）
     */
    int bitLength() default 1;
    
    /**
     * 是否反转（默认false）
     * - false: 1=true, 0=false
     * - true: 1=false, 0=true
     */
    boolean invert() default false;
    
    /**
     * 描述信息（用于日志和文档）
     */
    String description() default "";
}

