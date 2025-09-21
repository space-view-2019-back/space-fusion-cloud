package com.ht.cloud.model.bo.gnss;

import com.ht.cloud.model.bo.SatelliteState;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * @program: sat-manager-cloud
 * @description: 表示预测卫星状态与GNSS实际数据的差异
 * @author: JiachengLai
 * @create: 2024-08-24
 **/
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class SatelliteStateError {
    /**
     * 时间点（UTC+8）
     */
    private LocalDateTime time;

    /**
     * X轴方向的位置误差（单位：千米）
     */
    private Double positionErrorX;

    /**
     * Y轴方向的位置误差（单位：千米）
     */
    private Double positionErrorY;

    /**
     * Z轴方向的位置误差（单位：千米）
     */
    private Double positionErrorZ;

    /**
     * 综合位置误差（单位：千米）
     */
    private Double positionTotalError;

    /**
     * X轴方向的速度误差（单位：米/秒）
     */
    private Double velocityErrorX;

    /**
     * Y轴方向的速度误差（单位：米/秒）
     */
    private Double velocityErrorY;

    /**
     * Z轴方向的速度误差（单位：米/秒）
     */
    private Double velocityErrorZ;

    /**
     * 综合速度误差（单位：米/秒）
     */
    private Double velocityTotalError;

    /**
     * 算法推演的卫星状态
     */
    private SatelliteState predictSatelliteState;

    /**
     * 用于求差值的GNSS数据
     */
    private GnssPvtData gnssData;

    /**
     * 计算卫星状态与GNSS数据之间的差异
     *
     * @param satelliteState 算法推演的卫星状态
     * @param gnssPvtData    GNSS实际数据
     */
    public SatelliteStateError(SatelliteState satelliteState, GnssPvtData gnssPvtData) {
        this.predictSatelliteState = satelliteState;
        this.gnssData = gnssPvtData;
        this.time = gnssPvtData.getGnssTime();

        // 计算位置误差（以米为单位）
        this.positionErrorX = satelliteState.getX() - gnssPvtData.getPositionX();
        this.positionErrorY = satelliteState.getY() - gnssPvtData.getPositionY();
        this.positionErrorZ = satelliteState.getZ() - gnssPvtData.getPositionZ();

        // 计算位置总误差
        this.positionTotalError = Math.sqrt(positionErrorX * positionErrorX +
                positionErrorY * positionErrorY +
                positionErrorZ * positionErrorZ);

        // 计算速度误差（以米/秒为单位）
        this.velocityErrorX = satelliteState.getVx() - gnssPvtData.getVelocityX();
        this.velocityErrorY = satelliteState.getVy() - gnssPvtData.getVelocityY();
        this.velocityErrorZ = satelliteState.getVz() - gnssPvtData.getVelocityZ();

        // 计算速度总误差
        this.velocityTotalError = Math.sqrt(velocityErrorX * velocityErrorX +
                velocityErrorY * velocityErrorY +
                velocityErrorZ * velocityErrorZ);
    }
}
