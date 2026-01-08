package com.ht.cloud;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.poi.excel.ExcelReader;
import cn.hutool.poi.excel.ExcelUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.bo.geo.Location;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.utils.AscendingNodeUtil;
import com.ht.cloud.utils.OrekitUtil;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.DateUtil;
import lombok.extern.slf4j.Slf4j;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.hipparchus.util.FastMath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.orekit.bodies.CelestialBody;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.frames.TopocentricFrame;
import org.orekit.rugged.utils.ExtendedEllipsoid;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;
import org.orekit.utils.TimeStampedPVCoordinates;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2021-03-15
 **/

@Slf4j
@ExtendWith(SpringExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class SatSpaceDynamicsApplicationTests {

    @Autowired
    private IBSatelliteService satelliteService;

    @Test
    public void test11() {
        OrekitUtil.init();

        double maxElevation = 90;
        double altitude = 0;

        // 地球半径（米）
        final double earthRadius = 6371000.0;

        // 将最大仰角从度转换为弧度
        double maxElevationRadians = Math.toRadians(maxElevation);

        // 根据地面站的海拔高度计算地球半径加上海拔高度后的值
        double adjustedRadius = earthRadius + altitude;

        // 计算最大可视范围距离，采用简单的几何关系：d = R * sin(π/2 - θ)
        // 其中 R 是地球加上地面站海拔后的半径，θ 是最大仰角的弧度值
        // 视线距离d可以通过余弦定理简化计算得出
        double range = Math.sqrt(Math.pow(adjustedRadius, 2) - Math.pow(earthRadius, 2));

        // 如果最大仰角不是90度，则需要调整计算方法
        if (maxElevation < 90.0) {
            // 视线距离需要基于仰角进行调整
            double centralAngle = Math.PI / 2 - maxElevationRadians;
            range = range * Math.sin(centralAngle) / Math.sin(Math.PI / 2 - centralAngle);
        }
    }

    /**
     * 地面站提供任务与圈号对应Excel与系统生成圈号对比，得出偏移量置入b_satellite
     */
    @Test
    public void checkPeriodNum() throws Exception {
        Long satelliteId = 13L;
        BSatellite satellite = satelliteService.getById(satelliteId);
        Integer periodNumOffset = satellite.getPeriodNumOffset();
        if (ObjectUtil.isNull(satellite.getPeriodNumOffset())) {
           throw new InvalidParamException(String.format("卫星[%s]未设置与地面站的轨道周期计数偏差", satelliteId));
        }

        ExcelReader reader = ExcelUtil.getReader("E:\\Download\\海南02星.xls");
        for (Map<String, Object> data : reader.readAll()) {
            LocalDateTime scheduleStartTime = DateUtil.toLocalDateTime(data.get("跟踪开始时间").toString());
            int num = Integer.parseInt(data.get("圈号").toString());

            /* 寻找最近两行 */
            BTle bTle = CacheManager.getClosestTle(satelliteId, scheduleStartTime);

            /* 寻找两行时间最近的升交点赤经 */
            LocalDateTime tleTime = bTle.getTleTime();
            LocalDateTime startTime = tleTime.minusMinutes(100);
            List<LocalDateTime> ascendingNodeTimes = AscendingNodeUtil.propagateAscendingNodeTimes(bTle, startTime, tleTime);
            if (CollectionUtil.isEmpty(ascendingNodeTimes)) {
               throw new InvalidParamException(String.format("过升交点时间推导失败！start：[%s]，end：[%s]", startTime, tleTime));
            }

            /* 计算给定时间的轨道周期 */
            // 设置基准时间、基准周期、轨道周期纳秒
            LocalDateTime baseTime = ascendingNodeTimes.get(0);
            int basePeriodNum = bTle.getTotalOrbitalPeriod();
            Long orbitalPeriodNanoSec = bTle.getOrbitalPeriod();
            int tempPeriodNum = guessPeriodNumber(scheduleStartTime, baseTime, basePeriodNum, orbitalPeriodNanoSec);

            int guessPeriodNum = (tempPeriodNum + periodNumOffset);
            if (guessPeriodNum == num) {
                log.info("猜测成功！猜测轨道周期数{}，实际轨道周期数{}", guessPeriodNum, num);
            } else {
                log.info("猜测失败！猜测轨道周期数{}，实际轨道周期数{}", guessPeriodNum, num);
            }
        }
    }

    /**
     * 推测给定时间轨道周期数
     *
     * @param guessTime             给定时间
     * @param passAscendingNodeTime 最近的过升交点时间
     * @param periodNum             轨道周期数
     * @param orbitalPeriodNanoSec  轨道周期（纳秒）
     */
    public static Integer guessPeriodNumber(LocalDateTime guessTime,
                                            LocalDateTime passAscendingNodeTime, Integer periodNum, Long orbitalPeriodNanoSec) {
        boolean positiveSearch = !guessTime.isBefore(passAscendingNodeTime);

        LocalDateTime start = null;
        LocalDateTime end;
        int guessPeriodNum = periodNum;
        while (true) {
            if (positiveSearch) {
                if (ObjectUtil.isNull(start)) {
                    start = passAscendingNodeTime;
                } else {
                    start = start.plusNanos(orbitalPeriodNanoSec);
                }
                end = start.plusNanos(orbitalPeriodNanoSec);
            } else {
                if (ObjectUtil.isNull(start)) {
                    start = passAscendingNodeTime.minusNanos(orbitalPeriodNanoSec);
                } else {
                    start = start.minusNanos(orbitalPeriodNanoSec);
                }
                end = start.plusNanos(orbitalPeriodNanoSec);
            }

            if (!positiveSearch) {
                guessPeriodNum--;
            }
            log.info("当前周期数[{}]，开始时间[{}]，结束时间[{}]", guessPeriodNum, DateUtil.formatByDefault(start), DateUtil.formatByDefault(end));
            if ((start.isBefore(guessTime) || start.isEqual(guessTime)) &&
                    (end.isAfter(guessTime) || end.isEqual(guessTime))) {
                break;
            }

            if (positiveSearch) {
                guessPeriodNum++;
            }
        }
        log.info("推导完毕，推测轨道周期为[{}]", guessPeriodNum);
        return guessPeriodNum;
    }

    @Test
    public void calcSolarInfo() {
        LocalDateTime currentTime = DateUtil.toLocalDateTime("2022-04-16 10:50:00").minusHours(8);
        AbsoluteDate referenceDate = AbsoluteDateUtil.utcToAbsoluteDate(currentTime);
        // Reference frames
        Frame itrf = FramesFactory.getITRF(IERSConventions.IERS_2010, false);

        // Sun's definition
        CelestialBody sun = CelestialBodyFactory.getSun();

        // Create Earth body
        ExtendedEllipsoid earth = new ExtendedEllipsoid(
                Constants.WGS84_EARTH_EQUATORIAL_RADIUS,
                Constants.WGS84_EARTH_FLATTENING,
                itrf);

        // Get Sun's position in Earth frame (ITRF) for image reference date
        TimeStampedPVCoordinates sunPV = sun.getPVCoordinates(referenceDate, itrf);
        Vector3D sunPosition = sunPV.getPosition();
        System.out.format(Locale.US, "sunPosition: X=%8.3f, Y = %8.3f, Z = %8.3f%n", sunPosition.getX(), sunPosition.getY(), sunPosition.getZ());

        TopocentricFrame localFrame = new TopocentricFrame(earth, new Location(false, 119.0143, 26.66, 0).getGeodeticPoint(), "targetPoint");
        final double sunAzimuth = localFrame.getAzimuth(sunPosition, itrf, referenceDate);
        final double sunElevation = localFrame.getElevation(sunPosition, itrf, referenceDate);
        System.out.format(Locale.US, "sunAzimuth  = %3.1f ° sunZenith = %3.1f °", FastMath.toDegrees(sunAzimuth), FastMath.toDegrees(sunElevation));
    }
}
