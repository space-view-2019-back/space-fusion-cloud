package com.ht.cloud.netty.dto;

import com.ht.cloud.netty.annotation.ByteField;
import com.ht.cloud.netty.annotation.ByteField.DataType;
import com.ht.cloud.netty.annotation.MessageType;
import lombok.Data;

/**
 * JT/T 808 - 0x0102 终端鉴权
 * 
 * 协议参考：JT/T 808-2019 表13（终端鉴权消息体）
 * 
 * @author GPS解析系统
 */
@Data
@MessageType(value = 0x0102, description = "终端鉴权", protocol = "JT/T 808")
public class Msg0102TerminalAuth {
    
    /**
     * 鉴权码 (STRING, 可变长度)
     * 由平台下发的鉴权码（注册应答消息中）
     */
    @ByteField(offset = 0, type = DataType.STRING, length = 50, description = "鉴权码", required = true)
    private String authCode;
}

