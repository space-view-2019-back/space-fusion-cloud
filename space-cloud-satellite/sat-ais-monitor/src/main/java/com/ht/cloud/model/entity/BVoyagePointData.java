package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ht.cloud.handler.GeometryTypeHandler;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2024-08-08
 */
@Data
@NoArgsConstructor
@TableName("b_voyage_point_data")
public class BVoyagePointData implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 船标识
     */
    private String mmsi;

    /**
     * 航迹向
     */
    private Float trackDirection;

    /**
     * 纬度
     */
    private Float latitude;

    /**
     * 经度
     */
    private Float longitude;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 航速
     */
    private Float shipSpeed;

    /**
     * 状态
     */
    private Integer shipStatus;

    /**
     * 船首向
     */
    private Float bowDirection;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    private boolean existShip;

    /**
     * 位置信息
     */
    @TableField(typeHandler = GeometryTypeHandler.class)
    private String geom;


    public BVoyagePointData(String mmsi, Float trackDirection, Float latitude, Float longitude, LocalDateTime updateTime, Float shipSpeed, Integer shipStatus, Float bowDirection, Long satelliteId, String geom) {
        this.mmsi = mmsi;
        this.trackDirection = trackDirection;
        this.latitude = latitude;
        this.longitude = longitude;
        this.updateTime = updateTime;
        this.shipSpeed = shipSpeed;
        this.shipStatus = shipStatus;
        this.bowDirection = bowDirection;
        this.satelliteId = satelliteId;
        this.geom = geom;
    }

    public static BVoyagePointData makePoint(BVoyageGpsData gpsData) {
        return new BVoyagePointData(gpsData.getMmsi(), gpsData.getTrackDirection(), gpsData.getLatitude(), gpsData.getLongitude(), gpsData.getTimestamp(), gpsData.getShipSpeed(), gpsData.getShipStatus(), gpsData.getBowDirection(), gpsData.getSatelliteId(), gpsData.getGeom());
    }

    public BVoyageGpsData transCacheGps() {
        return new BVoyageGpsData(getUpdateTime(), getMmsi());
    }

}
