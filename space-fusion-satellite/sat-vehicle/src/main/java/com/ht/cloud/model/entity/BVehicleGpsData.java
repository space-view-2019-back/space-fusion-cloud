package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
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
 * @since 2025-12-31
 */
@Data
@Accessors(chain = true)
@TableName("b_vehicle_gps_data")
public class BVehicleGpsData implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 雪花ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 车次ID
     */
    private Long vehicleTrainId;

    /**
     * 上报时间(UTC+8)
     */
    private LocalDateTime reportTime;

    /**
     * 纬度
     */
    private BigDecimal latitude;

    /**
     * 经度
     */
    private BigDecimal longitude;

    /**
     * 设备id
     */
    private String deviceId;

    /**
     * 定位状态码
     */
    private String gpsCode;

    /**
     * 定位状态码描述
     */
    private String gpsDesc;
}
