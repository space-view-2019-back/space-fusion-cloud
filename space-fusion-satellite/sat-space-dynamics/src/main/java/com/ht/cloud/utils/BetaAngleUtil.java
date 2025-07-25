package com.ht.cloud.utils;

import com.ht.cloud.model.bo.geo.TLE;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.orekit.bodies.CelestialBody;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.analytical.tle.TLEPropagator;
import org.orekit.time.AbsoluteDate;
import org.orekit.time.TimeScalesFactory;
import org.orekit.utils.PVCoordinates;

import java.time.LocalDateTime;

/**
 * @program: sat-manager-cloud
 * @description: 计算Beta角
 * @author: JiachengLai
 * @create: 2023-05-15
 **/

public class BetaAngleUtil {

    /**
     * 推演目标时间的卫星Beta角
     * 在轨道航天飞行中，β角（beta) 是卫星绕地球轨道平面与太阳地心位置之间的角度。β角决定了低地球轨道(LEO)卫星在直射阳光下吸收太阳能的时间百分比
     *
     * @param tle            两行数
     * @param targetDateTime 推演目标时间（UTC）
     */
    public static Double propagateBetaAngle(TLE tle, LocalDateTime targetDateTime) {
        AbsoluteDate targetDate = AbsoluteDateUtil.utcToAbsoluteDate(targetDateTime);

        // 使用 TLE 创建 TLEPropagator
        TLEPropagator propagator = TLEPropagator.selectExtrapolator(tle);

        // 获取目标日期的卫星状态（位置和速度）
        SpacecraftState state = propagator.propagate(targetDate);

        // 创建一个表示太阳的 CelestialBody 对象
        CelestialBody sun = CelestialBodyFactory.getSun();

        // 获取太阳在目标日期的位置和速度
        PVCoordinates sunPV = sun.getPVCoordinates(targetDate, state.getFrame());

        // 计算卫星到太阳的向量
        Vector3D satToSun = sunPV.getPosition().subtract(state.getPVCoordinates().getPosition());

        // 计算卫星轨道的法线（位置和速度的叉积）
        Vector3D normalToOrbit = Vector3D.crossProduct(state.getPVCoordinates().getPosition(), state.getPVCoordinates().getVelocity());

        // 计算 Beta 角度
        double betaAngle = Vector3D.angle(satToSun, normalToOrbit);
        if (Vector3D.dotProduct(satToSun, normalToOrbit) < 0) {
            betaAngle = -betaAngle;
        }

        // 将 Beta 角度转换为角度制 若结果为负数，则加上 90 度，若结果为正数，则不变
        double betaAngleDegrees = Math.toDegrees(betaAngle);
        if (betaAngleDegrees < 0) {
            betaAngleDegrees += 90;
        }

        return betaAngleDegrees;
    }

    public static void main(String[] args) {
        // 设置目标日期
        AbsoluteDate targetDate = new AbsoluteDate(2023, 5, 10, 2, 0, 0, TimeScalesFactory.getUTC());

        // 设置 TLE
        String line1 = "1 55973U 23039A   23129.47509398  .00007764  00000-0  37689-3 0  9998";
        String line2 = "2 55973  97.4242 279.2996 0016340  86.5909 358.5328 15.18630139  7305";

        // 计算 Beta 角度
        TLE tle = new TLE(line1, line2);
        double betaAngle = propagateBetaAngle(tle, AbsoluteDateUtil.toUTCLocaldateTime(targetDate));

        // 输出结果
        System.out.println("Beta Angle: " + betaAngle);
    }
}
