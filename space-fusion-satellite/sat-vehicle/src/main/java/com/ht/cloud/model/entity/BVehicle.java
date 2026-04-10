package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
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
@TableName("b_vehicle")
public class BVehicle implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 雪花ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 车辆名称
     */
    private String carName;

    /**
     * 最后传感器的数据ID
     */
    private Long lastSensorDataId;

    /**
     * 最后GPS的数据ID
     */
    private Long lastGpsDataId;

    /**
     * 最后更新时间
     */
    private LocalDateTime lastUpdatedAt;


    /**
     * 车次ID
     */
    private Long vehicleTrainId;

    /**
     * 附加信息
     */
    private String extInfo;

    /**
     * GPS 设备ID
     */
    private String gpsDeviceId;


    /**
     * 目的地
     */
    @TableField(exist = false)
    private String destination;

    /**
     * 预计到达时间
     */
    @TableField(exist = false)
    @JsonFormat( pattern = "yy年MM月dd日 HH时mm分")
    private LocalDateTime estimatedArrival;

    /**
     * 出发地
     */
    @TableField(exist = false)
    private String origin;

    /**
     * 预计出发时间
     */
    @TableField(exist = false)
    @JsonFormat( pattern = "yy年MM月dd日 HH时mm分")
    private LocalDateTime estimatedDeparture;

    /**
     * 是否暂停
     */
    @TableField(exist = false)
    private boolean paused;

    /**
     * 最后一条传感器数据
     */
    @TableField(exist = false)
    private BVehicleSensorData lastVehicleSensorData;

    /**
     * 最后一条GPS数据
     */
    @TableField(exist = false)
    private BVehicleGpsData lastVehicleGpsData;

}
