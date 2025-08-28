package com.ht.cloud.czml.writers.path;

import cesiumlanguagewriter.*;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.utils.date.JulianDateUtil;
import com.sf.core.utils.DateUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Arrays;

/**
 * @program: sat-manager-cloud
 * @description: 两行路径信息提供器。
 * @author: JiachengLai
 * @create: 2024-02-11
 **/
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class TlePathInfoProvider extends PathInfoProvider {
    /**
     * 两行数
     */
    private BTle tle;

    /**
     * 推演开始时间
     */
    private LocalDateTime startTime;

    /**
     * 推导周期（以小时为单位）。
     */
    private Integer predictionPeriodHours = 24; // 默认为24小时，即前后一天

    public int getOrbitalTimeMinutes() {
        return (int) Math.round(DateUtil.nanosToSeconds(tle.getOrbitalPeriod()) / 60.0);
    }

    /**
     * 根据设置的信息写入卫星轨道路径到 CZML 文档。
     *
     * @param packetCesiumWriter 用于写入 CZML 数据的包写入器。
     */
    public void writeSatelliteOrbit(PacketCesiumWriter packetCesiumWriter) {
        // 打开CZML文档中的路径属性，准备写入轨迹信息。
        PathCesiumWriter pathCesiumWriter = packetCesiumWriter.openPathProperty();

        // 写入轨迹显示属性、宽度和分辨率。
        pathCesiumWriter.writeShowProperty(this.getShowProperty());
        pathCesiumWriter.writeWidthProperty(this.getWidthProperty());
        pathCesiumWriter.writeResolutionProperty(this.getResolutionProperty());

        // 写入轨迹材质信息，这里使用纯色材质。
        PolylineMaterialCesiumWriter polylineMaterialCesiumWriter = pathCesiumWriter.openMaterialProperty();
        SolidColorMaterialCesiumWriter solidColorMaterialCesiumWriter = polylineMaterialCesiumWriter.openSolidColorProperty();
        ColorCesiumWriter colorCesiumWriter = solidColorMaterialCesiumWriter.openColorProperty();
        colorCesiumWriter.writeRgba(this.getColorProperty());
        colorCesiumWriter.close();
        solidColorMaterialCesiumWriter.close();
        polylineMaterialCesiumWriter.close();

        /* 开始写入轨迹的前导时间属性。前导轨迹是指在当前时间点之后一定时间范围内的预测轨迹。它表示了基于当前运动状态，对象预期将要走过的路径。 */
        DoubleCesiumWriter leadTimeWriter = pathCesiumWriter.openLeadTimeProperty();
        // 使用间隔列表写入器来处理多个时间间隔。
        CesiumIntervalListWriter<DoubleCesiumWriter> leadTimeIntervalListWriter = leadTimeWriter.openMultipleIntervals();
        // 计算轨道周期时间和剩余时间，以确定时间间隔。
        int orbitalTimeMinutes = this.getOrbitalTimeMinutes();
        int orbitalTimeSeconds = orbitalTimeMinutes * 60;
        int totalPredictionMinutes = this.predictionPeriodHours * 60; // 将小时转换为分钟
        int leftOverMinutes = totalPredictionMinutes % orbitalTimeMinutes;
        int numberOfFullOrbits = Math.floorDiv(totalPredictionMinutes, orbitalTimeMinutes);
        // 设置时间间隔的起始和结束时间。
        JulianDate intervalStart = JulianDateUtil.utc8ToJulianDate(this.getStartTime());
        JulianDate intervalEnd = intervalStart.addSeconds(leftOverMinutes * 60);
        // 遍历每个轨道周期，写入相应的前导时间。
        for (int i = 0; i < numberOfFullOrbits + 1; ++i) {
            DoubleCesiumWriter doubleCesiumWriter = leadTimeIntervalListWriter.openInterval(intervalStart, intervalEnd);
            // 写入前导时间的数值，指定每个间隔的开始和结束时间，以及对应的前导时间值。
            doubleCesiumWriter.writeNumber(Arrays.asList(intervalStart, intervalStart.addSeconds(orbitalTimeSeconds)), Arrays.asList((double) orbitalTimeSeconds, 0.0D), 0, 2);
            doubleCesiumWriter.close();
            // 更新时间间隔的起始和结束时间，为下一个周期准备。
            intervalStart = intervalEnd;
            intervalEnd = intervalEnd.addSeconds(orbitalTimeMinutes * 60);
        }
        // 关闭前导时间的写入器。
        leadTimeIntervalListWriter.close();
        leadTimeWriter.close();

        /* 开始写入轨迹的尾迹时间属性。尾部轨迹是指在当前时间点之前一定时间范围内的历史轨迹。它表示了对象过去走过的路径。 */
        DoubleCesiumWriter trailTimeWriter = pathCesiumWriter.openTrailTimeProperty();
        CesiumIntervalListWriter<DoubleCesiumWriter> trailTimeIntervalListWriter = trailTimeWriter.openMultipleIntervals();
        // 重置时间间隔的起始和结束时间。
        intervalStart = JulianDateUtil.utc8ToJulianDate(this.getStartTime());
        intervalEnd = intervalStart.addSeconds(leftOverMinutes * 60);
        // 遍历每个轨道周期，写入相应的尾迹时间。
        for (int i = 0; i < numberOfFullOrbits + 1; ++i) {
            // 写入尾迹时间的数值，指定每个间隔的开始和结束时间，以及对应的尾迹时间值。
            DoubleCesiumWriter doubleCesiumWriter = trailTimeIntervalListWriter.openInterval(intervalStart, intervalEnd);
            doubleCesiumWriter.writeNumber(Arrays.asList(intervalStart, intervalStart.addSeconds(orbitalTimeSeconds)), Arrays.asList(0.0D, (double) orbitalTimeSeconds), 0, 2);
            doubleCesiumWriter.close();
            // 更新时间间隔的起始和结束时间，为下一个周期准备。
            intervalStart = intervalEnd;
            intervalEnd = intervalEnd.addSeconds(orbitalTimeMinutes * 60);
        }
        // 关闭尾迹时间的写入器。
        trailTimeIntervalListWriter.close();
        trailTimeWriter.close();

        // 完成轨迹属性的写入，并关闭PathCesiumWriter。
        pathCesiumWriter.close();
    }
}