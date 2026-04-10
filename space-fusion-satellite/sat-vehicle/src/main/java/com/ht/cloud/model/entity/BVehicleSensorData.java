package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-12-16
 */

@Data
@Accessors(chain = true)
@TableName("b_vehicle_sensor_data")
public class BVehicleSensorData implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 雪花ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 车辆ID
     */
    private Long carId;

    /**
     * 车次ID
     */
    private Long vehicleTrainId;

    /**
     * 车辆名称
     */
    private String carName;

    /**
     * 上报时间(UTC)
     */
    private LocalDateTime reportTime;

    /**
     * 温度1
     */
    private BigDecimal temp1;

    /**
     * 温度2
     */
    private BigDecimal temp2;

    /**
     * 湿度1
     */
    private BigDecimal humidity1;

    /**
     * 湿度2
     */
    private BigDecimal humidity2;

    /**
     * PM5颗粒物1
     */
    private BigDecimal pm51;

    /**
     * PM5颗粒物2
     */
    private BigDecimal pm52;

    /**
     * 三轴X轴ACC1
     */
    private BigDecimal accelAxisX1;

    /**
     * 三轴Y轴ACC1
     */
    private BigDecimal accelAxisY1;

    /**
     * 三轴Z轴ACC1
     */
    private BigDecimal accelAxisZ1;

    /**
     * 三轴X轴ACC2
     */
    private BigDecimal accelAxisX2;

    /**
     * 三轴Y轴ACC2
     */
    private BigDecimal accelAxisY2;

    /**
     * 三轴Z轴ACC2
     */
    private BigDecimal accelAxisZ2;



    /**
     * 入库时间
     */
    private LocalDateTime createdAt;

    /**
     * 除湿机工作状态
     * 0-关机；1-开机
     */
    private Integer dehumidifierStatus;

    /**
     * FFU工作状态
     * 0-关机；1-开机
     */
    private Integer ffuStatus;

    /**
     * 蓄电池组电量
     * 百分比（0-100）
     */
    private BigDecimal batteryLevel;

    /**
     * 供电模式
     * 0-蓄电池供电；1-市电供电
     */
    private Integer powerMode;

    /**
     * 定位状态码
     */
    private String gpsCode;

    /**
     * 定位状态码描述
     */
    private String gpsDesc;

    /**
     * 纬度
     */
    private BigDecimal latitude;

    /**
     * 经度
     */
    private BigDecimal longitude;

    @TableField(exist = false)
    private LocalDateTime gpsTime;

    public void addGpsData(BVehicleGpsData vehicleGpsData) {
        this.latitude = vehicleGpsData.getLatitude();
        this.longitude = vehicleGpsData.getLongitude();
        this.gpsTime = vehicleGpsData.getReportTime();
        this.gpsCode = vehicleGpsData.getGpsCode();
        this.gpsDesc = vehicleGpsData.getGpsDesc();
    }

}
