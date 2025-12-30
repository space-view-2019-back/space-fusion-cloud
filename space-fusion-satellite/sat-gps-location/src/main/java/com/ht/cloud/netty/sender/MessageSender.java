package com.ht.cloud.netty.sender;

import com.ht.cloud.netty.dto.response.Msg8001CommonResponse;
import com.ht.cloud.netty.dto.response.Msg8100RegisterResponse;
import com.ht.cloud.netty.encoder.MessageEncoder;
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
            
            channel.writeAndFlush(Unpooled.copiedBuffer(data));
            
            log.info("发送0x8100注册应答: 设备={}, 结果={}, 鉴权码={}", 
                    phoneNumber, response.getResult(), 
                    response.getAuthCode() != null ? response.getAuthCode() : "无");
            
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
            
            channel.writeAndFlush(Unpooled.copiedBuffer(data));
            
            log.info("发送0x8001通用应答: 设备={}, 应答消息=0x{}, 结果={}", 
                    phoneNumber, 
                    String.format("%04X", response.getResponseMessageId()),
                    response.getResult());
            
            return true;
            
        } catch (Exception e) {
            log.error("发送0x8001消息失败: 设备={}", phoneNumber, e);
            return false;
        }
    }
}


