package com.ht.cloud.utils;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.bo.formation.OrbitControlPlanConfig;
import com.ht.cloud.model.dto.formation.FUREQ13_IgnitionTimingDTO;
import com.ht.cloud.model.dto.formation.FUREQ13_InputDTO;
import com.ht.cloud.model.dto.formation.FUREQ13_OrbitControlResultDTO;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.model.enums.DeployStageEnum;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.ht.cloud.utils.orbit.OrbitUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.exception.MarkDataException;
import com.sf.core.utils.JacksonUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.hipparchus.ode.events.Action;
import org.hipparchus.ode.nonstiff.DormandPrince853Integrator;
import org.orekit.attitudes.AttitudeProvider;
import org.orekit.attitudes.FrameAlignedProvider;
import org.orekit.bodies.CelestialBody;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.bodies.OneAxisEllipsoid;
import org.orekit.forces.gravity.potential.GravityFieldFactory;
import org.orekit.forces.gravity.potential.UnnormalizedSphericalHarmonicsProvider;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.orbits.Orbit;
import org.orekit.orbits.PositionAngleType;
import org.orekit.propagation.PropagationType;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.events.EclipseDetector;
import org.orekit.propagation.events.EventDetector;
import org.orekit.propagation.events.handlers.EventHandler;
import org.orekit.propagation.semianalytical.dsst.DSSTPropagator;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTTesseral;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTThirdBody;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTZonal;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 单批次轨控点火时刻计算工具类 (FUREQ13)
 * 参考文档：space-fusion-satellite/md/111.md
 *
 * @author Claude
 * @date 2026-04-08
 */
@Slf4j
public class OrbitControlIgnitionCalculator {

    private static void calcMinRevFirstControl(BAlnesMeanOrbit localOrbital, OrbitControlPlanConfig planConfig, double deltaBarAmM, LocalDateTime cmdUploadTime
            , LocalDateTime tm0p) {
        int dm = (int) Math.floor(deltaBarAmM / planConfig.getBatPlanRaiseM());
        double t0 = SatelliteFormationUtil.calculateOrbitPeriodM(localOrbital.getSemiMajorAxisM());
        int p1 = 2;
        if (dm == 1) {
            p1 += (int) Math.floor(LocalDateTimeUtil.between(cmdUploadTime, SatelliteFormationUtil.maxTime(cmdUploadTime, tm0p), ChronoUnit.SECONDS) / t0);
        }
        planConfig.setMinRevFirstAuto(p1);
    }


    // ==================== 主计算方法 ====================

    /**
     * 计算单批次轨控点火时刻
     *
     * @param input 输入参数封装
     * @return 计算结果
     */
    public static FUREQ13_OrbitControlResultDTO calculate(FUREQ13_InputDTO input) {
        // 参数校验
        // 初始化结果对象
        FUREQ13_OrbitControlResultDTO result = FUREQ13_OrbitControlResultDTO.builder()
                .ignitionTimings(new ArrayList<>())
                .build();
        //初始化每秒的消耗
        input.calcFUREQ8();
        // 获取轨道参数
        BAlnesMeanOrbit localOrbit = input.getLocalOrbit();
        localOrbit.calcArgOfLat();
        double aTOD = localOrbit.getSemiMajorAxisM(); // km -> m
        // ==================== 步骤 f：计算待控量 Δā_mp ====================
        double deltaAmp = calculateControlAmount(input, aTOD);
        result.setPlannedDeltaA(deltaAmp);

        double e = localOrbit.getEccentricity();
        double iTOD = localOrbit.getInclination();
        double omegaTOD = localOrbit.getArgumentOfPerigee(); // 近地点幅角 (deg)
        double lambdaTOD = localOrbit.getArgOfLat(); // 纬度幅角 (deg)

        // ==================== 步骤 a：计算轨道交点周期 T_dTOD ====================
        // 式(39): T_dTOD = T_TOD * [1 - (3*J2*Re²) / (2*(1-e²)² * a_TOD²) * (3 - 2.5*sin²(i_TOD))]
        double tTOD = SatelliteFormationUtil.calculateOrbitPeriod(localOrbit.getSemiMajorAxis());
        double tDTOD = calculateNodalPeriod(tTOD, e, aTOD, iTOD);

        // ==================== 步骤 b：计算轨道纬度幅角变化率 λ̇_TOD ====================
        // 式(40): λ̇_TOD = 360 / T_dTOD (deg/s)
        double lambdaDotTOD = 360.0 / tDTOD;

        // ==================== 步骤 c：计算轨道远地点纬度幅角 v0 ====================
        // 式(41): v0 = mod(ω_TOD + 180°, 360°)
        double v0 = OrbitUtil.modDeg(omegaTOD + 180.0);
        // ==================== 步骤 d：计算首次过站后首个远地点时刻相对量 Δt_a ====================
        // 式(42): 根据当前纬度幅角 λ0 与 v0 的关系计算
        double lambda0 = localOrbit.getArgOfLat();
        double deltaTa;
        if (lambda0 <= v0) {
            deltaTa = (v0 - lambdaTOD) / lambdaDotTOD;
        } else {
            deltaTa = (v0 + 360.0 - lambdaTOD) / lambdaDotTOD;
        }

        //单次点火最大时长 maxT_p (s) 对应：表19-序号5
        double maxIgnitionDurationSec = input.getControlConfig().getMaxIgnTime();

        // 连续轨控最多圈数 N_p 对应：表19-序号6
        int maxIgnitionCount = input.getControlConfig().getMaxTkOrbits();

        // 电推启动延时 Δt_fDelay (s) * 对应：表19-序号7
        double thrusterDelaySec = input.getControlConfig().getEpStartDelay();

        // 首控最小圈号 minP 对应：表19-序号8  //如果是相位精控，是为计算所得
        if (!input.getPlanConfig().getDepStage().isAscent()) {
            calcMinRevFirstControl(localOrbit, input.getPlanConfig(), input.getDeltaAm(), input.getCommandUploadTime()
                    , input.getFureq9_orbitRaiseTimeResult().getManeuverStartTime());
        }
        int minRevFirstControl = input.getPlanConfig().getMinRevFirstAuto();


        // 地影区最大点火时长 Δt_pmax (s) 对应：表19-序号10
        double eclipseAllowedDurationSec = input.getControlConfig().getEclipseAllowTime();

        // ==================== 步骤 e：考虑指令上注时机修正 Δt_a0 ====================
        // 式(43): Δt_a0 = Δt_a + k * T_TOD
        double deltaTa0 = calculateCorrectedApogeeTime(
                deltaTa, tTOD, input.getEpochTime(), input.getCommandUploadTime(),
                thrusterDelaySec, maxIgnitionDurationSec
        );


        // ==================== 步骤 g：计算待轨控圈数 N_p' ====================
        // 式(47): N_p' = floor(Δā_mp / (maxT_p * Δā_1s)) + 1  这里是升轨
        int npPrime = (int) Math.floor(deltaAmp / (maxIgnitionDurationSec * input.getSmaChangePerSec())) + 1;
        if (input.getPlanConfig().getDepStage().isAscent()) {
            // 限制不超过最大圈数
            npPrime = Math.min(npPrime, maxIgnitionCount);
        } else {
            // 限制不超过最大的计算圈数
            npPrime = Math.min(npPrime, maxIgnitionCount + 2 - minRevFirstControl);
        }
        result.setIgnitionCount(npPrime);
        if (npPrime <= 0) {
            throw new InvalidParamException("异常点火圈数: " + npPrime);
        }
        // ==================== 步骤 h：计算本批次首次理论轨控点火起止时刻 ====================
        // 式(48)
        LocalDateTime epochTime = input.getEpochTime();
        double maxTp = maxIgnitionDurationSec, minTp = input.getControlConfig().getMinIgnTime();
        int minP = minRevFirstControl;


        // 计算两个候选时间，取较大值
        double candidate1 = deltaTa0 - 0.5 * maxTp;
        double candidate2 = deltaTa0 + (minP - 2) * tTOD - 0.5 * maxTp;
        double tp01Offset = Math.max(Math.floor(candidate1), Math.floor(candidate2));

        List<FUREQ13_IgnitionTimingDTO> timings = new ArrayList<>();
        LocalDateTime tp01 = plusSeconds(epochTime, tp01Offset);

        double maxTp2 = Math.max(Math.floor(deltaAmp / input.getSmaChangePerSec()) + 1, minTp);
        double minTp2 = Math.min(maxTp2, maxTp);
        LocalDateTime tpf1 = plusSeconds(tp01, minTp2);

        // ==================== 步骤 i & j：计算各圈点火时刻并进行地影修正 ====================
        // 计算地影数据（覆盖所有点火弧段）- 使用轨道根数计算
        List<EclipseCycle> eclipses = calculateEclipsesForIgnitions(
                localOrbit, epochTime, tTOD, npPrime, tp01Offset, maxTp
        );

        log.info("地影时刻 \n");
        eclipses.forEach(EclipseCycle::pringMsg);
        double eclipseOffset = calculateEclipseOffset(tp01, tpf1, eclipses, eclipseAllowedDurationSec);
        log.info("计算地影规避偏置量: {}", eclipseOffset);

        for (int npIdx = 1; npIdx <= npPrime; npIdx++) {
            // 式(49): 非首次轨控点火起止时刻
            int offsetIdx = npIdx - 1;
            LocalDateTime tp0i = plusSeconds(tp01, offsetIdx * tTOD);
            LocalDateTime tpfi = plusSeconds(tpf1, offsetIdx * tTOD);
            if (npIdx == npPrime) {
                double tpfiMaxTp = Math.max(Math.floor(deltaAmp / input.getSmaChangePerSec() - offsetIdx * maxTp), minTp);
                double tpfiMinTp = Math.min(maxTp, tpfiMaxTp);
                tpfi = plusSeconds(tp0i, tpfiMinTp);
            }
            LocalDateTime tMp0i = plusSeconds(tp0i, eclipseOffset);
            LocalDateTime tMpfi = plusSeconds(tpfi, eclipseOffset);
            LocalDateTime tMsi = plusSeconds(tMp0i, -thrusterDelaySec);

            FUREQ13_IgnitionTimingDTO timing = FUREQ13_IgnitionTimingDTO.builder()
                    .ignitionIndex(npIdx)
                    .thrusterStartTime(tMsi)    //电推启动时刻
                    .ignitionStartTime(tMp0i)  //电推点火开始时刻
                    .ignitionEndTime(tMpfi)     //电推点火结束时刻

                    .ignitionSec(LocalDateTimeUtil.between(tMp0i, tMpfi, ChronoUnit.SECONDS))
                    .build();
            timing.setEstimatedFuel(input.getFuelConsumptionPerSec() * timing.getIgnitionSec());
            timings.add(timing);
        }

        result.setIgnitionTimings(timings);

        // 转换为 IntStream 后直接调用 sum()
        long ignitionSecTotal = timings.stream()
                .mapToLong(FUREQ13_IgnitionTimingDTO::getIgnitionSec)
                .sum();
        double estimatedFuel = timings.stream()
                .mapToDouble(FUREQ13_IgnitionTimingDTO::getEstimatedFuel)
                .sum();
        result.setIgnitionSecTotal(ignitionSecTotal);
        // ==================== 步骤 k：预估本批次燃料消耗 ====================
        // 式(53): ΔM_Sfuel = ΔM_fuel1s * N_p' * T_ignition
//        double estimatedFuel = input.getFuelConsumptionPerSec() * npPrime * eclipseOffset;
        result.setEstimatedFuelConsumption(estimatedFuel);
        return result;
    }


    // ==================== 辅助计算方法 ====================

    /**
     * 计算轨道交点周期 T_dTOD
     * 式(39): T_dTOD = T_TOD * [1 - (3*J2*Re²) / (2*(1-e²)² * a_TOD²) * (3 - 2.5*sin²(i_TOD))]
     *
     * @param tTOD    原始轨道周期 (s)
     * @param e       偏心率
     * @param aTOD    半长轴 (m)
     * @param iTOD 轨道倾角 (deg)
     * @return 交点周期 (s)
     */
    private static double calculateNodalPeriod(double tTOD, double e, double aTOD, double iTOD) {
        double reM = SatelliteFormationUtil.RE_M; // km -> m
        double oneMinusE2 = 1.0 - Math.pow(e, 2);
        double sinI = Math.sin(Math.toRadians(iTOD));
        double sinI2 = sinI * sinI;

        double numerator = 3.0 * SatelliteFormationUtil.J2 * reM * reM;
        double denominator = 2.0 * oneMinusE2 * oneMinusE2 * aTOD * aTOD;
        double inclinationFactor = 3.0 - 2.5 * sinI2;

        double correction = (numerator / denominator) * inclinationFactor;
        return tTOD * (1.0 - correction);
    }

    /**
     * 考虑指令上注时机修正远地点时刻相对量
     * 式(43): Δt_a0 = Δt_a + k * T_TOD
     */
    private static double calculateCorrectedApogeeTime(
            double deltaTa,
            double tTOD,
            LocalDateTime epochTime,
            LocalDateTime commandUploadTime,
            double delaySec,
            double maxTp
    ) {
        int k = -1;
        for (int ki = 0; ki <= 2; ki++) {
            double dta0 = deltaTa + ki * tTOD;
            // 逻辑判断 k
            LocalDateTime dtaTime = epochTime.plusSeconds((long) dta0);
            LocalDateTime rangeStart = commandUploadTime.plusSeconds((long) (delaySec + maxTp / 2));
            LocalDateTime rangeEnd = commandUploadTime.plusSeconds((long) dta0);
            if (dtaTime.isAfter(rangeStart) && dtaTime.isBefore(rangeEnd)) {
                k = ki;
                break;
            }
        }
        if (k < 0) {
            throw new MarkDataException("远地点时刻相对量计算异常！！！");
        }
        return deltaTa + k * tTOD;
    }

    /**
     * 计算待控量 Δā_mp
     * 式(44-46)
     */
    private static double calculateControlAmount(FUREQ13_InputDTO input, double aTOD) {
        DeployStageEnum stage = input.getPlanConfig().getDepStage();
        double deltaAoc = input.getPlanConfig().getBatPlanRaiseM();
        double deltaAmp = 0.0;
        if (DeployStageEnum.ASCENT.equals(stage)) {
            // 升轨阶段 - 式(44): Δā_mp = min(Δā_m, Δā_oc)
            deltaAmp = Math.min(input.getDeltaAm(), deltaAoc);
        } else {
            // 相位精控阶段 - 式(45)
            // 注：发散场景下 du_err 已归一化为 ~(-360°)，分母极小(a_ref≈a0)，
            // k2 自然趋近于大负数 → k≤0 → deltaAmp=0，与 MATLAB sec_4_1_14 行为一致。
            if (input.getFureq9_orbitRaiseTimeResult().isDivergenceStart()) {
                log.info("  [FUREQ13-发散] 进入k公式，du_err(归一化)={}", input.getFureq9_orbitRaiseTimeResult().getDeltaLambdaErrDeg());
            }
            double deltaLambdaErr = input.getFureq9_orbitRaiseTimeResult().getDeltaLambdaErrDeg();
            // MATLAB sec_4_1_14: du_err_rad = du_err/180*pi  (角度转弧度)
            double deltaLambdaErrRad = deltaLambdaErr / 180.0 * Math.PI;

            double tocSec = input.getPlanConfig().getBatRaiseCycD(); // 单批次升轨控制周期 (s)
            double aRef = input.getRefOrbit().getSemiMajorAxisM();

            // MATLAB: k2 = -du_err_rad/(T_oc*sqrt(mu)*(a_ref^(-1.5) - a0^(-1.5)))
            double sqrtMu = Math.sqrt(SatelliteFormationUtil.MU);
            double aRefTerm = Math.pow(aRef, -1.5);
            double aTerm = Math.pow(input.getLocalOrbit().getSemiMajorAxisM(), -1.5);
            double k = -deltaLambdaErrRad / (tocSec * sqrtMu * (aRefTerm - aTerm)) + input.getMaxRaiseFactor();
            if (k <= 0) {
                deltaAmp = 0;
            } else if (k >= 0 && k < input.getMaxRaiseFactor()) {
                deltaAmp = k * deltaAoc;
            } else {
                deltaAmp = input.getMaxRaiseFactor() * deltaAoc;
            }
        }
        // 式(46): 修正 Δā_mp = min(a_TODref + Δā_b - a_TOD, Δā_mp)
        double maxAllowable = input.getRefOrbit().getSemiMajorAxisM() + input.getPlanConfig().getTgtSmaBiasM() - aTOD;
        return Math.min(maxAllowable, deltaAmp);
    }

    /**
     * 计算指定时间范围内的地影信息
     * 使用 BAlnesMeanOrbit 轨道根数结合 Orekit DSST 传播器计算地影
     *
     * @param localOrbit         本星轨道平根
     * @param epochTime          历元时间
     * @param periodSec          轨道周期 (s)
     * @param npPrime            点火圈数
     * @param firstIgnitionOffset 首次点火偏移 (s)
     * @param maxTp              最大点火时长 (s)
     * @return 地影信息列表
     */
    private static List<EclipseCycle> calculateEclipsesForIgnitions(
            BAlnesMeanOrbit localOrbit,
            LocalDateTime epochTime,
            double periodSec,
            int npPrime,
            double firstIgnitionOffset,
            double maxTp
    ) {
        List<EclipseCycle> eclipses = new ArrayList<>();

        if (localOrbit == null) {
            log.warn("轨道参数为空，跳过地影计算");
            return eclipses;
        }

        try {
            // 计算地影计算的时间范围
            LocalDateTime startTime = plusSeconds(epochTime, firstIgnitionOffset - periodSec);
            LocalDateTime endTime = plusSeconds(epochTime, firstIgnitionOffset + npPrime * periodSec + maxTp + periodSec);

            AbsoluteDate startDate = AbsoluteDateUtil.utc8ToAbsoluteDate(startTime);
            AbsoluteDate endDate = AbsoluteDateUtil.utc8ToAbsoluteDate(endTime);

            // 使用 BAlnesMeanOrbit 轨道根数计算地影
            eclipses.addAll(calculateEclipseCyclesFromOrbit(localOrbit, startDate, endDate));
            log.info("地影计算完成 {}至{}，共检测到 {} 个地影弧段", startTime, endTime, eclipses.size());
        } catch (Exception e) {
            log.error("地影计算失败", e);
        }

        return eclipses;
    }

    /**
     * 使用 BAlnesMeanOrbit 轨道根数计算地影周期
     * 基于 Orekit DSST 传播器和 EclipseDetector
     *
     * @param orbit     轨道平根
     * @param startDate 开始时间
     * @param endDate   结束时间
     * @return 地影周期列表
     */
    public static List<EclipseCycle> calculateEclipseCyclesFromOrbit(
            BAlnesMeanOrbit orbit,
            AbsoluteDate startDate,
            AbsoluteDate endDate) {

        List<EclipseCycle> cycles = new ArrayList<>();

        try {
            // 轨道参数转换 (km -> m, deg -> rad)
            double a = orbit.getSemiMajorAxisM();
            double e = orbit.getEccentricity();
            double i = Math.toRadians(orbit.getInclination());
            double raan = Math.toRadians(orbit.getRightAscensionOfAscendingNode());
            double aop = Math.toRadians(orbit.getArgumentOfPerigee());
            double M = Math.toRadians(orbit.getMeanAnomaly());

            AbsoluteDate initialDate = AbsoluteDateUtil.utc8ToAbsoluteDate(orbit.getSatelliteAt());
            double mu = Constants.IERS2010_EARTH_MU;

            // 使用 TOD 坐标系
            Frame tod = FramesFactory.getTOD(IERSConventions.IERS_2010, true);
            AttitudeProvider attitudeProvider = new FrameAlignedProvider(tod);

            // 构造初始轨道
            Orbit initialOrbit = new org.orekit.orbits.KeplerianOrbit(
                    a, e, i, aop, raan, M,
                    PositionAngleType.MEAN,
                    tod,
                    initialDate,
                    mu
            );

            // 创建 DSST 传播器
            DormandPrince853Integrator integrator =
                    new DormandPrince853Integrator(1e-3, 1000.0, 1e-10, 1e-10);
            DSSTPropagator propagator =
                    new DSSTPropagator(integrator, PropagationType.MEAN, attitudeProvider);

            // 添加摄动力模型
            UnnormalizedSphericalHarmonicsProvider gravityProvider =
                    GravityFieldFactory.getUnnormalizedProvider(8, 8);
            propagator.addForceModel(new DSSTZonal(gravityProvider, 4, 3, 4));

            Frame itrf = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
            propagator.addForceModel(new DSSTTesseral(
                    itrf,
                    Constants.WGS84_EARTH_ANGULAR_VELOCITY,
                    gravityProvider,
                    8, 8, 4, 8, 8, 8, 4
            ));

            propagator.addForceModel(new DSSTThirdBody(CelestialBodyFactory.getSun(), mu));
            propagator.addForceModel(new DSSTThirdBody(CelestialBodyFactory.getMoon(), mu));

            // 设置初始状态
            SpacecraftState initialState = new SpacecraftState(initialOrbit);
            propagator.setInitialState(initialState, PropagationType.MEAN);

            // 定义天体参数
            CelestialBody sun = CelestialBodyFactory.getSun();

            // 定义地球形状
            OneAxisEllipsoid earth = new OneAxisEllipsoid(
                    Constants.WGS84_EARTH_EQUATORIAL_RADIUS,
                    Constants.WGS84_EARTH_FLATTENING,
                    itrf
            );

            // 设置进出影检测器（本影检测，与STK对齐）
            final EclipseCycle[] currentCycle = {new EclipseCycle()};
            EclipseDetector detector = new EclipseDetector(sun, Constants.SUN_RADIUS, earth)
                    .withMaxCheck(60)
                    .withThreshold(1e-3)
                    .withHandler(new EventHandler() {
                        @Override
                        public Action eventOccurred(SpacecraftState s, EventDetector detector, boolean increasing) {
                            if (!increasing) {
                                // 进入地影
                                currentCycle[0] = new EclipseCycle();
                                currentCycle[0].setEnterTime(AbsoluteDateUtil.toUTC8LocaldateTime(s.getDate()));
                            } else {
                                // 离开地影
                                if (currentCycle[0] != null && currentCycle[0].getEnterTime() != null) {
                                    currentCycle[0].setExitTime(AbsoluteDateUtil.toUTC8LocaldateTime(s.getDate()));
                                    currentCycle[0].setDurationSec(LocalDateTimeUtil.between(currentCycle[0].getEnterTime(), currentCycle[0].getExitTime(), ChronoUnit.SECONDS));
                                    cycles.add(currentCycle[0]);
                                }
                            }
                            return Action.CONTINUE;
                        }
                    });

            propagator.addEventDetector(detector);

            // 执行传播
            propagator.propagate(startDate, endDate);

        } catch (Exception e) {
            log.error("使用轨道根数计算地影失败", e);
        }
        return cycles;
    }

    public static void main2(String[] args) {
        OrekitUtil.init();

        BAlnesMeanOrbit basicOrbit = new BAlnesMeanOrbit();
        basicOrbit.setSemiMajorAxis(7339.8868); // km，略高于本星
        basicOrbit.setEccentricity(0.001200);
        basicOrbit.setInclination(54.9857);
        basicOrbit.setRightAscensionOfAscendingNode(131.9526);
        basicOrbit.setArgumentOfPerigee(25.1339);
        basicOrbit.setMeanAnomaly(111.1630);
        basicOrbit.calcArgOfLat();
        basicOrbit.setSatelliteAt(LocalDateTimeUtil.parse("2026-04-21 03:07:05", DatePattern.NORM_DATETIME_PATTERN));

        OrekitUtil.init();

        // 2. 时间设置 (将 BJT 减去 8 小时转为 UTC)
        AbsoluteDate initialDate = AbsoluteDateUtil.utc8ToAbsoluteDate(LocalDateTimeUtil.parse("2026-04-21 03:07:05", DatePattern.NORM_DATETIME_PATTERN));
        AbsoluteDate targetDate = AbsoluteDateUtil.utc8ToAbsoluteDate(LocalDateTimeUtil.parse("2026-04-28 03:07:05", DatePattern.NORM_DATETIME_PATTERN));

        System.out.println(JacksonUtil.toJsonString(calculateEclipseCyclesFromOrbit(basicOrbit, initialDate, targetDate)));
    }

    /**
     * 地影周期数据结构
     */
    @Data
    public static class EclipseCycle {
        private LocalDateTime enterTime;
        private LocalDateTime exitTime;
        private double durationSec;

        public void pringMsg() {
            log.info("{} ~ {} ,间隔 {}s", enterTime, exitTime, durationSec);
        }
    }


    public static boolean isBetweenExclusive(
            LocalDateTime target,
            LocalDateTime start,
            LocalDateTime end) {
        // start < target < end
        return target.isAfter(start) && target.isBefore(end);
    }

    /**
     * 计算地影规避偏置量
     * 式(50-51)
     *
     * @param ignitionStart   点火开始时刻
     * @param ignitionEnd     点火结束时刻
     * @param eclipses          地影列表信息
     * @param eclipseAllowed  地影区许用时长 (s)
     * @return 偏置量 (s)
     */
    private static double calculateEclipseOffset(
            LocalDateTime ignitionStart,
            LocalDateTime ignitionEnd,
            List<EclipseCycle> eclipses,
            double eclipseAllowed
    ) {
        log.info("计算地影规避偏置量 {} # {}", ignitionStart, ignitionEnd);
        AtomicReference<EclipseCycle> atomicReference = new AtomicReference<>();
        for (EclipseCycle eclipseCycle : eclipses) {
            if (isBetweenExclusive(ignitionEnd, eclipseCycle.getEnterTime(), eclipseCycle.getExitTime())
                    || isBetweenExclusive(ignitionStart, eclipseCycle.getEnterTime(), eclipseCycle.getExitTime())) {
                atomicReference.set(eclipseCycle);
                break;
            }
        }
        EclipseCycle eclipse = atomicReference.get();
        if (ObjectUtil.isNull(eclipse)) {
            log.error("未匹配到地影");
            return 0;
        }
        eclipse.pringMsg();
        LocalDateTime factTime2 = plusSeconds(eclipse.exitTime, -eclipseAllowed), factTime3 = plusSeconds(eclipse.enterTime, eclipseAllowed);
        log.info("式(50): 判别因子 {} # {}", factTime2, factTime3);

        // 式(50): 判别因子
        boolean fact1 = eclipse.durationSec > eclipseAllowed;
        boolean fact2 = ignitionStart.isBefore(factTime2);
        boolean fact3 = ignitionEnd.isAfter(factTime3);

        if (fact1 && fact2 && fact3) {
            // 式(51): Δt_p = Fact1 * Fact2 * Fact3 * (t_uf - Δt_pmax - t_M0)
            return ChronoUnit.SECONDS.between(ignitionStart, eclipse.exitTime) - eclipseAllowed;
        } else {
            return 0;
        }
    }

    // ==================== 工具方法 ====================

    /**
     * 将角度归一化到 [0, 360°) 范围
     */
    private static double normalizeAngle(double angleDeg) {
        double result = angleDeg % 360.0;
        if (result < 0) {
            result += 360.0;
        }
        return result;
    }

    /**
     * 在LocalDateTime上增加秒数（支持小数秒）
     */
    private static LocalDateTime plusSeconds(LocalDateTime base, double seconds) {
        if (base == null) {
            return null;
        }
        long whole = (long) seconds;
        long nanos = Math.round((seconds - whole) * 1_000_000_000L);
        return base.plusSeconds(whole).plusNanos(nanos);
    }

    /**
     * 取两个时间中较晚的
     */
    private static LocalDateTime max(LocalDateTime a, LocalDateTime b) {
        return a.isAfter(b) ? a : b;
    }

    /**
     * 取两个时间中较早的
     */
    private static LocalDateTime min(LocalDateTime a, LocalDateTime b) {
        return a.isBefore(b) ? a : b;
    }


}