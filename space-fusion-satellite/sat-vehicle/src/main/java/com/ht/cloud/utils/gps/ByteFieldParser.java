package com.ht.cloud.utils.gps;

import com.ht.cloud.GpsDataType;
import com.ht.cloud.annotation.BitField;
import com.ht.cloud.annotation.ByteField;
import lombok.extern.slf4j.Slf4j;

import java.lang.reflect.Field;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 通用字节字段解析器
 * 通过反射和注解自动解析字节数组到DTO
 * 支持 JT/T 808、JT/T 794 等字节流协议
 * 
 * 使用示例：
 * <pre>
 * // 定义DTO
 * @Data
 * public class LocationInfoDTO {
 *     @ByteField(offset = 0, type = DataType.DWORD)
 *     private long alarmFlag;
 *     
 *     @BitField(sourceField = "alarmFlag", bitOffset = 0)
 *     private boolean emergencyAlarm;
 * }
 * 
 * // 解析
 * LocationInfoDTO dto = ByteFieldParser.parse(bytes, LocationInfoDTO.class);
 * </pre>
 * 
 * @author GPS解析系统
 */
@Slf4j
public class ByteFieldParser {
    
    /**
     * 解析字节数组到指定的DTO对象
     * 
     * @param data 字节数组（消息体）
     * @param targetClass 目标类型
     * @param <T> 泛型类型
     * @return 解析后的对象，失败返回null
     */
    public static <T> T parse(byte[] data, Class<T> targetClass) {
        return parse(data, targetClass, StandardCharsets.UTF_8);
    }
    
    /**
     * 解析字节数组到指定的DTO对象（指定字符串编码）
     * 
     * @param data 字节数组（消息体）
     * @param targetClass 目标类型
     * @param charset 字符串编码（用于STRING类型）
     * @param <T> 泛型类型
     * @return 解析后的对象，失败返回null
     */
    public static <T> T parse(byte[] data, Class<T> targetClass, Charset charset) {
        if (data == null || targetClass == null) {
            log.error("字节数据或目标类为null");
            return null;
        }
        
        try {
            // 创建目标对象实例
            T instance = targetClass.getDeclaredConstructor().newInstance();
            
            // 第一阶段：解析 @ByteField 注解的字段
            Map<String, Object> fieldValues = new HashMap<>();
            Field[] fields = targetClass.getDeclaredFields();
            
            for (Field field : fields) {
                ByteField byteField = field.getAnnotation(ByteField.class);
                if (byteField != null) {
                    Object value = parseByteField(data, byteField, field.getType(), charset);
                    if (value != null) {
                        field.setAccessible(true);
                        field.set(instance, value);
                        fieldValues.put(field.getName(), value);
                        
                        log.debug("解析字段 {}: offset={}, type={}, value={}", 
                                field.getName(), byteField.offset(), byteField.type(), value);
                    } else if (byteField.required()) {
                        log.error("必需字段 {} 解析失败", field.getName());
                        return null;
                    }
                }
            }
            
            // 第二阶段：解析 @BitField 注解的字段（依赖第一阶段的结果）
            for (Field field : fields) {
                BitField bitField = field.getAnnotation(BitField.class);
                if (bitField != null) {
                    Object sourceValue = fieldValues.get(bitField.sourceField());
                    if (sourceValue instanceof Number) {
                        long numValue = ((Number) sourceValue).longValue();
                        boolean bitValue = extractBit(numValue, bitField.bitOffset(), 
                                                     bitField.bitLength());
                        if (bitField.invert()) {
                            bitValue = !bitValue;
                        }
                        
                        field.setAccessible(true);
                        field.set(instance, bitValue);
                        
                        log.debug("解析位字段 {}: source={}, bit={}, value={}", 
                                field.getName(), bitField.sourceField(), bitField.bitOffset(), bitValue);
                    } else {
                        log.warn("位字段 {} 的源字段 {} 不是数值类型或未找到", 
                                field.getName(), bitField.sourceField());
                    }
                }
            }
            
            return instance;
            
        } catch (Exception e) {
            log.error("解析字节数据到对象时发生异常: {}", targetClass.getSimpleName(), e);
            return null;
        }
    }
    
    /**
     * 解析单个字节字段
     */
    private static Object parseByteField(byte[] data, ByteField annotation, 
                                        Class<?> fieldType, Charset charset) {
        int offset = annotation.offset();
        GpsDataType type = annotation.type();
        int length = annotation.length();
        double scale = annotation.scale();
        
        // 检查数据长度
        int requiredLength = getRequiredLength(type, length);
        if (offset + requiredLength > data.length) {
            log.warn("字节偏移量超出范围: offset={}, required={}, actual={}", 
                    offset, requiredLength, data.length);
            return null;
        }
        
        try {
            switch (type) {
                case BYTE:
                    int byteValue = data[offset] & 0xFF;
                    return convertToFieldType(byteValue / scale, fieldType);
                    
                case WORD:
                    int wordValue = readWord(data, offset);
                    return convertToFieldType(wordValue / scale, fieldType);
                    
                case DWORD:
                    long dwordValue = readDWord(data, offset);
                    return convertToFieldType(dwordValue / scale, fieldType);
                    
                case BCD:
                    byte[] bcdBytes = new byte[length];
                    System.arraycopy(data, offset, bcdBytes, 0, length);
                    return bcdToTimeString(bcdBytes);
                    
                case STRING:
                    // 支持动态长度：length=-1表示读取从offset到末尾的所有字节
                    int actualLength = length;
                    if (length <= 0) {
                        actualLength = data.length - offset;
                    }
                    // 确保不越界
                    actualLength = Math.min(actualLength, data.length - offset);
                    
                    byte[] strBytes = new byte[actualLength];
                    System.arraycopy(data, offset, strBytes, 0, actualLength);
                    return new String(strBytes, charset).trim();
                    
                case BYTES:
                    byte[] bytes = new byte[length];
                    System.arraycopy(data, offset, bytes, 0, length);
                    return bytes;
                    
                default:
                    log.warn("不支持的数据类型: {}", type);
                    return null;
            }
        } catch (Exception e) {
            log.error("解析字段时发生异常: offset={}, type={}", offset, type, e);
            return null;
        }
    }
    
    /**
     * 获取数据类型所需的字节长度
     */
    private static int getRequiredLength(GpsDataType type, int specifiedLength) {
        switch (type) {
            case BYTE:
                return 1;
            case WORD:
                return 2;
            case DWORD:
                return 4;
            case BCD:
            case STRING:
            case BYTES:
                return specifiedLength;
            default:
                return 0;
        }
    }
    
    /**
     * 将数值转换为目标字段类型
     */
    private static Object convertToFieldType(double value, Class<?> fieldType) {
        if (fieldType == int.class || fieldType == Integer.class) {
            return (int) value;
        } else if (fieldType == long.class || fieldType == Long.class) {
            return (long) value;
        } else if (fieldType == double.class || fieldType == Double.class) {
            return value;
        } else if (fieldType == float.class || fieldType == Float.class) {
            return (float) value;
        } else if (fieldType == short.class || fieldType == Short.class) {
            return (short) value;
        } else if (fieldType == byte.class || fieldType == Byte.class) {
            return (byte) value;
        }
        return value;
    }
    
    /**
     * 从数值中提取指定位
     * 
     * @param value 源数值
     * @param bitOffset 位偏移量（从0开始）
     * @param bitLength 位长度
     * @return 布尔值（单位）或整数值（多位，返回是否非零）
     */
    private static boolean extractBit(long value, int bitOffset, int bitLength) {
        if (bitLength == 1) {
            // 单位提取
            return ((value >> bitOffset) & 0x01) != 0;
        } else {
            // 多位提取（返回是否非零）
            long mask = (1L << bitLength) - 1;
            return ((value >> bitOffset) & mask) != 0;
        }
    }
    
    /**
     * 提取多位整数值
     * 
     * @param value 源数值
     * @param bitOffset 位偏移量
     * @param bitLength 位长度
     * @return 提取的整数值
     */
    public static int extractBitValue(long value, int bitOffset, int bitLength) {
        long mask = (1L << bitLength) - 1;
        return (int) ((value >> bitOffset) & mask);
    }
    
    /**
     * 读取WORD类型数据（2字节，大端序）
     */
    private static int readWord(byte[] data, int offset) {
        return ((data[offset] & 0xFF) << 8) | (data[offset + 1] & 0xFF);
    }
    
    /**
     * 读取DWORD类型数据（4字节，大端序）
     */
    private static long readDWord(byte[] data, int offset) {
        return ((data[offset] & 0xFFL) << 24)
                | ((data[offset + 1] & 0xFFL) << 16)
                | ((data[offset + 2] & 0xFFL) << 8)
                | (data[offset + 3] & 0xFFL);
    }
    
    /**
     * BCD码转时间字符串
     * YY-MM-DD-hh-mm-ss
     * 
     * @param bcd BCD编码的字节数组
     * @return 时间字符串，格式: 20YY-MM-DD-hh:mm:ss
     */
    private static String bcdToTimeString(byte[] bcd) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bcd.length; i++) {
            int high = (bcd[i] >> 4) & 0x0F;
            int low = bcd[i] & 0x0F;
            
            sb.append(high).append(low);
            
            if (i == 0 || i == 1 || i == 2) {
                sb.append("-");
            } else if (i == 3 || i == 4) {
                sb.append(":");
            }
        }
        return "20" + sb.toString(); // 补充世纪位
    }
}

