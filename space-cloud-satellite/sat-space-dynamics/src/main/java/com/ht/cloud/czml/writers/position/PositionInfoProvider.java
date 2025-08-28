package com.ht.cloud.czml.writers.position;

import cesiumlanguagewriter.CesiumInterpolationAlgorithm;
import cesiumlanguagewriter.PacketCesiumWriter;
import cesiumlanguagewriter.PositionCesiumWriter;
import com.ht.cloud.czml.data.CartesianTimeList;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-02-11
 **/
@Data
public abstract class PositionInfoProvider {
    /**
     * 位置推导开始时间。
     */
    protected LocalDateTime startTime;

    /**
     * 推导周期（以小时为单位）。
     */
    protected Integer predictionPeriodHours = 24; // 默认为24小时，即前后一天

    /**
     * 推导步长，单位为秒。
     */
    protected int timeStep;

    public void writeSatellitePositions(PacketCesiumWriter packetCesiumWriter) {
        CartesianTimeList cartesianTimeList = this.generateTimeList();
        PositionCesiumWriter positionCesiumWriter = packetCesiumWriter.openPositionProperty();
        positionCesiumWriter.writeInterpolationAlgorithm(CesiumInterpolationAlgorithm.LAGRANGE);
        positionCesiumWriter.writeInterpolationDegree(5);
        positionCesiumWriter.writeReferenceFrame("INERTIAL");
        positionCesiumWriter.writeCartesian(cartesianTimeList.getTimes(), cartesianTimeList.getPositions());
        positionCesiumWriter.close();
    }

    public abstract CartesianTimeList generateTimeList();
}
