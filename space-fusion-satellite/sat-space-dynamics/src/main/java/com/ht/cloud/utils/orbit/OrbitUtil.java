package com.ht.cloud.utils.orbit;

import com.ht.cloud.constant.SpaceConstant;
import com.ht.cloud.model.bo.OrbitalElements;
import com.ht.cloud.model.bo.OrbitElements14;
import com.ht.cloud.model.bo.SatelliteState;
import com.ht.cloud.model.bo.geo.TLE;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.utils.AtmosphericDensityCalculator;
import com.ht.cloud.utils.MathUtil;
import com.ht.cloud.utils.OrekitUtil;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.orekit.forces.gravity.potential.GravityFieldFactory;
import org.orekit.forces.gravity.potential.UnnormalizedSphericalHarmonicsProvider;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.frames.Transform;
import org.orekit.orbits.CartesianOrbit;
import org.orekit.orbits.KeplerianOrbit;
import org.orekit.orbits.Orbit;
import org.orekit.orbits.OrbitType;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.analytical.BrouwerLyddanePropagator;
import org.orekit.propagation.analytical.tle.TLEPropagator;
import org.orekit.time.AbsoluteDate;
import org.orekit.time.TimeScalesFactory;
import org.orekit.utils.Constants;
import org.orekit.utils.PVCoordinates;

/**
 * @program: sat-manager-cloud
 * @description: 轨道计算工具类
 * @author: JiachengLai
 * @create: 2024-07-23
 **/
public class OrbitUtil {

    // 推荐写法 1：使用 Mu (业界最通用)
    public static final double EARTH_MU = 3.986004418e14; // 单位: m^3/s^2

    // 地球引力常数（km体系）
    public static final double EARTH_MU_KM = 398600.4415; // 单位: km^3/s^2

    // 2派
    public static final double PI2 = 2 * Math.PI;

    // 地球平均半径，单位：km
    public static final double RE = 6378.137;
    //地球非球形项
    public static final double J2 = 0.00108263;

    public static final double J2_EVO_USE = 1.08264e-3;

    //地球重力加速度 m/s2
    public static final double G = 9.8;
    public static final double MIUE = 3.986005E5; // km³/s


    /**
     * 分段指数大气密度模型（基于 CIRA-72 / US Standard Atmosphere）
     * { h_base(km), ρ_base(kg/m³), H(km) }
     */
    public static final double[][] ATMO_TABLE = {
            { 100.0, 5.297e-07, 5.877 }, { 110.0, 9.661e-08, 7.263 },
            { 120.0, 2.438e-08, 9.473 }, { 130.0, 8.484e-09, 12.636 },
            { 140.0, 3.845e-09, 16.149 }, { 150.0, 2.070e-09, 22.523 },
            { 160.0, 1.224e-09, 29.740 }, { 170.0, 7.815e-10, 34.467 },
            { 180.0, 5.194e-10, 39.400 }, { 190.0, 3.581e-10, 44.800 },
            { 200.0, 2.541e-10, 48.220 }, { 250.0, 6.073e-11, 54.790 },
            { 300.0, 1.916e-11, 63.822 }, { 350.0, 7.014e-12, 71.835 },
            { 400.0, 2.803e-12, 88.667 }, { 450.0, 1.184e-12, 124.64 },
            { 500.0, 5.215e-13, 181.05 }, { 550.0, 2.607e-13, 268.00 },
            { 600.0, 1.454e-13, 349.49 }, { 650.0, 8.770e-14, 408.10 },
            { 700.0, 5.710e-14, 450.00 }, { 750.0, 3.920e-14, 500.00 },
            { 800.0, 2.800e-14, 550.00 }, { 900.0, 1.550e-14, 650.00 },
            { 1000.0, 9.500e-15, 750.00 }, { 1100.0, 6.300e-15, 850.00 },
            { 1200.0, 4.400e-15, 950.00 }
    };


    /**
     * 根据两行轨道要素（TLE）预测指定日期的状态向量。
     * 本方法利用TLE和时间参数，计算出卫星在指定时间的惯性系下的位置和速度向量，进而构建状态向量。
     * 计算结果使用的是EME2000惯性坐标系（J2000），该坐标系相对于恒星背景是固定的，不随地球自转而改变。
     *
     * @param bTle       表示卫星的两行轨道要素（TLE）的对象
     * @param targetDate 指定的日期和时间，用于预测状态向量（UTC）
     * @return 预测的状态向量，包含了在EME2000惯性系下的位置和速度的信息，以及预测的时间
     */
    public static SatelliteState forecastSatelliteStateByTle(BTle bTle, AbsoluteDate targetDate) {
        // 使用TLEPropagator
        TLEPropagator propagator = TLEPropagator.selectExtrapolator(new TLE(bTle));

        // 获取位置和速度向量
        PVCoordinates pvCoordinates = propagator.getPVCoordinates(targetDate, FramesFactory.getEME2000());

        // 构造并返回状态向量对象
        Vector3D position = pvCoordinates.getPosition();
        Vector3D velocity = pvCoordinates.getVelocity();
        SatelliteState satelliteStateEci = SatelliteState.builder()
                .x(position.getX())
                .y(position.getY())
                .z(position.getZ())
                .vx(velocity.getX())
                .vy(velocity.getY())
                .vz(velocity.getZ())
                .time(AbsoluteDateUtil.toUTC8LocaldateTime(targetDate))
                .build();

        return SatelliteState.convertECItoECEF(satelliteStateEci);
    }

    /**
     * 计算指定时刻的纬度幅角 (u)
     *
     * @param bTle       包含两行根数
     * @param targetDate 目标时刻的 AbsoluteDate 对象
     * @return 指定时刻的纬度幅角 u，单位为弧度
     */
    public static double forecastArgumentOfLatitude(BTle bTle, AbsoluteDate targetDate) {
        // 创建 TLE 推导器
        TLEPropagator propagator = TLEPropagator.selectExtrapolator(new TLE(bTle));

        // 计算指定日期的状态
        SpacecraftState state = propagator.propagate(targetDate);
        Orbit orbit = state.getOrbit();

        // 检查轨道类型
        if (orbit instanceof CartesianOrbit) {
            // 创建笛卡尔轨道
            CartesianOrbit cartesianOrbit = (CartesianOrbit) orbit;

            // 转换为开普勒轨道
            KeplerianOrbit keplerianOrbit = (KeplerianOrbit) OrbitType.KEPLERIAN.convertType(cartesianOrbit);

            // 计算纬度辐角
            double argumentOfPerigee = keplerianOrbit.getPerigeeArgument();
            double trueAnomaly = keplerianOrbit.getTrueAnomaly();

            // 计算纬度辐角 u，并确保结果在 [0, 2π) 范围内
            return MathUtil.positiveMod(argumentOfPerigee + trueAnomaly, 2 * Math.PI);
        } else if (orbit instanceof KeplerianOrbit) {
            // 如果已经是 KeplerianOrbit 类型
            KeplerianOrbit keplerianOrbit = (KeplerianOrbit) orbit;

            // 计算纬度辐角
            double argumentOfPerigee = keplerianOrbit.getPerigeeArgument();
            double trueAnomaly = keplerianOrbit.getTrueAnomaly();

            // 计算纬度辐角 u，并确保结果在 [0, 2π) 范围内
            return MathUtil.positiveMod(argumentOfPerigee + trueAnomaly, 2 * Math.PI);
        } else {
            throw new IllegalArgumentException("Unsupported Orbit type: " + orbit.getClass().getName());
        }
    }

    /**
     * 将TLE推导到指定时刻的六根数
     *
     * @param bTle       TLE 对象，包含两行根数
     * @param targetDate 推导的目标时刻
     * @return KeplerianElements对象，包含六根数
     * @throws Exception 如果发生错误
     */
    public static OrbitalElements getKeplerianElements(BTle bTle, AbsoluteDate targetDate) {
        // 创建TLE推导器
        TLEPropagator propagator = TLEPropagator.selectExtrapolator(new TLE(bTle));

        // 定义目标坐标系为 TOD (True Of Date)
        // 通常建议 useEOP 为 true 以应用地球定向参数修正
        // 您可以根据需要选择是否传入 IERSConventions，例如：FramesFactory.getTOD(IERSConventions.IERS_2010, true)
        Frame todFrame = FramesFactory.getTOD(true);

        // 获取目标时刻在TOD系下的位置速度矢量
        // TLEPropagator 会负责从其内部参考系 (通常是TEME) 转换到指定的 todFrame
        PVCoordinates pvInTOD = propagator.getPVCoordinates(targetDate, todFrame);

        // 使用 TOD 系下的 PV 坐标和 TOD 参考系直接构建开普勒轨道对象
        // 这样得到的开普勒根数就是相对于 TOD 系的
        KeplerianOrbit keplerianOrbit = new KeplerianOrbit(pvInTOD, todFrame, targetDate, Constants.WGS84_EARTH_MU);

        // 提取六根数
        double a = keplerianOrbit.getA();
        double e = keplerianOrbit.getE();
        double i = keplerianOrbit.getI();
        double raan = keplerianOrbit.getRightAscensionOfAscendingNode();
        double pa = keplerianOrbit.getPerigeeArgument();
        double anomaly = keplerianOrbit.getMeanAnomaly(); // 或者 getTrueAnomaly() / getEccentricAnomaly() 根据需求

        // 构建KeplerianElements对象
        final double doublePI = 2 * Math.PI;
        OrbitalElements orbitalElements = OrbitalElements.builder()
                .semiMajorAxis(a)
                .eccentricity(e)
                .inclination(MathUtil.positiveMod(i, doublePI)) // 确保倾角在合理范围，通常 [0, PI]
                .rightAscensionOfAscendingNode(MathUtil.positiveMod(raan, doublePI))
                .argumentOfPerigee(MathUtil.positiveMod(pa, doublePI))
                .meanAnomaly(MathUtil.positiveMod(anomaly, doublePI))
                .build();

        // 打印六根数
        // keplerianElements.printElements();

        return orbitalElements;
    }


    public static  OrbitalElements transOrbitElements(KeplerianOrbit keplerianOrbit){
        // 提取六根数
        double a = keplerianOrbit.getA();
        double e = keplerianOrbit.getE();
        double i = keplerianOrbit.getI();
        double raan = keplerianOrbit.getRightAscensionOfAscendingNode();
        double pa = keplerianOrbit.getPerigeeArgument();
        double anomaly = keplerianOrbit.getMeanAnomaly(); // 或者 getTrueAnomaly() / getEccentricAnomaly() 根据需求
        // 构建KeplerianElements对象
        return  OrbitalElements.builder()
                .semiMajorAxis(a/1000)
                .eccentricity(e)
                .inclination(MathUtil.degMod(i)) // 确保倾角在合理范围，通常 [0, PI]
                .rightAscensionOfAscendingNode(MathUtil.degMod(raan))
                .argumentOfPerigee(MathUtil.degMod(pa))
                .meanAnomaly(MathUtil.degMod(anomaly))
                .build();
    }

    /**
     * 根据TLE计算轨道14根数
     *
     * @param bTle       TLE 对象，包含两行根数
     * @param targetDate 推导的目标时刻
     * @return 轨道14根数对象
     * @throws Exception 如果发生错误
     */
    public static OrbitElements14 calculateOrbitElements14(BTle bTle, AbsoluteDate targetDate) throws Exception {
        // 获取Keplerian元素
        OrbitalElements orbitalElements = getKeplerianElements(bTle, targetDate);

        double e = orbitalElements.getEccentricity();
        double a0 = orbitalElements.getSemiMajorAxis();
        double perigeeArgument = orbitalElements.getArgumentOfPerigee();
        double meanAnomaly = orbitalElements.getMeanAnomaly();

        // 计算参数
        double m = 74.8; // 卫星质量，MD星，74.8kg TODO：从数据库中获取卫星质量
        double CDS = 2 * 0.5; // 阻力系数乘以横截面积，MD星，CD阻力系数为2，迎风面积0.5㎡ TODO：从数据库中获取阻力系数和迎风面积
        double rho = AtmosphericDensityCalculator.getAtmosphericDensity(bTle, targetDate); // 大气密度
        double p = a0 * (1 - e * e);

        // 常数定义
        double A2 = 3.0 / 2.0 * Constants.WGS84_EARTH_EQUATORIAL_RADIUS * Constants.WGS84_EARTH_EQUATORIAL_RADIUS * SpaceConstant.J2;
        double A4 = -35.0 / 8.0 * Constants.WGS84_EARTH_EQUATORIAL_RADIUS * Constants.WGS84_EARTH_EQUATORIAL_RADIUS * SpaceConstant.J4;

        // 计算DeltaA0
        double deltaA0 = a0 - Constants.WGS84_EARTH_EQUATORIAL_RADIUS;

        // 计算aDelta（拟平半长轴的一阶长期系数(由大气阻力及地球引力引起)）
        // CD: 空气阻力系数
        // S: 参考面积
        // m: 物体质量
        // rho: 大气密度
        // TODO：已核对
        double n0 = Math.sqrt(Constants.WGS84_EARTH_MU / Math.pow(a0, 3));
        double aDelta = -(CDS / m * n0 * Math.pow(a0, 2) * rho);

        // 计算I0，TODO：已核对
        double i0 = orbitalElements.getInclination();

        // 计算BigOmega0，TODO：已核对
        double bigOmega0 = orbitalElements.getRightAscensionOfAscendingNode();

        // 计算BigOmega1，TODO：已核对
        double bigOmega1 = -(A2 * Math.pow(Constants.WGS84_EARTH_EQUATORIAL_RADIUS, 2) / Math.pow(p, 2)) * n0 * Math.cos(i0)
                - Math.pow((A2 * Math.pow(Constants.WGS84_EARTH_EQUATORIAL_RADIUS, 2) / Math.pow(p, 2)), 2) * n0 * Math.cos(i0)
                * (2.5 - 19 / 6 * Math.pow(Math.sin(i0), 2) + A4 / Math.pow(A2, 2) * (6 / 7 - 1.5 * Math.pow(Math.sin(i0), 2)));

        // 计算Xi0
        double xi0 = e * Math.cos(perigeeArgument);

        // 计算XiDelta
        double xiDelta = CDS * m * n0 * a0 * rho * Math.cos(meanAnomaly) / e;

        // 计算Eta0
        double eta0 = -e * Math.sin(perigeeArgument);

        // 计算EtaDelta
        double etaDelta = -e * Math.sin(perigeeArgument);

        // 计算SmallOmega1
        double smallOmega1 = n0 * (A2 * Math.pow(Constants.WGS84_EARTH_EQUATORIAL_RADIUS, 2) * Math.pow(p, 2) * (2 - 5.0 / 2.0 * Math.sin(i0) * Math.sin(i0))) / Math.pow(p, 3);

        // 计算Lambda0
        double lambda0 = meanAnomaly + perigeeArgument;

        // 计算Lambda1
        double lambda1 = (A2 * Math.pow(Constants.WGS84_EARTH_EQUATORIAL_RADIUS, 2) * Math.pow(p, 2) * n0 * (2 - 2.5 * Math.sin(i0) * Math.sin(i0) + (1 - 1.5 * Math.sin(i0) * Math.sin(i0)) * (1 - Math.pow(Math.cos(perigeeArgument), 2) - Math.pow(Math.sin(perigeeArgument), 2))) +
                A2 * Math.pow(Constants.WGS84_EARTH_EQUATORIAL_RADIUS, 2) * Math.pow(p, 2) * 2 * n0 * (9 - 263.0 / 12.0 * Math.sin(i0) * Math.sin(i0) + 34.0 / 12.0 * Math.pow(Math.sin(i0), 4)) +
                A4 * A2 * (12.0 * 7 - 9.0 * 3 * 1.0 / 4.0 * Math.sin(i0) * Math.sin(i0) + 2 * 14 * Math.pow(Math.sin(i0), 4))) / Math.pow(p, 3);

        // 计算Lambda2
        double lambda2 = -0.75 * n0 * a0 / a0; // 实际应该是 a/a，这里为了简化保留原公式

        // 计算t0
        double t0 = targetDate.durationFrom(AbsoluteDate.J2000_EPOCH);

        // 创建OrbitElements14对象
        OrbitElements14 elements = new OrbitElements14();
        elements.setDeltaA0(deltaA0);
        elements.setADelta(aDelta);
        elements.setI0(i0);
        elements.setBigOmega0(bigOmega0);
        elements.setBigOmega1(bigOmega1);
        elements.setXi0(xi0);
        elements.setXiDelta(xiDelta);
        elements.setEta0(eta0);
        elements.setEtaDelta(etaDelta);
        elements.setSmallOmega1(smallOmega1);
        elements.setLambda0(lambda0);
        elements.setLambda1(lambda1);
        elements.setLambda2(lambda2);
        elements.setT0(t0);

        // 返回结果
        return elements;
    }

    /**
     * 根据半长轴、偏心率计算近地点、远地点高度
     *
     * @param semiMajorAxisKm 半长轴，单位 km
     * @param eccentricity    偏心率
     * @return [近地点高度, 远地点高度]，单位 km
     */
    public static double[] perigeeApogeeHeight(double semiMajorAxisKm, double eccentricity) {
        return new double[]{
                semiMajorAxisKm * (1 - eccentricity) - RE,
                semiMajorAxisKm * (1 + eccentricity) - RE
        };
    }

    public static double normalDeg(double deg) {
        double result = modDeg(deg);
        if (result < 0) {
            result += 360.0;
        }
        return result;
    }
    public static double modDeg(double deg) {
        return deg % 360.0;
    }


    public static KeplerianOrbit getKeplerianOrbit(TLEPropagator propagator, AbsoluteDate targetDate){
        //默认都用TOD坐标
        KeplerianOrbit osculatingOrbit =  new KeplerianOrbit(propagator.getPVCoordinates(targetDate,propagator.getFrame()),propagator.getFrame(),targetDate, Constants.WGS84_EARTH_MU);

        UnnormalizedSphericalHarmonicsProvider provider = GravityFieldFactory.getUnnormalizedProvider(5, 0);

        double EPSILON_DEFAULT = 1.0e-08;
        int MAX_ITERATIONS_DEFAULT = 20000;

        return BrouwerLyddanePropagator.computeMeanOrbit(
                osculatingOrbit,
                provider,
                provider.onDate(osculatingOrbit.getDate()),
                BrouwerLyddanePropagator.M2
                ,EPSILON_DEFAULT,MAX_ITERATIONS_DEFAULT);
    }

    // public static void main(String[] args) throws Exception {
    //     OrekitUtil.init();
    //
    //     String line1 = "1 49319U 21091E   24204.79421815  .00015138  00000-0  50099-3 0  9992";
    //     String line2 = "2 49319  97.4484  37.9552 0011337 324.3658  35.6825 15.31360512154029";
    //
    //     AbsoluteDate absoluteDate = AbsoluteDateUtil.utcToAbsoluteDate(DateUtil.toLocalDateTime("2024-07-23 05:00:00"));
    //
    //     double argumentOfLatitude = forecastArgumentOfLatitude(new BTle(line1, line2), absoluteDate);
    //
    //     // OrbitUtil.getKeplerianElements(line1, line2, absoluteDate);
    //     // OrbitElements14 elements = OrbitUtil.calculateOrbitElements14(line1, line2, absoluteDate);
    //
    //     // 输出计算结果
    //     // System.out.println(elements);
    // }

    /**
     * 规范化角度到0-360度范围
     * @param angle 输入角度
     * @return 规范化后的角度
     */
    private static double normalizeAngle(double angle) {
        double result = angle % 360.0;
        if (result < 0) {
            result += 360.0;
        }
        return result;
    }

    public static void main(String[] args) {
        try {
            // 初始化Orekit数据库
            OrekitUtil.init(); // 确保这正确加载了 Orekit 数据，包括重力场文件


            // 2. 定义 TLE 和目标时间
            TLE tle = new TLE(
                    "1 58646U 23205B   25127.18087774  .00006260  00000-0  27848-3 0  9996",
                    "2 58646  97.3736 150.5222 0007666   3.0392 357.0890 15.21810004 75629");
            AbsoluteDate targetDate = new AbsoluteDate(2025, 6, 25, 23, 0, 0.0, TimeScalesFactory.getUTC());

            // 3. 使用 SGP4 在 TEME 系中传播
            TLEPropagator tlePropagator = TLEPropagator.selectExtrapolator(tle);
            Frame teme = tlePropagator.getFrame(); // 这是 TEME 坐标系
            PVCoordinates pvInTeme = tlePropagator.getPVCoordinates(targetDate);

            // 4. 【已更改】定义目标坐标系为 TOD (True Of Date)
            // 参数 "true" 表示应用地球定向参数 (EOP) 的修正，以获得最高精度
            Frame tod = FramesFactory.getTOD(true);

            // 5. 【已更改】将 PV 坐标从 TEME 变换到 TOD
            Transform temeToTod = teme.getTransformTo(tod, targetDate);
            PVCoordinates pvInTod = temeToTod.transformPVCoordinates(pvInTeme);


            // 6. 加载引力场模型并获取正确的 mu
            UnnormalizedSphericalHarmonicsProvider provider = GravityFieldFactory.getUnnormalizedProvider(5, 0);
            double mu = provider.getMu(); // 使用与引力场模型一致的 mu

            // 7. 【已更改】在 TOD 坐标系下创建物理意义正确的瞬时轨道
            KeplerianOrbit osculatingOrbit = new KeplerianOrbit(pvInTod, tod, targetDate, mu);

            // 8. 设置合理的迭代参数
            int maxIterations = 100; // Orekit 默认值，通常足够
            double tolerance = 1.0e-12; // 一个合适的收敛精度

            // 9. 执行转换
            KeplerianOrbit meanOrbit = BrouwerLyddanePropagator.computeMeanOrbit(
                    osculatingOrbit,
                    provider,
                    provider.onDate(osculatingOrbit.getDate()),
                    BrouwerLyddanePropagator.M2,
                    tolerance,
                    maxIterations);

            // 10. 打印结果进行验证
            System.out.println("瞬时轨道 (Osculating Orbit in GCRF):");
            System.out.println(osculatingOrbit);
            System.out.println("\n平轨道 (Brouwer-Lyddane Mean Orbit in GCRF):");
            System.out.println(meanOrbit);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
