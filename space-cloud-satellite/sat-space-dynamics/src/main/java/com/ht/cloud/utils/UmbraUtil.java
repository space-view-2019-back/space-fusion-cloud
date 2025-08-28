package com.ht.cloud.utils;

import com.ht.cloud.model.bo.geo.TLE;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.orekit.bodies.CelestialBody;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.bodies.OneAxisEllipsoid;
import org.orekit.frames.FramesFactory;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.analytical.tle.TLEPropagator;
import org.orekit.propagation.events.EclipseDetector;
import org.orekit.time.AbsoluteDate;
import org.orekit.time.TimeScalesFactory;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: 本影计算工具类
 * @author: JiachengLai
 * @create: 2023-05-15
 **/

@Slf4j
public class UmbraUtil {
    public static List<UmbraResult> propagateUmbraResults(TLE tle, LocalDateTime startTime, LocalDateTime endTime) {
        // 创建TLE推广器
        TLEPropagator propagator = TLEPropagator.selectExtrapolator(tle);

        // 创建一个在给定时间范围内的时间向量
        AbsoluteDate start = AbsoluteDateUtil.utcToAbsoluteDate(startTime);
        AbsoluteDate end = AbsoluteDateUtil.utcToAbsoluteDate(endTime);
        double step = 1; // 每1秒计算一次

        // 创建地球和太阳
        OneAxisEllipsoid earth = new OneAxisEllipsoid(Constants.WGS84_EARTH_EQUATORIAL_RADIUS, Constants.WGS84_EARTH_FLATTENING, FramesFactory.getITRF(IERSConventions.IERS_2010, true));
        CelestialBody sun = CelestialBodyFactory.getSun();

        // Create the event detector
        // Create the event detector
        EclipseDetector eclipseDetector = new EclipseDetector(sun, Constants.WGS84_EARTH_EQUATORIAL_RADIUS / Constants.SUN_RADIUS, earth);


        // Add the event detector to the propagator
        propagator.addEventDetector(eclipseDetector);

        // Inside your for loop
        boolean inShadow = false;
        AbsoluteDate enterShadowTime = null;
        AbsoluteDate exitShadowTime;

        List<UmbraResult> umbraResults = new ArrayList<>();
        for (AbsoluteDate date = start; date.compareTo(end) <= 0; date = date.shiftedBy(step)) {
            SpacecraftState spacecraftState = propagator.propagate(date);
            Vector3D satPosition = spacecraftState.getPVCoordinates().getPosition();
            Vector3D sunPosition = sun.getPVCoordinates(date, FramesFactory.getICRF()).getPosition();
            Vector3D earthToSat = satPosition.subtract(Vector3D.ZERO);
            Vector3D earthToSun = sunPosition.subtract(Vector3D.ZERO);

            // Angle between the vectors
            double satSunAngle = Vector3D.angle(earthToSat, earthToSun);

            // Check for the eclipse event
            double g = eclipseDetector.g(spacecraftState);

            if (g < 0) {
                if (!inShadow) {
                    // Entering Earth's shadow
                    inShadow = true;
                    enterShadowTime = date;
                }
            } else {
                if (inShadow) {
                    // Exiting Earth's shadow
                    inShadow = false;
                    exitShadowTime = date;

                    // Print and save the result
                    UmbraResult umbraResult = new UmbraResult(AbsoluteDateUtil.toUTCLocaldateTime(enterShadowTime), AbsoluteDateUtil.toUTCLocaldateTime(exitShadowTime), satSunAngle);
                    umbraResults.add(umbraResult);
                    log.info(umbraResult.toString());
                }
            }
        }

        return umbraResults;
    }

    public static void main(String[] args) {
        // TLE数据
        String line1 = "1 55973U 23039A   23129.47509398  .00007764  00000-0  37689-3 0  9998";
        String line2 = "2 55973  97.4242 279.2996 0016340  86.5909 358.5328 15.18630139  7305";
        TLE tle = new TLE(line1, line2);

        // 创建一个在给定时间范围内的时间向量
        AbsoluteDate start = new AbsoluteDate(2023, 5, 9, 2, 0, 00.000, TimeScalesFactory.getUTC());
        AbsoluteDate end = new AbsoluteDate(2023, 5, 10, 3, 0, 00.000, TimeScalesFactory.getUTC());

        // 计算本影推演结果
        List<UmbraResult> umbraResults = propagateUmbraResults(tle, AbsoluteDateUtil.toUTCLocaldateTime(start), AbsoluteDateUtil.toUTCLocaldateTime(end));
        System.out.println(umbraResults);
    }

    @Data
    @AllArgsConstructor
    public static class UmbraResult {

        /**
         * 进入本影时间
         */
        private LocalDateTime enterShadowTime;

        /**
         * 离开本影时间
         */
        private LocalDateTime exitShadowTime;

        /**
         * 卫星和太阳的夹角
         */
        private Double satSunAngle;

        @Override
        public String toString() {
            return "进入本影时间：" + enterShadowTime + " 离开本影时间：" + exitShadowTime + " 两个向量之间的夹角(earthToSat, earthToSun)：" + satSunAngle;
        }
    }
}
