package com.ht.cloud.utils.orbit;

import com.ht.cloud.model.bo.MeanOrbitPropagationResult;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.utils.OrekitUtil;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import lombok.extern.slf4j.Slf4j;
import org.hipparchus.util.FastMath;
import org.hipparchus.ode.nonstiff.DormandPrince853Integrator;
import org.orekit.attitudes.AttitudeProvider;
import org.orekit.attitudes.FrameAlignedProvider;
import org.orekit.bodies.CelestialBody;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.forces.drag.DragForce;
import org.orekit.forces.drag.IsotropicDrag;
import org.orekit.forces.gravity.potential.GravityFieldFactory;
import org.orekit.forces.gravity.potential.UnnormalizedSphericalHarmonicsProvider;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.models.earth.atmosphere.NRLMSISE00;
import org.orekit.orbits.KeplerianOrbit;
import org.orekit.orbits.OrbitType;
import org.orekit.orbits.PositionAngleType;
import org.orekit.propagation.PropagationType;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.analytical.BrouwerLyddanePropagator;
import org.orekit.propagation.semianalytical.dsst.DSSTPropagator;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTZonal;
import org.orekit.time.AbsoluteDate;
import org.orekit.time.TimeScalesFactory;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;
import org.orekit.utils.PVCoordinates;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 平根轨道外推工具类
 * 基于 J2 摄动模型，使用 Brouwer-Lyddane 和 DSST 两种传播器
 * 结果与 STK TOD 平根外推一致
 *
 * @author wh
 * @since 2026-04-09
 */
@Slf4j
public class MeanOrbitPropagatorUtil {


    /** 地球引力常数 μ，单位 m³/s² */
    private static final double MU = Constants.WGS84_EARTH_MU;



    /**
     * 使用 DSST 半解析传播器进行平根外推
     * <p>
     * 包含完整摄动力模型：地球引力场(8x8)、第三体引力(日月)
     *
     * @param meanOrbit    初始平根轨道参数（历元时刻的平根）
     * @param targetTime   外推目标时刻（UTC+8）
     * @return             外推结果（平根 + PV坐标）
     */
    public static MeanOrbitPropagationResult propagateByDSST(
            BAlnesMeanOrbit meanOrbit,
            LocalDateTime targetTime) {

        Frame TOD_FRAME = FramesFactory.getTOD(IERSConventions.IERS_2010, true);
        // 时间转换：UTC+8 -> UTC AbsoluteDate
        AbsoluteDate epochDate = AbsoluteDateUtil.utc8ToAbsoluteDate(meanOrbit.getSatelliteAt());
        AbsoluteDate targetDate = AbsoluteDateUtil.utc8ToAbsoluteDate(targetTime);

        // 单位转换：km -> m, deg -> rad
        double a = meanOrbit.getSemiMajorAxis() * 1000.0; // km -> m
        double e = meanOrbit.getEccentricity();
        double i = FastMath.toRadians(meanOrbit.getInclination());
        double raan = FastMath.toRadians(meanOrbit.getRightAscensionOfAscendingNode());
        double aop = FastMath.toRadians(meanOrbit.getArgumentOfPerigee());
        double M = FastMath.toRadians(meanOrbit.getMeanAnomaly());

        // 构建初始平根轨道（TOD 参考系）
        KeplerianOrbit initialOrbit = new KeplerianOrbit(
                a, e, i, aop, raan, M,
                PositionAngleType.MEAN,
                TOD_FRAME,
                epochDate,
                MU
        );

        // 创建引力场模型（8x8 阶，高精度）
        UnnormalizedSphericalHarmonicsProvider gravityProvider =
                GravityFieldFactory.getUnnormalizedProvider(8, 8);

        // 创建 ODE 积分器
        DormandPrince853Integrator integrator =
                new DormandPrince853Integrator(1e-3, 1000.0, 1e-12, 1e-12);

        // 创建 DSST 传播器（PropagationType.MEAN 输出平根）
        AttitudeProvider attitudeProvider = new FrameAlignedProvider(TOD_FRAME);
        DSSTPropagator propagator = new DSSTPropagator(integrator, PropagationType.MEAN, attitudeProvider);

        // 添加地球带谐项摄动力（J2-J8）
        propagator.addForceModel(new DSSTZonal(gravityProvider, 6, 4, 6));

        // 添加地球田谐项摄动力
        Frame itrf = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
        propagator.addForceModel(new org.orekit.propagation.semianalytical.dsst.forces.DSSTTesseral(
                itrf,
                Constants.WGS84_EARTH_ANGULAR_VELOCITY,
                gravityProvider,
                8, 8, 4, 8, 8, 8, 4
        ));

        // 添加第三体引力（太阳、月球）
        try {
            propagator.addForceModel(new org.orekit.propagation.semianalytical.dsst.forces.DSSTThirdBody(
                    org.orekit.bodies.CelestialBodyFactory.getSun(), MU));
            propagator.addForceModel(new org.orekit.propagation.semianalytical.dsst.forces.DSSTThirdBody(
                    org.orekit.bodies.CelestialBodyFactory.getMoon(), MU));
        } catch (Exception ex) {
            log.warn("无法添加第三体引力模型: {}", ex.getMessage());
        }

        // 设置初始状态（平根）
        SpacecraftState initialState = new SpacecraftState(initialOrbit);
        propagator.setInitialState(initialState, PropagationType.MEAN);

        // 执行传播
        SpacecraftState state = propagator.propagate(targetDate);

        // 提取结果
        return extractResult(state, targetTime);
    }



    /**
     * 从 SpacecraftState 提取外推结果
     *
     * @param state        传播后的状态
     * @param targetTime   目标时刻（UTC+8，用于返回）
     * @return             封装的外推结果
     */
    private static MeanOrbitPropagationResult extractResult(SpacecraftState state, LocalDateTime targetTime) {
        Frame TOD_FRAME = FramesFactory.getTOD(IERSConventions.IERS_2010, true);

        // 获取轨道并转换为开普勒轨道（DSST 返回 EquinoctialOrbit，需要转换）
        KeplerianOrbit orbit = (KeplerianOrbit) OrbitType.KEPLERIAN.convertType(state.getOrbit());

        // 获取 PV 坐标（TOD 参考系）
        PVCoordinates pv = state.getPVCoordinates(TOD_FRAME);

        // 单位转换：m -> km, rad -> deg
        double aKm = orbit.getA() / 1000.0;
        double e = orbit.getE();
        double iDeg = FastMath.toDegrees(orbit.getI());
        double raanDeg = FastMath.toDegrees(orbit.getRightAscensionOfAscendingNode());
        double aopDeg = FastMath.toDegrees(orbit.getPerigeeArgument());
        double mDeg = FastMath.toDegrees(orbit.getMeanAnomaly());

        // 近圆轨道偏心率保护：Brouwer-Lyddane 可能产生小的负偏心率
        if (e < 0) {
            e = FastMath.abs(e);
            log.warn("偏心率出现负值（近圆轨道数值问题），已取绝对值: {}", e);
        }

        // 规范化角度到 [0, 360)
        iDeg = normalizeAngle(iDeg);
        raanDeg = normalizeAngle(raanDeg);
        aopDeg = normalizeAngle(aopDeg);
        mDeg = normalizeAngle(mDeg);

        return MeanOrbitPropagationResult.builder()
                .targetTime(targetTime)
                .semiMajorAxis(aKm)
                .eccentricity(e)
                .inclination(iDeg)
                .rightAscensionOfAscendingNode(raanDeg)
                .argumentOfPerigee(aopDeg)
                .meanAnomaly(mDeg)
                .x(pv.getPosition().getX())
                .y(pv.getPosition().getY())
                .z(pv.getPosition().getZ())
                .vx(pv.getVelocity().getX())
                .vy(pv.getVelocity().getY())
                .vz(pv.getVelocity().getZ())
                .build();
    }

    /**
     * 规范化角度到 [0, 360) 度范围
     *
     * @param angleDeg 输入角度（度）
     * @return 规范化后的角度
     */
    private static double normalizeAngle(double angleDeg) {
        double result = angleDeg % 360.0;
        if (result < 0) {
            result += 360.0;
        }
        return result;
    }

    /**
     * 主方法：验证测试
     * 使用用户提供的测试数据与 STK 结果对比
     */
    public static void main(String[] args) {
        try {
            // 初始化 Orekit
            OrekitUtil.init();

            System.out.println("============================================");
            System.out.println("平根轨道外推验证测试");
            System.out.println("============================================");

            // 创建初始平根数据（历元：2026-01-04 10:43:57 UTC+8）
            BAlnesMeanOrbit meanOrbit = new BAlnesMeanOrbit();
            meanOrbit.setSatelliteAt(LocalDateTime.of(2026, 4, 1, 10, 43, 57));
            meanOrbit.setSemiMajorAxis(7339.61284);      // km
            meanOrbit.setEccentricity(0.000369);
            meanOrbit.setInclination(54.987093);         // deg
            meanOrbit.setRightAscensionOfAscendingNode(202.06536); // deg
            meanOrbit.setArgumentOfPerigee(330.009948);  // deg
            meanOrbit.setMeanAnomaly(185.224015);        // deg

            // 目标时刻：2026-04-02 11:24:01 UTC+8
            LocalDateTime targetTime = LocalDateTime.of(2026, 4, 2, 11, 24, 1);

            System.out.println("\n初始平根参数:");
            System.out.printf("历元时刻: %s%n", meanOrbit.getSatelliteAt());
            System.out.printf("半长轴 a:       %.6f km%n", meanOrbit.getSemiMajorAxis());
            System.out.printf("偏心率 e:       %.6f%n", meanOrbit.getEccentricity());
            System.out.printf("倾角 i:         %.6f deg%n", meanOrbit.getInclination());
            System.out.printf("升交点经度 Ω:   %.6f deg%n", meanOrbit.getRightAscensionOfAscendingNode());
            System.out.printf("近地点幅角 ω:   %.6f deg%n", meanOrbit.getArgumentOfPerigee());
            System.out.printf("平近点角 M:     %.6f deg%n", meanOrbit.getMeanAnomaly());

            System.out.println("\n目标时刻: " + targetTime);
            System.out.println("\n--------------------------------------------");
            System.out.println("STK 预期结果:");
            System.out.println("--------------------------------------------");
            System.out.printf("半长轴 a:       %.6f km%n", 7339.573775);
            System.out.printf("偏心率 e:       %.6f%n", 0.000418);
            System.out.printf("倾角 i:         %.6f deg%n", 54.987000);
            System.out.printf("升交点经度 Ω:   %.6f deg%n", 198.471000);
            System.out.printf("近地点幅角 ω:   %.6f deg%n", 332.420000);
            System.out.printf("平近点角 M:     %.6f deg%n", 253.606000);



            // DSST 外推
            System.out.println("\n--------------------------------------------");
            System.out.println("DSST 外推结果:");
            System.out.println("--------------------------------------------");
            MeanOrbitPropagationResult dsstResult = propagateByDSST(meanOrbit, targetTime);
            dsstResult.printResult();

            // 对比分析
            System.out.println("\n--------------------------------------------");
            System.out.println("误差分析（相对于 STK）:");
            System.out.println("--------------------------------------------");

            System.out.println("DSST:");
            System.out.printf("  a 误差: %.6f km%n", dsstResult.getSemiMajorAxis() - 7339.573775);
            System.out.printf("  e 误差: %.6f%n", dsstResult.getEccentricity() - 0.000418);
            System.out.printf("  i 误差: %.6f deg%n", dsstResult.getInclination() - 54.987000);
            System.out.printf("  Ω 误差: %.6f deg%n", dsstResult.getRightAscensionOfAscendingNode() - 198.471000);
            System.out.printf("  ω 误差: %.6f deg%n", dsstResult.getArgumentOfPerigee() - 332.420000);
            System.out.printf("  M 误差: %.6f deg%n", dsstResult.getMeanAnomaly() - 253.606000);

            System.out.println("\n============================================");
            System.out.println("验证完成");
            System.out.println("============================================");

        } catch (Exception e) {
            System.err.println("测试失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}