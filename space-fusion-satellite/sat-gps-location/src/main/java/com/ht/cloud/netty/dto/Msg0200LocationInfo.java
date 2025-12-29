package com.ht.cloud.netty.dto;

import com.ht.cloud.netty.annotation.BitField;
import com.ht.cloud.netty.annotation.ByteField;
import com.ht.cloud.netty.annotation.ByteField.DataType;
import com.ht.cloud.netty.annotation.MessageType;
import lombok.Data;

import java.util.List;

/**
 * JT/T 808 - 0x0200 位置信息汇报
 * 使用注解声明式定义字段映射
 * 
 * 协议参考：JT/T 808-2019 表16（位置基本信息）、表17（状态位）、表18（报警标志位）
 * 
 * @author GPS解析系统
 */
@Data
@MessageType(value = 0x0200, description = "位置信息汇报", protocol = "JT/T 808")
public class Msg0200LocationInfo {
    
    // ========== 位置基本信息（使用@ByteField注解）==========
    
    /**
     * 报警标志 (DWORD, 4字节, 偏移0)
     * 报警标志位定义见表18
     */
    @ByteField(offset = 0, type = DataType.DWORD, description = "报警标志", required = true)
    private long alarmFlag;
    
    /**
     * 状态 (DWORD, 4字节, 偏移4)
     * 状态位定义见表17
     */
    @ByteField(offset = 4, type = DataType.DWORD, description = "状态", required = true)
    private long status;
    
    /**
     * 纬度 (DWORD, 4字节, 偏移8)
     * 以度为单位的纬度值乘以10的6次方，精确到百万分之一度
     */
    @ByteField(offset = 8, type = DataType.DWORD, scale = 1000000.0, description = "纬度")
    private double latitude;
    
    /**
     * 经度 (DWORD, 4字节, 偏移12)
     * 以度为单位的经度值乘以10的6次方，精确到百万分之一度
     */
    @ByteField(offset = 12, type = DataType.DWORD, scale = 1000000.0, description = "经度")
    private double longitude;
    
    /**
     * 高程 (WORD, 2字节, 偏移16)
     * 海拔高度，单位为米(m)
     */
    @ByteField(offset = 16, type = DataType.WORD, description = "高程(米)")
    private int altitude;
    
    /**
     * 速度 (WORD, 2字节, 偏移18)
     * 单位: 1/10km/h，需要除以10
     */
    @ByteField(offset = 18, type = DataType.WORD, scale = 10.0, description = "速度(km/h)")
    private double speed;
    
    /**
     * 方向 (WORD, 2字节, 偏移20)
     * 0-359，正北为0，顺时针
     */
    @ByteField(offset = 20, type = DataType.WORD, description = "方向(度)")
    private int direction;
    
    /**
     * 时间 (BCD[6], 6字节, 偏移22)
     * YY-MM-DD-hh-mm-ss (GMT+8)
     */
    @ByteField(offset = 22, type = DataType.BCD, length = 6, description = "时间")
    private String time;
    
    // ========== 状态位解析（使用@BitField注解从status字段提取）==========
    
    /**
     * ACC状态 (bit0)
     * false: ACC关, true: ACC开
     */
    @BitField(sourceField = "status", bitOffset = 0, description = "ACC状态")
    private boolean accOn;
    
    /**
     * 定位状态 (bit1)
     * false: 未定位, true: 定位
     */
    @BitField(sourceField = "status", bitOffset = 1, description = "定位状态")
    private boolean positioned;
    
    /**
     * 纬度半球 (bit2)
     * false: 北纬, true: 南纬
     */
    @BitField(sourceField = "status", bitOffset = 2, description = "南纬标志")
    private boolean southLatitude;
    
    /**
     * 经度半球 (bit3)
     * false: 东经, true: 西经
     */
    @BitField(sourceField = "status", bitOffset = 3, description = "西经标志")
    private boolean westLongitude;
    
    /**
     * 运营状态 (bit4)
     * false: 运营状态, true: 停运状态
     */
    @BitField(sourceField = "status", bitOffset = 4, description = "停运状态")
    private boolean outOfService;
    
    /**
     * 经纬度加密 (bit5)
     * false: 未加密, true: 已加密
     */
    @BitField(sourceField = "status", bitOffset = 5, description = "经纬度加密")
    private boolean encrypted;
    
    /**
     * 车辆油路状态 (bit10)
     * false: 正常, true: 断开
     */
    @BitField(sourceField = "status", bitOffset = 10, description = "油路断开")
    private boolean oilCutOff;
    
    /**
     * 车辆电路状态 (bit11)
     * false: 正常, true: 断开
     */
    @BitField(sourceField = "status", bitOffset = 11, description = "电路断开")
    private boolean powerCutOff;
    
    /**
     * 车门锁定 (bit12)
     * false: 解锁, true: 锁定
     */
    @BitField(sourceField = "status", bitOffset = 12, description = "车门锁定")
    private boolean doorLocked;
    
    // ========== 报警标志位解析（使用@BitField注解从alarmFlag字段提取）==========
    
    /**
     * 紧急报警 (bit0)
     */
    @BitField(sourceField = "alarmFlag", bitOffset = 0, description = "紧急报警")
    private boolean emergencyAlarm;
    
    /**
     * 超速报警 (bit1)
     */
    @BitField(sourceField = "alarmFlag", bitOffset = 1, description = "超速报警")
    private boolean overspeedAlarm;
    
    /**
     * 疲劳驾驶 (bit2)
     */
    @BitField(sourceField = "alarmFlag", bitOffset = 2, description = "疲劳驾驶")
    private boolean fatigueDriving;
    
    /**
     * 危险预警 (bit3)
     */
    @BitField(sourceField = "alarmFlag", bitOffset = 3, description = "危险预警")
    private boolean dangerWarning;
    
    /**
     * GNSS模块故障 (bit4)
     */
    @BitField(sourceField = "alarmFlag", bitOffset = 4, description = "GNSS模块故障")
    private boolean gnssFault;
    
    /**
     * GNSS天线未接或被剪断 (bit5)
     */
    @BitField(sourceField = "alarmFlag", bitOffset = 5, description = "GNSS天线未接")
    private boolean gnssAntennaDisconnect;
    
    /**
     * GNSS天线短路 (bit6)
     */
    @BitField(sourceField = "alarmFlag", bitOffset = 6, description = "GNSS天线短路")
    private boolean gnssAntennaShortCircuit;
    
    /**
     * 终端主电源欠压 (bit7)
     */
    @BitField(sourceField = "alarmFlag", bitOffset = 7, description = "主电源欠压")
    private boolean mainPowerUndervoltage;
    
    /**
     * 终端主电源掉电 (bit8)
     */
    @BitField(sourceField = "alarmFlag", bitOffset = 8, description = "主电源掉电")
    private boolean mainPowerFailure;
    
    /**
     * 终端LCD或显示器故障 (bit9)
     */
    @BitField(sourceField = "alarmFlag", bitOffset = 9, description = "显示器故障")
    private boolean displayFault;
    
    /**
     * TTS模块故障 (bit10)
     */
    @BitField(sourceField = "alarmFlag", bitOffset = 10, description = "TTS模块故障")
    private boolean ttsFault;
    
    /**
     * 摄像头故障 (bit11)
     */
    @BitField(sourceField = "alarmFlag", bitOffset = 11, description = "摄像头故障")
    private boolean cameraFault;
    
    // ========== 位置附加信息项列表 ==========
    
    /**
     * 位置附加信息项列表
     * 由各位置附加信息项组合，也可没有
     * 注意：此字段不使用注解解析，需要单独处理
     */
    private List<AdditionalInfo> additionalInfoList;
}

