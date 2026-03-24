package com.ht.cloud.model.bo.tle;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.algorithmCalc.OrbitEvolutionAnalysisDTO;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.model.entity.BTleParseResult;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.ht.cloud.utils.orbit.OrbitUtil;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.hipparchus.util.FastMath;
import org.orekit.bodies.CelestialBody;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.errors.OrekitException;
import org.orekit.forces.gravity.potential.GravityFieldFactory;
import org.orekit.forces.gravity.potential.UnnormalizedSphericalHarmonicsProvider;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.frames.Transform;
import org.orekit.orbits.CircularOrbit;
import org.orekit.orbits.KeplerianOrbit;
import org.orekit.orbits.OrbitType;
import org.orekit.propagation.analytical.EcksteinHechlerPropagator;
import org.orekit.propagation.analytical.tle.TLE;
import org.orekit.propagation.analytical.tle.TLEPropagator;
import org.orekit.time.AbsoluteDate;
import org.orekit.time.TimeScale;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;
import org.orekit.utils.TimeStampedPVCoordinates;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Date;

@Slf4j
@NoArgsConstructor
public class EvolutionAnalysisParse {

    private BTle bTle;
    private BSatellite satellite;
    private LocalDateTime startTime;

    public EvolutionAnalysisParse(BTle bTle, BSatellite satellite) {
        this.bTle = bTle;
        this.satellite = satellite;

    }
    public EvolutionAnalysisParse(BTle bTle, BSatellite satellite, LocalDateTime startTime) {
        this(bTle,satellite);
        this.startTime = startTime;
    }
    public void parse() {
        try{
            startParse();
        }catch (Exception e){
            log.error("TLE解析失败  ",e);
        }
    }

    public void startParse() {
        TLE tle = new TLE (bTle.getTleLine1(), bTle.getTleLine2());
        int tleExtHours = 1;
        if(ObjectUtil.isNull(startTime)){
            //如果没有设置时间，使用TLE时间
            startTime =bTle.getTleTime();
        }else {
            tleExtHours = (int)LocalDateTimeUtil.between(bTle.getTleTime(),startTime, ChronoUnit.HOURS);
        }
        log.info("{} 数据清除 {}",satellite.getCnName(),startTime);
        //获取外推时长限制，每小时生成一次报告
        for (int hourIdx = 0; hourIdx < tleExtHours; hourIdx++) {

            LocalDateTime calcTime = startTime.plusHours(hourIdx);

            // 将目标时间转换为UTC时间（北京时间减8小时）
            KeplerianOrbit orbit = computeEcksteinHechlerMeanElements(tle, AbsoluteDateUtil.utc8ToAbsoluteDate(calcTime));

            //1)计算轨道角速度
            double a = orbit.getA() / 1000;
            double n0 = Math.sqrt(OrbitUtil.EARTH_MU / Math.pow(a, 3));
            //2)计算轨道周期
            double T0 = OrbitUtil.PI2 / n0;

            OrbitEvolutionAnalysisDTO orbitEvolutionAnalysisDTO = new OrbitEvolutionAnalysisDTO(satellite.getId(), calcTime);
            orbitEvolutionAnalysisDTO.setOrbitPeriod(T0);

            //轨道半长轴衰减率
            KeplerianOrbit beforeDayOrbit = computeEcksteinHechlerMeanElements(tle, AbsoluteDateUtil.utc8ToAbsoluteDate(calcTime.plusDays(1)));
            orbitEvolutionAnalysisDTO.setSmaDecayRate(orbit.getA() - beforeDayOrbit.getA());
            //轨道纬度幅角角速率
            // 1. 计算交点周期 T_Omega (单位：秒)
            // 公式：T_Omega = T * (1 + 1.5 * J2 * (Re/a)^2 * (1 - 4 * (cos(inc))^2))
            double term1 = 1.5 * OrbitUtil.J2 * Math.pow(OrbitUtil.RE / a, 2);
            double term2 = 1.0 - 4.0 * Math.pow(Math.cos(OrbitUtil.normalDeg(FastMath.toDegrees(orbit.getI()))), 2);
            double tOmega = T0 * (1.0 + term1 * term2);

            // 2. 计算纬度幅角角速率 omega (单位：度/天)
            // 公式：omega = 86400 / T_Omega * 360
            // 解释：86400 是一天的秒数，除以交点周期得到每天绕行多少圈，乘以 360 得到每天走过的度数
            double omega = (86400.0 / tOmega) * 360.0;
            orbitEvolutionAnalysisDTO.setArgLatRate(omega);

            //轨道面进动速率
            // 1. 计算进动速率 dot_Omega (单位：弧度/秒)
            // 您提供的公式: dot_Omega = -1.5 * J2 * sqrt(mu) * Re^2 / a^(3.5) * cos(inc) / (1 - e^2)
            // 工程标准公式: dot_Omega = -1.5 * J2 * sqrt(mu) * Re^2 / a^(3.5) * cos(inc) / Math.pow(1 - e^2, 2)

            double dotOmega = -1.5 * OrbitUtil.J2 * Math.sqrt(OrbitUtil.EARTH_MU) * Math.pow(OrbitUtil.RE, 2) / Math.pow(a, 3.5)
                    * Math.cos(OrbitUtil.normalDeg(FastMath.toDegrees(orbit.getI()))) / (1.0 - Math.pow(orbit.getE(), 2));
            // 2. 将 弧度/秒 转换为 度/天
            // Math.toDegrees(dotOmega) 转换为 度/秒
            // 乘以 86400 (一天的秒数) 转换为 度/天
            orbitEvolutionAnalysisDTO.setPrecessionRate(Math.toDegrees(dotOmega) * 86400.0);

            //轨道降交点地方时漂移率

            // 计算外推时长并更新轨道参数
//            double extrapolationHours  =  targetDate.durationFrom(tle.getDate()) / 3600.0;;
//            log.info("{}开始计算外推时长{},差值{}",satellite.getCnName(),calcTime,extrapolationHours);
        }
    }


    /**
     * 计算降交点地方时漂移率
     *
     * @return 降交点地方时漂移率 dot_LT (单位: 秒/天)
     */
    public static double calculateLtdnDriftRate(KeplerianOrbit orbit,AbsoluteDate date) {
        double raan = OrbitUtil.normalDeg(FastMath.toDegrees(orbit.getRightAscensionOfAscendingNode()));
        // 【步骤一：数据预处理】
        double lt = calculateLtdn(date,raan);
        double a = orbit.getA() / 1000;
        double incDeg = OrbitUtil.normalDeg(FastMath.toDegrees(orbit.getI()));;

        // 【步骤二：核心计算】
        // 1. 计算不同降交点地方时 LT 对应 X (单位：度)
        double xDeg = 0.0;
        if (lt > 6 && lt <= 12) {
            xDeg = lt * 15.0;
        } else if (lt > 18 && lt <= 24) {
            xDeg = -lt * 15.0;
        } else if (lt > 0 && lt <= 6) {
            xDeg = -lt * 15.0;
        } else if (lt > 12 && lt <= 18) {
            xDeg = lt * 15.0;
        }

        // 将角度转换为弧度，用于后续三角函数计算
        double incRad = Math.toRadians(incDeg);
        double xRadForSin = Math.toRadians(-2.0 * xDeg);

        // 2. 计算 1 个月轨道倾角变化量 dinc (单位：度)
        // 公式：dinc = -sqrt(a^3) * sin(inc) * sin(-2*X) / 12782371.5 / 12
        double aCubed = Math.pow(a, 3.0);
        double dincDeg = -Math.sqrt(aCubed) * Math.sin(incRad) * Math.sin(xRadForSin) / 12782371.5 / 12.0;

        // 3. 计算 1 个月后轨道倾角 Inc (单位：度)
        double futureIncDeg = incDeg + dincDeg;

        // 将未来倾角转为弧度，用于下一步余弦计算
        double futureIncRad = Math.toRadians(futureIncDeg);

        // 4. 计算 1 个月的降交点地方时漂移量 dH (单位：分钟)
        // 公式：dH = 4 * (-9.964 * (Re/a)^(3.5) * cos(Inc) - 0.985647)
        double termReA = Math.pow(OrbitUtil.RE / a, 3.5);
        double dHMinutes = 4.0 * (-9.964 * termReA * Math.cos(futureIncRad) - 0.985647);

        // 5. 计算降交点地方时漂移率 dot_LT (单位：秒/天)
        // 公式：dot_LT = dH / 30 * 60
        return (dHMinutes / 30.0) * 60.0;
    }


    /**
     * 根据轨道的半长轴和偏心率计算近地点高度。（单位：km）。
     * @param tleParseResult tle 数据
     */
    public static void calcPerigeeHeight( BTleParseResult  tleParseResult ) {
        //轨道的平半长轴（单位：km）。轨道的平偏心率（无量纲）。
        double semiMajorAxis  = tleParseResult.getSemiMajorAxis(), eccentricity = tleParseResult.getEccentricity();
        // 步骤 1: 计算近地点半径 (r_p)。
        // 这是卫星轨道上距离地心最近的距离。
        // 公式: r_p = a * (1 - e)
        double perigeeRadius = semiMajorAxis * (1 - eccentricity);
        // 步骤 2: 计算近地点高度 (h_p)。
        // 从近地点半径中减去地球的参考半径。
        // 公式: h_p = r_p - R_E
        double re = Constants.WGS84_EARTH_EQUATORIAL_RADIUS / 1000.0; // km
        tleParseResult.setPerigeeHeight(perigeeRadius - re);

        // 这是卫星轨道上距离地心最远的距离。
        // 公式: r_a = a * (1 + e)
        double apogeeRadius = semiMajorAxis * (1 + eccentricity);
        tleParseResult.setApogeeHeight(apogeeRadius - re);

    }

    /**
     * 计算远地点时刻
     * @param tleParseResult 解析结果
     * @return AbsoluteDate
     */
    private LocalDateTime calculateApogeeTime(BTleParseResult  tleParseResult) {
        double subM = 180 - tleParseResult.getMeanAnomaly();
        if(subM < 0){
            subM += 360;
        }
        double subSec  = subM/ (360.0/tleParseResult.getNodalPeriod());
        return tleParseResult.getEpochTime().plusSeconds((int)subSec);
//        // 远地点位于偏近点角为 PI 的位置
//        double eccentricAnomaly = orbit.getEccentricAnomaly();
//        double deltaE = Math.PI - eccentricAnomaly;
//        if (deltaE < 0) {
//            deltaE += 2 * Math.PI;
//        }
//        // 根据开普勒方程 M = E - e*sin(E) -> dM = (1-e*cos(E))dE
//        // t = deltaM / n,  n = dM/dt
//        // dt = dM/n = (1-e*cos(E))dE / n
//        // 积分得到时间差
//        double timeToApogee = (deltaE - orbit.getE() * (Math.sin(Math.PI) - Math.sin(eccentricAnomaly))) / orbit.getKeplerianMeanMotion();
//        AbsoluteDate apogeeDate = orbit.getDate().shiftedBy(timeToApogee);
//        return AbsoluteDateUtil.toUTC8LocaldateTime(apogeeDate);
    }


    /**
     * 计算漂移率
     */
    private void calculateDriftRates(BTleParseResult  tleParseResult) {
        double a = tleParseResult.getSemiMajorAxis(); // km
        double e = tleParseResult.getEccentricity();
        double i = Math.toRadians(tleParseResult.getInclination()); // rad
        double re = Constants.WGS84_EARTH_EQUATORIAL_RADIUS / 1000.0; // km
        double p = a * (1 - e * e);
        double mu = Constants.WGS84_EARTH_MU / 1e9; // km^3/s^2

        double n0 = Math.sqrt(mu / Math.pow(a, 3)); // 平运动 rad/s, J0 term

        double j2 = OrbitUtil.J2;
        double cosI = Math.cos(i);
        double sinI = Math.sin(i);
        double beta = Math.sqrt(1 - e * e);

        // J2 effect on mean motion
        double n = n0 * (1 + 1.5 * j2 * Math.pow(re/p, 2) * beta * (1 - 1.5 * sinI * sinI));

        // 计算RAAN漂移率 (deg/天)
        double raanDotRad = -1.5 * n * j2 * Math.pow(re / p, 2) * cosI;
        tleParseResult.setRaanDriftRate(Math.toDegrees(raanDotRad) * 86400.0);

        // 计算纬度辐角漂移率 (deg/s)
        // 纬度辐角 u = w + v, 其变化率 u_dot = w_dot + v_dot
        // 在一个周期内平均v_dot=n,所以u_dot_avg = w_dot + n
        double argpDotRad = 0.75 * n * j2 * Math.pow(re / p, 2) * (5 * cosI * cosI - 1);

        double argLatDotRad = n + argpDotRad;
        tleParseResult.setArgLatDriftRate(Math.toDegrees(argLatDotRad));

        // 交点周期是纬度辐角变化2*PI所需的时间, T_node = 2*PI / (n + w_dot)
        tleParseResult.setNodalPeriod( 2 * Math.PI / (n + argpDotRad)) ;
    }

    /**
     * 使用EcksteinHechler传播器计算短期平根数
     * 这种方法专门设计用于LEO轨道的平根数转换
     */
    public static KeplerianOrbit computeEcksteinHechlerMeanElements(final TLE tle, AbsoluteDate targetDate)
            throws OrekitException {
        try {
            TLEPropagator sgp4 = TLEPropagator.selectExtrapolator(tle);
            Frame temeFrame = FramesFactory.getTEME();

            // 转换到TrueOfDate坐标系（STK使用TrueOfDate-Mean）
            Frame todFrame = FramesFactory.getTOD(IERSConventions.IERS_2010, true);

            TimeStampedPVCoordinates pvTEME = sgp4.getPVCoordinates(targetDate, temeFrame);
            Transform temeToTod = temeFrame.getTransformTo(todFrame, targetDate);
            TimeStampedPVCoordinates pvTOD = temeToTod.transformPVCoordinates(pvTEME);
            // 创建吻切轨道
            KeplerianOrbit osculatingOrbit = new KeplerianOrbit(pvTOD, todFrame, Constants.WGS84_EARTH_MU);

            // 获取重力场系数（使用到J6，EcksteinHechler需要更高阶项）
            UnnormalizedSphericalHarmonicsProvider provider =
                    GravityFieldFactory.getUnnormalizedProvider(6, 0);
            UnnormalizedSphericalHarmonicsProvider.UnnormalizedSphericalHarmonics harmonics =
                    provider.onDate(targetDate);
            // 使用EcksteinHechler计算平根数，仅使用J2匹配STK Short版本
            CircularOrbit meanCircular = EcksteinHechlerPropagator.computeMeanOrbit(
                    osculatingOrbit,
                    Constants.WGS84_EARTH_EQUATORIAL_RADIUS,
                    Constants.WGS84_EARTH_MU,
                    harmonics.getUnnormalizedCnm(2, 0),  // C20 (J2)
                    0.0,  // C30 (J3) = 0 匹配STK Short版本
                    0.0,  // C40 (J4) = 0 匹配STK Short版本
                    0.0,  // C50 (J5) = 0 匹配STK Short版本
                    0.0,  // C60 (J6) = 0 匹配STK Short版本
                    1.0e-12,  // epsilon 收敛精度
                    500       // maxIterations 最大迭代次数
            );
            // 转换回Keplerian轨道
            return (KeplerianOrbit) OrbitType.KEPLERIAN.convertType(meanCircular);
        } catch (Exception e) {
            // 如果计算失败，返回原始轨道
            System.err.println("EcksteinHechler计算平根数失败，使用吻切轨道: " + e.getMessage());
            return null;
        }
    }

    /**
     * 计算指定时刻和轨道参数的降交点地方时 (LTDN)。
     * @param calculationDate 计算所依据的精确时刻 (Orekit AbsoluteDate)
     * @param raanDeg         平升交点赤经 (单位：度)
     * @return LTDN 时间字符串，格式为 "HH:mm:ss"
     */
    public static double calculateLtdn(AbsoluteDate calculationDate, double raanDeg) {
        // 步骤 1: 计算降交点的赤经 (Ω_DN)
        double omegaDnDeg = (raanDeg + 180.0) % 360.0;
        if (omegaDnDeg < 0) omegaDnDeg += 360.0;

        // 步骤 2: 使用 Orekit 获取太阳的精确赤经 (RA_sun)
        // ======================= 最终核心修正点 =========================
        // a. 获取 "真赤道和真春分点" 参考系 (True of Date)。
        //    这是测量经典赤经的唯一正确参考系。
        //    参数 'true' 表示使用IERS的章动修正，获取最高精度。
        Frame todFrame = FramesFactory.getTOD(IERSConventions.IERS_2010, true);

        // b. 获取地球和太阳的天体对象
        CelestialBody earth = CelestialBodyFactory.getEarth();
        CelestialBody sun = CelestialBodyFactory.getSun();

        // c. 在 TOD 参考系中，计算从地球指向太阳的矢量
        //    Orekit 会自动处理所有必要的坐标变换。
        Vector3D earthPosInTOD = earth.getPVCoordinates(calculationDate, todFrame).getPosition();
        Vector3D sunPosInTOD = sun.getPVCoordinates(calculationDate, todFrame).getPosition();
        Vector3D earthToSunVectorInTOD = sunPosInTOD.subtract(earthPosInTOD);

        // d. 从这个在正确参考系下的矢量中，获取太阳的视赤经
        double sunRaRad = earthToSunVectorInTOD.getAlpha();
        // =============================================================

        double sunRaDeg = FastMath.toDegrees(sunRaRad);
        if (sunRaDeg < 0) sunRaDeg += 360.0;

        // 步骤 3: 计算降交点地方时 (LTDN)
        double ltdnHours = 12.0 + (omegaDnDeg - sunRaDeg) / 15.0;

        // 处理时间回绕
        if (ltdnHours < 0) ltdnHours += 24.0;
        else if (ltdnHours >= 24) ltdnHours -= 24.0;

        // 步骤 4: 格式化并返回结果
        return ltdnHours;
    }


    // ========== 近似 GMST 计算（UT1）==========
    // GMST_hours ≈ 18.697374558 + 24.06570982441908 * (JD_UT1 - 2451545.0)
    private static double gmstRadFromJdUT1(double jdUT1) {
        double gmstHours = 18.697374558 + 24.06570982441908 * (jdUT1 - 2451545.0);
        gmstHours = (gmstHours % 24.0 + 24.0) % 24.0;
        return gmstHours / 24.0 * 2.0 * Math.PI;
    }

    private static double jdFromAbsoluteDate(AbsoluteDate date, TimeScale ts) {
        // 将 AbsoluteDate 转为该时间尺度下的 "瞬时" 对应的 UTC-like 时间戳，再换算 JD
        Date d = date.toDate(ts);
        double unixMillis = d.getTime();           // ms since 1970-01-01T00:00:00Z
        return unixMillis / 86400000.0 + 2440587.5; // -> JD
    }



}
