package com.ht.cloud.netty.handler;


import com.ht.cloud.netty.GpsDataParser;

/**
 * 消息处理器接口
 * 不同的消息ID对应不同的处理器实现
 * 
 * 支持的消息类型：
 * - 0x0100: 终端注册
 * - 0x0200: 位置信息汇报
 * - 0x8201: 位置信息查询
 * - 0x0201: 位置信息查询应答
 * - 更多...
 */
public interface MessageHandler {
    
    /**
     * 获取该处理器支持的消息ID
     * 
     * @return 消息ID（如0x0200）
     */
    int getMessageId();
    
    /**
     * 解析消息体
     * 
     * @param body 消息体字节数组
     * @param gpsData 已解析的GPS数据对象（包含消息头信息）
     * @return 解析后的消息对象
     */
    Object parseMessageBody(byte[] body, GpsDataParser.GpsData gpsData);
}

