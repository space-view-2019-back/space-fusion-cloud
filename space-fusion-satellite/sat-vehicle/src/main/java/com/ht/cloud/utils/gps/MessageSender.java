package com.ht.cloud.utils.gps;


import com.ht.cloud.model.vo.gps.Msg8001CommonResponse;
import com.ht.cloud.model.vo.gps.Msg8100RegisterResponse;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import lombok.extern.slf4j.Slf4j;

/**
 * 消息发送工具类
 * 
 * 负责将下行消息发送给设备
 * 
 * @author GPS解析系统
 */
@Slf4j
public class MessageSender {
    
    /**
     * 发送0x8100终端注册应答
     * 
     * @param channel 设备连接
     * @param phoneNumber 设备号
     * @param response 应答内容
     * @return 发送是否成功
     */
    public static boolean send8100RegisterResponse(Channel channel, String phoneNumber, Msg8100RegisterResponse response) {
        try {
            byte[] data = MessageEncoder.encode8100RegisterResponse(phoneNumber, response);
            if (data == null) {
                log.error("编码0x8100消息失败");
                return false;
            }
            
            // 打印发送的应答数据
            log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
            log.info("📤 发送应答 0x8100 [长度: {} 字节]", data.length);
            log.info("应答数据(HEX): {}", bytesToHex(data));
            log.info("  设备号: {}", phoneNumber);
            log.info("  结果码: {} ({})", response.getResult(), getResultDescription(response.getResult()));
            log.info("  鉴权码: {}", response.getAuthCode() != null ? response.getAuthCode() : "无");
            log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
            
            channel.writeAndFlush(Unpooled.copiedBuffer(data));
            
            return true;
            
        } catch (Exception e) {
            log.error("发送0x8100消息失败: 设备={}", phoneNumber, e);
            return false;
        }
    }
    
    /**
     * 发送0x8001平台通用应答
     * 
     * @param channel 设备连接
     * @param phoneNumber 设备号
     * @param response 应答内容
     * @return 发送是否成功
     */
    public static boolean send8001CommonResponse(Channel channel, String phoneNumber, Msg8001CommonResponse response) {
        try {
            byte[] data = MessageEncoder.encode8001CommonResponse(phoneNumber, response);
            if (data == null) {
                log.error("编码0x8001消息失败");
                return false;
            }
            
            // 打印发送的应答数据
            log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
            log.info("📤 发送应答 0x8001 [长度: {} 字节]", data.length);
            log.info("应答数据(HEX): {}", bytesToHex(data));
            log.info("  设备号: {}", phoneNumber);
            log.info("  应答消息: 0x{}", String.format("%04X", response.getResponseMessageId()));
            log.info("  结果码: {} ({})", response.getResult(), getResultDescription(response.getResult()));
            log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
            
            channel.writeAndFlush(Unpooled.copiedBuffer(data));
            
            return true;
            
        } catch (Exception e) {
            log.error("发送0x8001消息失败: 设备={}", phoneNumber, e);
            return false;
        }
    }
    
    /**
     * 字节数组转十六进制字符串
     * 用于打印原始数据
     */
    private static String bytesToHex(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return "";
        }
        
        StringBuilder sb = new StringBuilder(bytes.length * 3);
        for (int i = 0; i < bytes.length; i++) {
            if (i > 0 && i % 16 == 0) {
                sb.append("\n                  "); // 换行并对齐
            } else if (i > 0) {
                sb.append(" ");
            }
            sb.append(String.format("%02X", bytes[i] & 0xFF));
        }
        return sb.toString();
    }
    
    /**
     * 获取结果码描述
     */
    private static String getResultDescription(int result) {
        switch (result) {
            case 0:
                return "成功/确认";
            case 1:
                return "失败";
            case 2:
                return "消息有误";
            case 3:
                return "不支持";
            case 4:
                return "报警处理确认";
            default:
                return "未知";
        }
    }
}


