package com.ht.cloud.model.dto.orekitCalc;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * GNSS 轨道递推请求DTO
 * <p>
 * 将上一时刻有效的 GNSS 位置/速度递推到当前时刻，并与当前实测值比较，
 * 用于模块四"轨道数据异常"判定。
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GnssOrbitPropagateDTO {

    /**
     * 上一有效时刻位置X（ECI惯性坐标系，单位：m）
     */
    private Double prevPosX;

    /**
     * 上一有效时刻位置Y（ECI惯性坐标系，单位：m）
     */
    private Double prevPosY;

    /**
     * 上一有效时刻位置Z（ECI惯性坐标系，单位：m）
     */
    private Double prevPosZ;

    /**
     * 上一有效时刻速度X（ECI惯性坐标系，单位：m/s）
     */
    private Double prevVelX;

    /**
     * 上一有效时刻速度Y（ECI惯性坐标系，单位：m/s）
     */
    private Double prevVelY;

    /**
     * 上一有效时刻速度Z（ECI惯性坐标系，单位：m/s）
     */
    private Double prevVelZ;

    /**
     * 当前有效时刻位置X（ECI惯性坐标系，单位：m）
     */
    private Double currPosX;

    /**
     * 当前有效时刻位置Y（ECI惯性坐标系，单位：m）
     */
    private Double currPosY;

    /**
     * 当前有效时刻位置Z（ECI惯性坐标系，单位：m）
     */
    private Double currPosZ;

    /**
     * 当前有效时刻速度X（ECI惯性坐标系，单位：m/s）
     */
    private Double currVelX;

    /**
     * 当前有效时刻速度Y（ECI惯性坐标系，单位：m/s）
     */
    private Double currVelY;

    /**
     * 当前有效时刻速度Z（ECI惯性坐标系，单位：m/s）
     */
    private Double currVelZ;

    /**
     * 两时刻之间的传播时间差（单位：s）
     */
    private Double propagateSeconds;
}
