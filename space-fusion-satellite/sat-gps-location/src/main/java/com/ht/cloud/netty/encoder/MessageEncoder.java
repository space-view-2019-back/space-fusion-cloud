package com.ht.cloud.netty.encoder;

import com.ht.cloud.netty.EscapeUtils;
import com.ht.cloud.netty.dto.response.Msg8001CommonResponse;
import com.ht.cloud.netty.dto.response.Msg8100RegisterResponse;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;

/**
 * JT/T 808消息编码器
 * 
 * 负责将下行消息对象编码为符合JT/T 808协议的字节流
 * 
 * 消息格式：
 * 0x7E + 消息头 + 消息体 + 校验码 + 0x7E
 * 
 * @author GPS解析系统
 */
@Slf4j
public class MessageEncoder {
    
    /**
     * 消息起止标识
     */
    private static final byte FLAG = 0x7E;
    
    /**
     * 平台流水号（全局自增）
     */
    private static int platformSerialNumber = 1;
    
    /**
     * 获取下一个流水号
     */
    private static synchronized int getNextSerialNumber() {
        if (platformSerialNumber >= 0xFFFF) {
            platformSerialNumber = 1;
        }
        return platformSerialNumber++;
    }
    
    /**
     * 编码0x8100终端注册应答
     * 
     * @param phoneNumber 设备号（BCD码，6字节）
     * @param response 应答内容
     * @return 编码后的字节数组
     */
    public static byte[] encode8100RegisterResponse(String phoneNumber, Msg8100RegisterResponse response) {
        try {
            ByteBuf bodyBuf = Unpooled.buffer();
            
            // 应答流水号 (WORD, 2字节)
            bodyBuf.writeShort(response.getResponseSerialNumber());
            
            // 结果 (BYTE, 1字节)
            bodyBuf.writeByte(response.getResult());
            
            // 鉴权码 (STRING)
            if (response.getResult() == 0 && response.getAuthCode() != null) {
                byte[] authCodeBytes = response.getAuthCode().getBytes(StandardCharsets.UTF_8);
                bodyBuf.writeBytes(authCodeBytes);
            }
            
            byte[] body = new byte[bodyBuf.readableBytes()];
            bodyBuf.readBytes(body);
            bodyBuf.release();
            
            // 构建完整消息
            return buildMessage(0x8100, phoneNumber, body);
            
        } catch (Exception e) {
            log.error("编码0x8100消息失败", e);
            return null;
        }
    }
    
    /**
     * 编码0x8001平台通用应答
     * 
     * @param phoneNumber 设备号（BCD码，6字节）
     * @param response 应答内容
     * @return 编码后的字节数组
     */
    public static byte[] encode8001CommonResponse(String phoneNumber, Msg8001CommonResponse response) {
        try {
            ByteBuf bodyBuf = Unpooled.buffer();
            
            // 应答流水号 (WORD, 2字节)
            bodyBuf.writeShort(response.getResponseSerialNumber());
            
            // 应答ID (WORD, 2字节)
            bodyBuf.writeShort(response.getResponseMessageId());
            
            // 结果 (BYTE, 1字节)
            bodyBuf.writeByte(response.getResult());
            
            byte[] body = new byte[bodyBuf.readableBytes()];
            bodyBuf.readBytes(body);
            bodyBuf.release();
            
            // 构建完整消息
            return buildMessage(0x8001, phoneNumber, body);
            
        } catch (Exception e) {
            log.error("编码0x8001消息失败", e);
            return null;
        }
    }
    
    /**
     * 构建完整消息
     * 
     * @param messageId 消息ID
     * @param phoneNumber 设备号（BCD[6]）
     * @param body 消息体
     * @return 完整消息字节数组
     */
    private static byte[] buildMessage(int messageId, String phoneNumber, byte[] body) {
        ByteBuf buf = Unpooled.buffer();
        
        try {
            // 1. 消息ID (WORD, 2字节)
            buf.writeShort(messageId);
            
            // 2. 消息体属性 (WORD, 2字节)
            int bodyLength = body != null ? body.length : 0;
            int bodyProperty = bodyLength & 0x3FF; // bit0-9: 消息体长度
            // bit10-12: 加密方式，默认0
            // bit13: 分包，默认0
            // bit14-15: 保留
            buf.writeShort(bodyProperty);
            
            // 3. 终端手机号 (BCD[6], 6字节)
            byte[] phoneBcd = stringToBcd(phoneNumber, 6);
            buf.writeBytes(phoneBcd);
            
            // 4. 消息流水号 (WORD, 2字节)
            int serialNumber = getNextSerialNumber();
            buf.writeShort(serialNumber);
            
            // 5. 消息体（可选）
            if (body != null && body.length > 0) {
                buf.writeBytes(body);
            }
            
            // 6. 计算校验码
            byte[] dataToCheck = new byte[buf.readableBytes()];
            buf.getBytes(0, dataToCheck);
            byte checksum = calculateChecksum(dataToCheck);
            buf.writeByte(checksum);
            
            // 7. 读取所有数据
            byte[] allData = new byte[buf.readableBytes()];
            buf.readBytes(allData);
            
            // 8. 转义处理
            byte[] escaped = EscapeUtils.escape(allData);
            
            // 9. 添加标识位
            ByteBuf finalBuf = Unpooled.buffer();
            finalBuf.writeByte(FLAG);
            finalBuf.writeBytes(escaped);
            finalBuf.writeByte(FLAG);
            
            byte[] result = new byte[finalBuf.readableBytes()];
            finalBuf.readBytes(result);
            finalBuf.release();
            
            log.debug("消息编码完成: 0x{}, 设备={}, 长度={}", 
                    String.format("%04X", messageId), phoneNumber, result.length);
            
            return result;
            
        } finally {
            buf.release();
        }
    }
    
    /**
     * 字符串转BCD码（8421码）
     * 每个字节的高4位和低4位分别表示一个十进制数字
     * 
     * 示例：
     *   输入："085750216289"
     *   输出：[0x08, 0x57, 0x50, 0x21, 0x62, 0x89]
     * 
     * @param str 数字字符串（如"085750216289"）
     * @param length 目标长度（字节数）
     * @return BCD字节数组
     */
    private static byte[] stringToBcd(String str, int length) {
        byte[] bcd = new byte[length];
        
        // 只保留数字
        str = str.replaceAll("[^0-9]", "");
        
        // 补齐到偶数位
        if (str.length() % 2 != 0) {
            str = "0" + str;
        }
        
        // 补齐到目标长度
        while (str.length() < length * 2) {
            str = "0" + str;
        }
        
        // 截取到目标长度（从右侧开始取）
        if (str.length() > length * 2) {
            str = str.substring(str.length() - length * 2);
        }
        
        // 转换为BCD码：每个字节的高4位和低4位分别存储一个十进制数字
        for (int i = 0; i < length && i * 2 < str.length(); i++) {
            int high = str.charAt(i * 2) - '0';      // 高4位（十进制数字 0-9）
            int low = str.charAt(i * 2 + 1) - '0';   // 低4位（十进制数字 0-9）
            bcd[i] = (byte) ((high << 4) | low);     // 组合成一个字节
        }
        
        return bcd;
    }
    
    /**
     * 计算校验码（异或校验）
     * 
     * @param data 数据
     * @return 校验码
     */
    private static byte calculateChecksum(byte[] data) {
        byte checksum = 0;
        for (byte b : data) {
            checksum ^= b;
        }
        return checksum;
    }
}


