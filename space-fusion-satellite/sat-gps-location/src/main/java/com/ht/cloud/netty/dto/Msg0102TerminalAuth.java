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
     * 
     * length=-1 表示读取整个消息体（从offset到末尾的所有字节）
     * 因为鉴权码长度是可变的，取决于平台下发的鉴权码实际长度
     * 
     * 示例：
     *   鉴权码 "285111" → 6字节 (0x32 0x38 0x35 0x31 0x31 0x31)
     *   鉴权码 "1552955987470" → 13字节
     */
    @ByteField(offset = 0, type = DataType.STRING, length = -1, description = "鉴权码", required = true)
    private String authCode;
}

