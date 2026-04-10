package com.ht.cloud.model.dto.gps;


import com.ht.cloud.GpsDataType;
import com.ht.cloud.annotation.ByteField;
import com.ht.cloud.annotation.MessageType;
import lombok.Data;

/**
 * JT/T 808 - 0x0100 终端注册
 * 
 * 协议参考：厂商自定义协议（基于 JT/T 808-2011 简化版）
 * 
 * 字段定义：
 * - 制造商ID: 5字节
 * - 终端型号: 8字节 (简化版，非标准)
 * - 终端ID: 7字节
 * - 总长度: 33字节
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
    @ByteField(offset = 0, type = GpsDataType.WORD, description = "省域ID", required = true)
    private int provinceId;
    
    /**
     * 市县域ID (WORD, 2字节, 偏移2)
     * 终端安装车辆所在的市县域，市县域ID采用GB/T 2260中规定的行政区划代码六位中后四位
     */
    @ByteField(offset = 2, type = GpsDataType.WORD, description = "市县域ID", required = true)
    private int cityId;
    
    /**
     * 制造商ID (BYTE[5], 5字节, 偏移4)
     */
    @ByteField(offset = 4, type = GpsDataType.STRING, length = 5, description = "制造商ID", required = true)
    private String manufacturerId;
    
    /**
     * 终端型号 (BYTE[8], 8字节, 偏移9)
     * 厂商简化版: 8字节终端型号
     */
    @ByteField(offset = 9, type = GpsDataType.STRING, length = 8, description = "终端型号", required = true)
    private String terminalModel;
    
    /**
     * 终端ID (BYTE[7], 7字节, 偏移17)
     */
    @ByteField(offset = 17, type = GpsDataType.STRING, length = 7, description = "终端ID", required = true)
    private String terminalId;
    
    /**
     * 车牌颜色 (BYTE, 1字节, 偏移24)
     * 按照JT/T 697.7-2014中的规定
     * 1-蓝色, 2-黄色, 3-黑色, 4-白色, 5-绿色, 9-其他
     */
    @ByteField(offset = 24, type = GpsDataType.BYTE, description = "车牌颜色", required = true)
    private int plateColor;
    
    /**
     * 车辆标识 (STRING, 可变长度, 偏移25)
     * 车牌号码
     * 注意：长度可变，使用-1表示读取剩余所有字节
     */
    @ByteField(offset = 25, type = GpsDataType.STRING, length = -1, description = "车辆标识")
    private String vehicleId;
}

