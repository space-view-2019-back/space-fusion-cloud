package com.ht.cloud.model.bo.geo;

import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.hipparchus.util.FastMath;
import org.orekit.frames.FramesFactory;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.analytical.tle.TLEPropagator;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.Constants;
import org.orekit.utils.PVCoordinates;

import java.time.LocalDateTime;

/**
 * @program: sat-manager-cloud-common-dev
 * @description:
 * @author: JiachengLai
 * @create: 2023-02-02
 **/

public class TLE extends org.orekit.propagation.analytical.tle.TLE {

    public TLE(BTle tle) {
        super(tle.getTleLine1(), tle.getTleLine2());
    }

    public TLE(String line1, String line2) {
        super(line1, line2);
    }

    /**
     * tle1.8
     * TLE数据发布的第几天
     * Epoch(Day of the year and fractional portion of the day)
     */
    public double getEpoch() {
        LocalDateTime localDateTime = AbsoluteDateUtil.toUTCLocaldateTime(this.getDate());
        int dayOfYear = localDateTime.getDayOfYear();
        int hours = localDateTime.getHour();
        int minutes = localDateTime.getMinute();
        int seconds = localDateTime.getSecond();
        int nano = localDateTime.getNano();
        return dayOfYear + (hours * 3600 + minutes * 60 + seconds + nano / Math.pow(10, 9)) / (24.0 * 3600);
    }

    /**
     * tle2.3
     * i(inclination)
     * 获取轨道面与赤道面夹角（deg）
     */
    public double getIDeg() {
        double i = this.getI();
        return FastMath.toDegrees(i);
    }

    /**
     * tle2.4
     * raan(Right Ascension of the Ascending node.)
     * 获取升交点赤经（deg，卫星由南到北穿过地球赤道平面时，与地球赤道平面的交点）
     */
    public double getRaanDeg() {
        double raanRad = this.getRaan();
        return FastMath.toDegrees(raanRad);
    }

    /**
     * tle2.6
     * 获取近地点幅角（deg）
     */
    public double getPerigeeArgumentDeg() {
        double perigeeArgumentRad = this.getPerigeeArgument();
        return FastMath.toDegrees(perigeeArgumentRad);
    }

    /**
     * tle2.7
     * 获取平近点角 （deg）
     */
    public double getMeanAnomalyDeg() {
        double meanAnomalyRad = this.getMeanAnomaly();
        return FastMath.toDegrees(meanAnomalyRad);
    }

    /**
     * tle2.8
     * 获取卫星每天环绕地球的圈数
     */
    public Double getRevsPerDay() {
        // 获取平均运动 (rad/s)
        double meanMotion = this.getMeanMotion();
        // 计算一天运动rad数
        double rad = meanMotion * 24 * 60 * 60;
        // rad 2 deg
        double deg = FastMath.toDegrees(rad);
        // 一天绕地球圈数
        return deg / 360.0;
    }

    /**
     * 获取两行数时间（UTC+8）
     */
    public LocalDateTime getTleTime() {
        return AbsoluteDateUtil.toUTC8LocaldateTime(super.getDate());
    }

    /**
     * 获取tleTime时刻的轨道高度
     *
     * @return 轨道高度（米）
     */
    public double getOrbitalAltitudeAtTleTime() {
        // 将 LocalDateTime 转换为 Orekit 的 AbsoluteDate
        AbsoluteDate targetDate = AbsoluteDateUtil.utc8ToAbsoluteDate(this.getTleTime());

        // 使用当前 TLE 对象创建 TLEPropagator
        TLEPropagator propagator = TLEPropagator.selectExtrapolator(this);

        // 获取tleTime时刻的卫星状态
        SpacecraftState state = propagator.propagate(targetDate);

        // 计算卫星相对于地球中心的距离，返回轨道高度
        return state.getPVCoordinates().getPosition().getNorm() - Constants.WGS84_EARTH_EQUATORIAL_RADIUS;
    }

    /**
     * 计算卫星的轨道速度。
     *
     * @return 轨道速度（米/秒）
     */
    public double calculateOrbitalVelocity() {
        // 从TLE对象获取平均运动（单位：弧度/秒）
        double meanMotion = this.getMeanMotion();

        // 计算轨道周期（单位：秒）
        double orbitalPeriod = 2 * FastMath.PI / meanMotion;

        // 获取tleTime时刻的轨道高度（单位：米）
        double orbitHeight = getOrbitalAltitudeAtTleTime();

        // 计算轨道路径长度（单位：米），这里假设圆形轨道
        double orbitalPathLength = 2 * FastMath.PI * (Constants.WGS84_EARTH_EQUATORIAL_RADIUS + orbitHeight);

        // 计算轨道速度（单位：米/秒）
        return orbitalPathLength / orbitalPeriod;
    }

    /**
     * 根据TLEPropagator和给定时刻判断卫星的飞行方向，考虑轨道倾角。
     *
     * @param targetTime 给定的时刻
     * @return 如果卫星处于升轨返回true，否则返回false
     */
    public boolean calculateAscendingFlag(LocalDateTime targetTime) {
        // 将LocalDateTime转换为AbsoluteDate
        AbsoluteDate date = AbsoluteDateUtil.utc8ToAbsoluteDate(targetTime);
        // 使用TLE和给定时刻创建轨道预测模型
        TLEPropagator propagator = TLEPropagator.selectExtrapolator(this);
        // 获取给定时刻的卫星位置和速度
        PVCoordinates pvCoordinates = propagator.getPVCoordinates(date, FramesFactory.getTEME());
        Vector3D position = pvCoordinates.getPosition();
        Vector3D velocity = pvCoordinates.getVelocity();

        // 判断卫星相对于地球赤道的位置以及速度方向
        boolean isAboveEquator = position.getZ() > 0;
        boolean isMovingNorth = velocity.getZ() > 0;

        // 如果卫星在赤道之上并向北移动，或在赤道之下并向南移动，根据轨道倾角判断升降轨
        if (isAboveEquator && isMovingNorth) {
            return true; // 升轨
        } else if (!isAboveEquator && !isMovingNorth) {
            return false; // 降轨
        }
        return false;
    }

    /**
     * 计算连续检查卫星视场与目标区域重叠情况之间的最大时间间隔。
     *
     * @param horizontalHalfAngle 沿卫星飞行方向的视场一半的角度（单位：度）
     * @return 在任意两次事件检查之间的最大时间间隔（单位：秒）
     */
    public double calculateMaxCheckInterval(double horizontalHalfAngle) {
        // 计算轨道高度，以米为单位
        double orbitHeight = this.getOrbitalAltitudeAtTleTime();
        // 计算卫星轨道速度（单位：米/秒）
        double orbitalVelocityMps = this.calculateOrbitalVelocity();
        // 计算沿卫星飞行方向的视场宽度（单位：米）
        double horizontalFovWidthMeters = 2 * orbitHeight * Math.tan(Math.toRadians(horizontalHalfAngle));
        // 在任意两次事件检查之间的最大时间间隔
        return horizontalFovWidthMeters / orbitalVelocityMps;
    }

}
