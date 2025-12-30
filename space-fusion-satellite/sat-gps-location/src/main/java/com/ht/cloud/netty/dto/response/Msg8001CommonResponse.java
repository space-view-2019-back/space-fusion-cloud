package com.ht.cloud.netty.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * JT/T 808 - 0x8001 平台通用应答
 * 
 * 平台对终端消息的通用应答
 * 
 * 协议参考：JT/T 808-2019 表7（平台通用应答消息体）
 * 
 * @author GPS解析系统
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Msg8001CommonResponse {
    
    /**
     * 应答流水号 (WORD, 2字节)
     * 对应终端消息的流水号
     */
    private int responseSerialNumber;
    
    /**
     * 应答ID (WORD, 2字节)
     * 对应终端消息的消息ID
     */
    private int responseMessageId;
    
    /**
     * 结果 (BYTE, 1字节)
     * 0: 成功/确认
     * 1: 失败
     * 2: 消息有误
     * 3: 不支持
     * 4: 报警处理确认
     */
    private int result;
    
    /**
     * 构建成功应答
     */
    public static Msg8001CommonResponse success(int serialNumber, int messageId) {
        return new Msg8001CommonResponse(serialNumber, messageId, 0);
    }
    
    /**
     * 构建失败应答
     */
    public static Msg8001CommonResponse failure(int serialNumber, int messageId) {
        return new Msg8001CommonResponse(serialNumber, messageId, 1);
    }
    
    /**
     * 构建消息有误应答
     */
    public static Msg8001CommonResponse invalid(int serialNumber, int messageId) {
        return new Msg8001CommonResponse(serialNumber, messageId, 2);
    }
    
    /**
     * 构建不支持应答
     */
    public static Msg8001CommonResponse unsupported(int serialNumber, int messageId) {
        return new Msg8001CommonResponse(serialNumber, messageId, 3);
    }
}


