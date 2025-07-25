package com.ht.cloud.utils.orbit;

import com.ht.cloud.constant.SpaceConstant;
import com.ht.cloud.model.bo.KeplerianElements;
import com.ht.cloud.model.bo.OrbitElements14;
import com.ht.cloud.model.bo.SatelliteState;
import com.ht.cloud.model.bo.geo.TLE;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.utils.AtmosphericDensityCalculator;
import com.ht.cloud.utils.MathUtil;
import com.ht.cloud.utils.OrekitUtil;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.sf.core.utils.DateUtil;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.orbits.CartesianOrbit;
import org.orekit.orbits.KeplerianOrbit;
import org.orekit.orbits.Orbit;
import org.orekit.orbits.OrbitType;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.analytical.tle.TLEPropagator;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.Constants;
import org.orekit.utils.PVCoordinates;

/**
 * @program: sat-manager-cloud
 * @description: 轨道计算工具类
 * @author: JiachengLai
 * @create: 2024-07-23
 **/
public class OrbitUtil {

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
    public static KeplerianElements getKeplerianElements(BTle bTle, AbsoluteDate targetDate) {
        // 创建TLE推导器
        TLEPropagator propagator = TLEPropagator.selectExtrapolator(new TLE(bTle));

        // 获取目标时刻的位置速度矢量
        PVCoordinates pvCoordinates = propagator.getPVCoordinates(targetDate, FramesFactory.getTEME());

        // 获取地球惯性参考系
        Frame inertialFrame = FramesFactory.getGCRF();

        // 转换为笛卡尔轨道
        Orbit orbit = new CartesianOrbit(pvCoordinates, inertialFrame, targetDate, Constants.WGS84_EARTH_MU);

        // 转换为开普勒轨道
        KeplerianOrbit keplerianOrbit = (KeplerianOrbit) OrbitType.KEPLERIAN.convertType(orbit);
        double a = keplerianOrbit.getA();
        double e = keplerianOrbit.getE();
        double i = keplerianOrbit.getI();
        double raan = keplerianOrbit.getRightAscensionOfAscendingNode();
        double pa = keplerianOrbit.getPerigeeArgument();
        double anomaly = keplerianOrbit.getMeanAnomaly();

        // 构建KeplerianElements对象
        final double doublePI = 2 * Math.PI;
        KeplerianElements keplerianElements = KeplerianElements.builder()
                .semiMajorAxis(a)
                .eccentricity(e)
                .inclination(MathUtil.positiveMod(i, doublePI))
                .rightAscensionOfAscendingNode(MathUtil.positiveMod(raan, doublePI))
                .argumentOfPerigee(MathUtil.positiveMod(pa, doublePI))
                .meanAnomaly(MathUtil.positiveMod(anomaly, doublePI))
                .build();

        // 打印六根数
        // keplerianElements.printElements();

        return keplerianElements;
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
        KeplerianElements keplerianElements = getKeplerianElements(bTle, targetDate);

        double e = keplerianElements.getEccentricity();
        double a0 = keplerianElements.getSemiMajorAxis();
        double perigeeArgument = keplerianElements.getArgumentOfPerigee();
        double meanAnomaly = keplerianElements.getMeanAnomaly();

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
        double i0 = keplerianElements.getInclination();

        // 计算BigOmega0，TODO：已核对
        double bigOmega0 = keplerianElements.getRightAscensionOfAscendingNode();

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

    public static void main(String[] args) throws Exception {
        OrekitUtil.init();

        String line1 = "1 49319U 21091E   24204.79421815  .00015138  00000-0  50099-3 0  9992";
        String line2 = "2 49319  97.4484  37.9552 0011337 324.3658  35.6825 15.31360512154029";

        AbsoluteDate absoluteDate = AbsoluteDateUtil.utcToAbsoluteDate(DateUtil.toLocalDateTime("2024-07-23 05:00:00"));

        double argumentOfLatitude = forecastArgumentOfLatitude(new BTle(line1, line2), absoluteDate);

        // OrbitUtil.getKeplerianElements(line1, line2, absoluteDate);
        // OrbitElements14 elements = OrbitUtil.calculateOrbitElements14(line1, line2, absoluteDate);

        // 输出计算结果
        // System.out.println(elements);
    }
}
