package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ht.cloud.handler.GeometryTypeHandler;
import com.ht.cloud.utils.ServiceUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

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
@TableName("b_voyage_gps_data")
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@NoArgsConstructor
public class BVoyageGpsData implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 时间搓
     */
    private LocalDateTime timestamp;

    /**
     * MMSI
     */
    private String mmsi;

    /**
     * 二进制原文
     */
    private String binData;

    /**
     * 船首向
     */
    private Float bowDirection;

    /**
     * 航迹向
     */
    private Float trackDirection;

    /**
     * 航速
     */
    private Float shipSpeed;

    /**
     * 纬度
     */
    private Float latitude;

    /**
     * 经度
     */
    private Float longitude;

    /**
     * 船只状态
     */
    private Integer shipStatus;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 报文消息类型
     */
    private Integer msgType;

    /**
     * 位置信息
     */
    @TableField(typeHandler = GeometryTypeHandler.class)
    private String geom;

    public BVoyageGpsData(LocalDateTime timestamp, String mmsi) {
        this.timestamp = timestamp;
        this.mmsi = mmsi;
    }

    public BVoyagePointData transPoint() {
        BVoyagePointData pointData = BVoyagePointData.makePoint(this);
        pointData.setExistShip(ServiceUtil.instance.getCacheVoyageDataMap().containsKey(pointData.getMmsi()));
        return pointData;
    }
}
