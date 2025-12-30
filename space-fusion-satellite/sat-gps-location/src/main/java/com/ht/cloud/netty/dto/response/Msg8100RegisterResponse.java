package com.ht.cloud.netty.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * JT/T 808 - 0x8100 终端注册应答
 * 
 * 平台对终端注册消息的应答
 * 
 * 协议参考：JT/T 808-2019 表12（终端注册应答消息体）
 * 
 * @author GPS解析系统
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Msg8100RegisterResponse {
    
    /**
     * 应答流水号 (WORD, 2字节)
     * 对应终端注册消息的流水号
     */
    private int responseSerialNumber;
    
    /**
     * 结果 (BYTE, 1字节)
     * 0: 成功
     * 1: 车辆已被注册
     * 2: 数据库中无该车辆
     * 3: 终端已被注册
     * 4: 数据库中无该终端
     */
    private int result;
    
    /**
     * 鉴权码 (STRING, 可变长度)
     * 只有注册成功（result=0）时才有
     */
    private String authCode;
    
    /**
     * 构建成功应答
     */
    public static Msg8100RegisterResponse success(int serialNumber, String authCode) {
        return new Msg8100RegisterResponse(serialNumber, 0, authCode);
    }
    
    /**
     * 构建车辆已注册应答
     */
    public static Msg8100RegisterResponse vehicleRegistered(int serialNumber) {
        return new Msg8100RegisterResponse(serialNumber, 1, "");
    }
    
    /**
     * 构建终端已注册应答
     */
    public static Msg8100RegisterResponse terminalRegistered(int serialNumber) {
        return new Msg8100RegisterResponse(serialNumber, 3, "");
    }
    
    /**
     * 构建数据库无该车辆应答
     */
    public static Msg8100RegisterResponse vehicleNotFound(int serialNumber) {
        return new Msg8100RegisterResponse(serialNumber, 2, "");
    }
    
    /**
     * 构建数据库无该终端应答
     */
    public static Msg8100RegisterResponse terminalNotFound(int serialNumber) {
        return new Msg8100RegisterResponse(serialNumber, 4, "");
    }
}


