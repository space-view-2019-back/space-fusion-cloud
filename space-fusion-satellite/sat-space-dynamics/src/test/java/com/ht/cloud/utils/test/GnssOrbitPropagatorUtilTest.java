package com.ht.cloud.utils.test;

import com.ht.cloud.model.dto.formation.SatelliteGnssData;
import com.ht.cloud.utils.OrekitUtil;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.PVCoordinates;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * GnssOrbitPropagatorUtil 单元测试
 */
class GnssOrbitPropagatorUtilTest {

    @BeforeAll
    static void initOrekit() {
        OrekitUtil.init();
    }

    @Test
    void testCoordinateTransformRoundTrip() {
        // 准备测试数据
        LocalDateTime beijingTime = LocalDateTime.of(2026, 4, 10, 12, 0, 0);
        AbsoluteDate date = AbsoluteDateUtil.utc8ToAbsoluteDate(beijingTime);

        // ITRF 下的位置速度（示例值，约 700km 高度轨道）
        Vector3D positionITRF = new Vector3D(6378000 + 700000, 0, 0);  // 约 7078km
        Vector3D velocityITRF = new Vector3D(0, 7500, 0);  // 约 7.5km/s

        // ITRF -> J2000
        PVCoordinates pvJ2000 = GnssOrbitPropagatorUtil.convertITRFToJ2000(
                positionITRF, velocityITRF, date);
        assertNotNull(pvJ2000);

        // J2000 -> ITRF（转回）
        PVCoordinates pvITRFBack = GnssOrbitPropagatorUtil.convertJ2000ToITRF(
                pvJ2000, date);
        assertNotNull(pvITRFBack);

        // 验证位置差异在合理范围内
        Vector3D positionBack = pvITRFBack.getPosition();
        double positionDiff = Vector3D.distance(positionITRF, positionBack);
        assertTrue(positionDiff < 1000, "Position difference should be small: " + positionDiff);

        // 验证速度差异
        Vector3D velocityBack = pvITRFBack.getVelocity();
        double velocityDiff = Vector3D.distance(velocityITRF, velocityBack);
        assertTrue(velocityDiff < 10, "Velocity difference should be small: " + velocityDiff);
    }

    @Test
    void testParameterValidationNullGnssData() {
        assertThrows(NullPointerException.class, () ->
                GnssOrbitPropagatorUtil.propagateOrbit(
                        null, 72, 1, 100, 2.0, 0.5));
    }

    @Test
    void testParameterValidationNullTime() {
        SatelliteGnssData gnssData = new SatelliteGnssData();
        gnssData.setRx(7000000);
        gnssData.setRy(0);
        gnssData.setRz(0);
        gnssData.setVx(0);
        gnssData.setVy(7500);
        gnssData.setVz(0);

        assertThrows(NullPointerException.class, () ->
                GnssOrbitPropagatorUtil.propagateOrbit(
                        gnssData, 72, 1, 100, 2.0, 0.5));
    }

    @Test
    void testParameterValidationNegativeMass() {
        SatelliteGnssData gnssData = new SatelliteGnssData(
                LocalDateTime.of(2026, 4, 10, 12, 0, 0),
                7000000, 0, 0, 0, 7500, 0);

        assertThrows(IllegalArgumentException.class, () ->
                GnssOrbitPropagatorUtil.propagateOrbit(
                        gnssData, 72, 1, -100, 2.0, 0.5));
    }

    @Test
    void testParameterValidationZeroCd() {
        SatelliteGnssData gnssData = new SatelliteGnssData(
                LocalDateTime.of(2026, 4, 10, 12, 0, 0),
                7000000, 0, 0, 0, 7500, 0);

        assertThrows(IllegalArgumentException.class, () ->
                GnssOrbitPropagatorUtil.propagateOrbit(
                        gnssData, 72, 1, 100, 0, 0.5));
    }

    @Test
    void testParameterValidationNegativeArea() {
        SatelliteGnssData gnssData = new SatelliteGnssData(
                LocalDateTime.of(2026, 4, 10, 12, 0, 0),
                7000000, 0, 0, 0, 7500, 0);

        assertThrows(IllegalArgumentException.class, () ->
                GnssOrbitPropagatorUtil.propagateOrbit(
                        gnssData, 72, 1, 100, 2.0, -0.5));
    }

    @Test
    void testShortPropagation() {
        // 使用 1 小时传播测试基本功能
        LocalDateTime beijingTime = LocalDateTime.of(2026, 4, 10, 12, 0, 0);
        SatelliteGnssData gnssData = new SatelliteGnssData(
                beijingTime,
                7000000, 0, 0,  // 约 700km 高度
                0, 7500, 0      // 约 7.5km/s 速度
        );

        // 传播 1 小时，每分钟一个点
        List<SatelliteGnssData> result = GnssOrbitPropagatorUtil.propagateOrbit(
                gnssData, 1, 1, 100, 2.0, 0.5);

        // 验证输出数量：1小时 = 60分钟 + 1个起始点 = 61个点
        assertEquals(61, result.size());

        // 验证第一个点与输入一致
        SatelliteGnssData firstPoint = result.get(0);
        assertEquals(beijingTime, firstPoint.getTime());
        double posDiff = Math.sqrt(
                Math.pow(gnssData.getRx() - firstPoint.getRx(), 2) +
                Math.pow(gnssData.getRy() - firstPoint.getRy(), 2) +
                Math.pow(gnssData.getRz() - firstPoint.getRz(), 2));
        assertTrue(posDiff < 100, "First point position difference: " + posDiff);

        // 验证时间递增
        for (int i = 1; i < result.size(); i++) {
            LocalDateTime prevTime = result.get(i - 1).getTime();
            LocalDateTime currTime = result.get(i).getTime();
            assertTrue(currTime.isAfter(prevTime),
                    "Time should increase: prev=" + prevTime + ", curr=" + currTime);
        }
    }
}