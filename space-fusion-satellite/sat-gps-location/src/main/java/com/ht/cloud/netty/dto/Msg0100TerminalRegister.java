package com.ht.cloud.netty.dto;

import com.ht.cloud.netty.annotation.ByteField;
import com.ht.cloud.netty.annotation.ByteField.DataType;
import com.ht.cloud.netty.annotation.MessageType;
import lombok.Data;

/**
 * JT/T 808 - 0x0100 终端注册
 * 
 * 协议参考：JT/T 808-2019 表11（终端注册消息体）
 * 
 * @author GPS解析系统
 */
@Data
@MessageType(value = 0x0100, description = "终端注册", protocol = "JT/T 808")
public class Msg0100TerminalRegister {
    
    /**
     * 省域ID (WORD, 2字节, 偏移0)
     * 终端安装车辆所在的省域，省域ID采用GB/T 2260中规定的行政区划代码六位中前两位
     */
    @ByteField(offset = 0, type = DataType.WORD, description = "省域ID", required = true)
    private int provinceId;
    
    /**
     * 市县域ID (WORD, 2字节, 偏移2)
     * 终端安装车辆所在的市县域，市县域ID采用GB/T 2260中规定的行政区划代码六位中后四位
     */
    @ByteField(offset = 2, type = DataType.WORD, description = "市县域ID", required = true)
    private int cityId;
    
    /**
     * 制造商ID (BYTE[11], 11字节, 偏移4)
     * 11位制造商ID，终端制造商编码
     */
    @ByteField(offset = 4, type = DataType.STRING, length = 11, description = "制造商ID", required = true)
    private String manufacturerId;
    
    /**
     * 终端型号 (BYTE[30], 30字节, 偏移15)
     * 30位终端型号，由制造商自行定义
     */
    @ByteField(offset = 15, type = DataType.STRING, length = 30, description = "终端型号", required = true)
    private String terminalModel;
    
    /**
     * 终端ID (BYTE[30], 30字节, 偏移45)
     * 30位终端ID，由大写字母和数字组成
     */
    @ByteField(offset = 45, type = DataType.STRING, length = 30, description = "终端ID", required = true)
    private String terminalId;
    
    /**
     * 车牌颜色 (BYTE, 1字节, 偏移75)
     * 按照JT/T 697.7-2014中的规定
     * 1-蓝色, 2-黄色, 3-黑色, 4-白色, 5-绿色, 9-其他
     */
    @ByteField(offset = 75, type = DataType.BYTE, description = "车牌颜色", required = true)
    private int plateColor;
    
    /**
     * 车辆标识 (STRING, 可变长度, 偏移76)
     * 车牌号码
     * 注意：长度可变，实际长度 = 消息体总长度 - 76
     */
    @ByteField(offset = 76, type = DataType.STRING, length = 20, description = "车辆标识")
    private String vehicleId;
}

