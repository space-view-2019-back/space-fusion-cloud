package com.ht.cloud.model.bo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 平根轨道外推结果封装类
 * 包含外推时刻的平根六参数和位置速度向量
 *
 * @author wh
 * @since 2026-04-09
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class MeanOrbitPropagationResult {

    /**
     * 外推时刻（UTC+8）
     */
    private LocalDateTime targetTime;

    /**
     * 半长轴 a，单位 km
     */
    private double semiMajorAxis;

    /**
     * 偏心率 e
     */
    private double eccentricity;

    /**
     * 倾角 i，单位 deg
     */
    private double inclination;

    /**
     * 升交点赤经 Ω（RAAN），单位 deg
     */
    private double rightAscensionOfAscendingNode;

    /**
     * 近地点幅角 ω，单位 deg
     */
    private double argumentOfPerigee;

    /**
     * 平近点角 M，单位 deg
     */
    private double meanAnomaly;

    /**
     * 位置向量 x，单位 m（TOD坐标系）
     */
    private double x;

    /**
     * 位置向量 y，单位 m（TOD坐标系）
     */
    private double y;

    /**
     * 位置向量 z，单位 m（TOD坐标系）
     */
    private double z;

    /**
     * 速度向量 vx，单位 m/s（TOD坐标系）
     */
    private double vx;

    /**
     * 速度向量 vy，单位 m/s（TOD坐标系）
     */
    private double vy;

    /**
     * 速度向量 vz，单位 m/s（TOD坐标系）
     */
    private double vz;

    /**
     * 打印结果信息（用于调试）
     */
    public void printResult() {
        System.out.println("=== 平根轨道外推结果 ===");
        System.out.println("时刻: " + targetTime);
        System.out.printf("半长轴 a:       %.6f km%n", semiMajorAxis);
        System.out.printf("偏心率 e:       %.6f%n", eccentricity);
        System.out.printf("倾角 i:         %.6f deg%n", inclination);
        System.out.printf("升交点经度 Ω:   %.6f deg%n", rightAscensionOfAscendingNode);
        System.out.printf("近地点幅角 ω:   %.6f deg%n", argumentOfPerigee);
        System.out.printf("平近点角 M:     %.6f deg%n", meanAnomaly);
        System.out.println("--- PV坐标 (TOD) ---");
        System.out.printf("位置: (%.3f, %.3f, %.3f) m%n", x, y, z);
        System.out.printf("速度: (%.3f, %.3f, %.3f) m/s%n", vx, vy, vz);
    }
}