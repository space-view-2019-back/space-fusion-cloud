package com.ht.cloud.utils.gps;

import lombok.extern.slf4j.Slf4j;

/**
 * 转义处理工具类
 * 
 * 根据JT/T 794协议规定：
 * - 标识位使用 0x7e 表示
 * - 如果校验码、消息头以及消息体中出现 0x7e，则要进行转义处理
 * - 如果校验码、消息头以及消息体中出现 0x7d，也要进行转义处理
 * 
 * 转义规则：
 * - 发送消息时：0x7e → 0x7d 0x02，0x7d → 0x7d 0x01
 * - 接收消息时：0x7d 0x02 → 0x7e，0x7d 0x01 → 0x7d
 */
@Slf4j
public class EscapeUtils {
    
    /**
     * 发送消息时的转义处理
     * 将消息中的特殊字符进行转义
     * - 0x7e → 0x7d 0x02
     * - 0x7d → 0x7d 0x01
     * 
     * @param data 原始数据（不含首尾0x7e标识位）
     * @return 转义后的数据
     */
    public static byte[] escape(byte[] data) {
        if (data == null || data.length == 0) {
            return data;
        }
        
        // 统计需要转义的字节数
        int escapeCount = 0;
        for (byte b : data) {
            if (b == 0x7e || b == 0x7d) {
                escapeCount++;
            }
        }
        
        // 如果没有需要转义的字节，直接返回原数据
        if (escapeCount == 0) {
            return data;
        }
        
        // 创建转义后的数组（每个需要转义的字节会变成2个字节）
        byte[] result = new byte[data.length + escapeCount];
        int j = 0;
        
        for (byte b : data) {
            if (b == 0x7e) {
                // 0x7e → 0x7d 0x02
                result[j++] = 0x7d;
                result[j++] = 0x02;
            } else if (b == 0x7d) {
                // 0x7d → 0x7d 0x01
                result[j++] = 0x7d;
                result[j++] = 0x01;
            } else {
                result[j++] = b;
            }
        }
        
        log.debug("转义处理：原始长度={}, 转义后长度={}, 转义字节数={}", 
            data.length, result.length, escapeCount);
        
        return result;
    }
    
    /**
     * 接收消息时的转义还原
     * 将转义字符还原为原始字符
     * - 0x7d 0x02 → 0x7e
     * - 0x7d 0x01 → 0x7d
     * 
     * @param data 转义后的数据（不含首尾0x7e标识位）
     * @return 还原后的数据
     */
    public static byte[] unescape(byte[] data) {
        if (data == null || data.length == 0) {
            return data;
        }
        
        // 统计需要还原的转义序列数量
        int unescapeCount = 0;
        for (int i = 0; i < data.length - 1; i++) {
            if (data[i] == 0x7d && (data[i + 1] == 0x01 || data[i + 1] == 0x02)) {
                unescapeCount++;
                i++; // 跳过下一个字节
            }
        }
        
        // 如果没有转义序列，直接返回原数据
        if (unescapeCount == 0) {
            return data;
        }
        
        // 创建还原后的数组
        byte[] result = new byte[data.length - unescapeCount];
        int j = 0;
        
        for (int i = 0; i < data.length; i++) {
            if (data[i] == 0x7d && i + 1 < data.length) {
                if (data[i + 1] == 0x02) {
                    // 0x7d 0x02 → 0x7e
                    result[j++] = 0x7e;
                    i++; // 跳过0x02
                } else if (data[i + 1] == 0x01) {
                    // 0x7d 0x01 → 0x7d
                    result[j++] = 0x7d;
                    i++; // 跳过0x01
                } else {
                    // 不是有效的转义序列，保持原样
                    result[j++] = data[i];
                }
            } else {
                result[j++] = data[i];
            }
        }
        
        log.debug("转义还原：原始长度={}, 还原后长度={}, 还原字节对数={}", 
            data.length, result.length, unescapeCount);
        
        return result;
    }
    
    /**
     * 计算校验码
     * 从消息头开始，同后一字节进行异或(XOR)运算，直到校验码前一个字节
     * 
     * @param data 数据数组
     * @param start 开始位置（包含）
     * @param end 结束位置（不包含）
     * @return 校验码
     */
    public static byte calculateChecksum(byte[] data, int start, int end) {
        byte checksum = 0;
        for (int i = start; i < end; i++) {
            checksum ^= data[i];
        }
        return checksum;
    }
    
    /**
     * 构建完整的消息包
     * 包含起始标识位、消息头、消息体、校验码、结束标识位
     * 并对消息头、消息体、校验码进行转义处理
     * 
     * @param messageHeader 消息头（未转义）
     * @param messageBody 消息体（未转义，可为null）
     * @return 完整的消息包（包含首尾0x7e，已转义）
     */
    public static byte[] buildMessage(byte[] messageHeader, byte[] messageBody) {
        if (messageHeader == null) {
            throw new IllegalArgumentException("消息头不能为空");
        }
        
        // 计算消息内容长度（消息头 + 消息体）
        int bodyLength = (messageBody != null) ? messageBody.length : 0;
        byte[] content = new byte[messageHeader.length + bodyLength];
        
        // 复制消息头
        System.arraycopy(messageHeader, 0, content, 0, messageHeader.length);
        
        // 复制消息体（如果有）
        if (bodyLength > 0) {
            System.arraycopy(messageBody, 0, content, messageHeader.length, bodyLength);
        }
        
        // 计算校验码（对整个内容进行异或）
        byte checksum = calculateChecksum(content, 0, content.length);
        
        // 创建包含校验码的完整内容
        byte[] contentWithChecksum = new byte[content.length + 1];
        System.arraycopy(content, 0, contentWithChecksum, 0, content.length);
        contentWithChecksum[content.length] = checksum;
        
        // 对内容进行转义处理
        byte[] escapedContent = escape(contentWithChecksum);
        
        // 添加首尾标识位 0x7e
        byte[] result = new byte[escapedContent.length + 2];
        result[0] = 0x7e; // 起始标识位
        System.arraycopy(escapedContent, 0, result, 1, escapedContent.length);
        result[result.length - 1] = 0x7e; // 结束标识位
        
        log.debug("构建消息包：消息头长度={}, 消息体长度={}, 校验码=0x{}, 转义后长度={}, 最终长度={}", 
            messageHeader.length, bodyLength, 
            String.format("%02X", checksum & 0xFF),
            escapedContent.length, result.length);
        
        return result;
    }
}

