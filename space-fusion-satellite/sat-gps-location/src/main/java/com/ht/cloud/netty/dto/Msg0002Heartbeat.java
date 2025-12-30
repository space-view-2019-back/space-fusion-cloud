package com.ht.cloud.netty.dto;

import com.ht.cloud.netty.annotation.MessageType;
import lombok.Data;

/**
 * JT/T 808 - 0x0002 终端心跳
 * 
 * 终端定时发送心跳消息，保持与平台的连接
 * 消息体为空
 * 
 * 协议参考：JT/T 808-2019
 * 
 * @author GPS解析系统
 */
@Data
@MessageType(value = 0x0002, description = "终端心跳", protocol = "JT/T 808")
public class Msg0002Heartbeat {
    // 心跳消息体为空，无需定义字段
    // 仅通过消息ID识别即可
}


