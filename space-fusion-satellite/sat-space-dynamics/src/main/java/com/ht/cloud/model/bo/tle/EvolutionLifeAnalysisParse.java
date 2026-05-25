package com.ht.cloud.model.bo.tle;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.bo.satellite.FactoryParameters;
import com.ht.cloud.model.bo.satellite.InOrbit;
import com.ht.cloud.model.bo.satellite.SatelliteExpInfo;
import com.ht.cloud.model.dto.algorithmCalc.FindAlgorithmListDTO;
import com.ht.cloud.model.dto.algorithmCalc.OrbitEvolutionAnalysisDTO;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.model.entity.BTleParseResult;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmCalcTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.TriggerTimingTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBTleService;
import com.ht.cloud.service.feign.ISatTelemetryStatisticsFeignService;
import com.ht.cloud.utils.OrekitUtil;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.ht.cloud.utils.orbit.OrbitUtil;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.SpringUtil;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.hipparchus.ode.nonstiff.DormandPrince853Integrator;
import org.hipparchus.util.FastMath;
import org.orekit.bodies.CelestialBody;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.bodies.OneAxisEllipsoid;
import org.orekit.errors.OrekitException;
import org.orekit.forces.drag.DragForce;
import org.orekit.forces.drag.IsotropicDrag;
import org.orekit.forces.gravity.HolmesFeatherstoneAttractionModel;
import org.orekit.forces.gravity.ThirdBodyAttraction;
import org.orekit.forces.gravity.potential.GravityFieldFactory;
import org.orekit.forces.gravity.potential.NormalizedSphericalHarmonicsProvider;
import org.orekit.forces.gravity.potential.UnnormalizedSphericalHarmonicsProvider;
import org.orekit.forces.radiation.IsotropicRadiationSingleCoefficient;
import org.orekit.forces.radiation.SolarRadiationPressure;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.frames.Transform;
import org.orekit.models.earth.atmosphere.Atmosphere;
import org.orekit.models.earth.atmosphere.NRLMSISE00;
import org.orekit.models.earth.atmosphere.data.CssiSpaceWeatherData;
import org.orekit.orbits.CircularOrbit;
import org.orekit.orbits.KeplerianOrbit;
import org.orekit.orbits.OrbitType;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.analytical.EcksteinHechlerPropagator;
import org.orekit.propagation.analytical.tle.TLE;
import org.orekit.propagation.analytical.tle.TLEPropagator;
import org.orekit.propagation.events.AltitudeDetector;
import org.orekit.propagation.events.handlers.ContinueOnEvent;
import org.orekit.propagation.events.handlers.StopOnEvent;
import org.orekit.propagation.numerical.NumericalPropagator;
import org.orekit.time.AbsoluteDate;
import org.orekit.time.TimeScale;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;
import org.orekit.utils.TimeStampedPVCoordinates;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@NoArgsConstructor
public class EvolutionLifeAnalysisParse {

    private Long satelliteId;

    private AlgorithmCalcTypeEnum algorithmCalcType;

    public EvolutionLifeAnalysisParse(Long satelliteId, AlgorithmCalcTypeEnum algorithmCalcType) {
        this.satelliteId = satelliteId;
        this.algorithmCalcType = algorithmCalcType;
    }

    public OrbitEvolutionAnalysisDTO parse() {
        try{
            return startParse();
        }catch (Exception e){
            log.error("startParse算法计算TLE数据  ",e);
            return null;
        }
    }

    //    任务高度+预估任务高度临界启动阈值 是 一个范围，只有卫星的tle高度到了这个范围才开始算，从当前tle高度开始算到任务高度的天数 就是 任务寿命
    //    任务寿命+预估寿命临界启动阈值 是 一个范围，只有卫星的tle高度到了这个范围才开始算，从当前tle高度开始算到寿命高度的天数 就是 轨道寿命
    public OrbitEvolutionAnalysisDTO startParse() {
        if(AlgorithmCalcTypeEnum.NORMAL.equals(this.algorithmCalcType)){
            ISatTelemetryStatisticsFeignService satTelemetryStatisticsConsumerFeignService = SpringUtil.getBean(ISatTelemetryStatisticsFeignService.class);
            FindAlgorithmListDTO dto = new FindAlgorithmListDTO();
            dto.setSatelliteId(this.satelliteId);
            dto.setTriggerTimingType(TriggerTimingTypeEnum.TIMING_TLE);
            CommonResponse<List<FindAlgorithmVo>> findAlgorithmListResp = satTelemetryStatisticsConsumerFeignService.findAlgorithmList(dto);
            if(!findAlgorithmListResp.isStatus()){
                log.error("life查询算法列表失败: satelliteId"+ this.satelliteId);
                return null;
            }
            List<FindAlgorithmVo> findAlgorithmList = findAlgorithmListResp.getInfo();
            if(CollectionUtil.isEmpty(findAlgorithmList)){
                log.info("life未查询到tle轨道算法关联: satelliteId"+ this.satelliteId);
                return null;
            }
        }
        IBTleService tleService = SpringUtil.getBean(IBTleService.class);
        // 查询tle时间最新的一条
        List<BTle> tleList = tleService.lambdaQuery().eq(BTle::getSatelliteId, this.satelliteId)
                .orderByDesc(BTle::getTleTime)
                .last("limit 1")
                .list();
        if (CollectionUtil.isEmpty(tleList)) {
            log.error("未查询到卫星TLE数据");
            return null;
        }
        BTle bTle = tleList.get(0);

     /*   bTle =  new BTle("1 58919U 24024C   26103.28856468  .00076752  00000+0  74250-3 0  9990",
                "2 58919  97.3178 189.9118 0002103 239.8809 120.2243 15.66179862122696");
        bTle.setTleTime(LocalDateTime.of(2026,4,13, 14,55,31,988));
        bTle.setSatelliteId(this.satelliteId);*/

        if(Objects.isNull(bTle)){
            log.error("未查询到卫星TLE数据");
            return null;
        }
        TLE tle = new TLE(bTle.getTleLine1(), bTle.getTleLine2());
        log.info("星历时间："+ tle.getDate());
        log.info("星历时间东八区："+ AbsoluteDateUtil.toUTC8LocaldateTime(tle.getDate()));
        // 查询卫星信息
        IBSatelliteService satelliteService = SpringUtil.getBean(IBSatelliteService.class);
        BSatellite satellite = satelliteService.getById(this.satelliteId);
        if(Objects.isNull(satellite)){
            log.error("卫星ID错误");
            return null;
        }

        // 第七个
        //轨道寿命估算：数值递推至高度低于任务高度(h1)和寿命高度(h2=100km)
/*            double missionAltKm = 200.0;
            if (satellite.getOrbitHeight() != null) {
                try { missionAltKm = Double.parseDouble(satellite.getOrbitHeight().trim()); }
                catch (NumberFormatException ignored) {}
            }*/

        com.ht.cloud.model.bo.geo.TLE tleGEO = new com.ht.cloud.model.bo.geo.TLE(tle.getLine1(), tle.getLine2());
        double missionAltm = tleGEO.getOrbitalAltitudeAtTleTime();
        double missionAltKm = missionAltm / 1000;
        SatelliteExpInfo satelliteExpInfo = BSatellite.transExp(satellite.getExpInfo());
//            SatelliteExpInfo satelliteExpInfo = new SatelliteExpInfo();
        if(Objects.nonNull(satelliteExpInfo)){
            OrbitEvolutionAnalysisDTO orbitEvolutionAnalysisDTO = new OrbitEvolutionAnalysisDTO(satellite.getId(), bTle.getTleTime());
            // 将目标时间转换为UTC时间（北京时间减8小时）
            AbsoluteDate calcAbsDate = AbsoluteDateUtil.utc8ToAbsoluteDate(bTle.getTleTime());
            KeplerianOrbit orbit = computeEcksteinHechlerMeanElements(tle, calcAbsDate);
            FactoryParameters factoryParameters = satelliteExpInfo.getFactoryParameters();
            // 典型小卫星默认物理参数
            final double satelliteMass = factoryParameters.getSatelliteWeight();   // 卫星重量 kg
            final double dragArea = factoryParameters.getWindwardArea();    // m²（迎风面积）
            final double dragCoeff = factoryParameters.getDragCoefficient();    // 气阻系数 Cd
            final double srpArea = factoryParameters.getSolarPressureArea();    // m²（光压面积）
            final double srpCoeff = factoryParameters.getSolarPressureCoefficient();    // 光压系数 Cr
                /*final double satelliteMass = 235;   // 卫星重量 kg
                final double dragArea = 2.71;    // m²（迎风面积）
                final double dragCoeff = 2.1;    // 气阻系数 Cd
                final double srpArea = 3.55;    // m²（光压面积）
                final double srpCoeff = 1;    // 光压系数 Cr*/

            // 获取轨道参数
            InOrbit inOrbit = satelliteExpInfo.getInOrbit();
            double missionAltitude = inOrbit.getMissionAltitude();
            double missionAltitudeThreshold = inOrbit.getMissionAltitudeThreshold();
            double missionRange = missionAltitude + missionAltitudeThreshold;

            double lifeAltitude = inOrbit.getLifeAltitude();
            double lifeAltitudeThreshold = inOrbit.getLifeAltitudeThreshold();
            double lifeRange = lifeAltitude + lifeAltitudeThreshold;

            boolean hadCalc = false;
            if(missionAltitude != 0.0 && missionAltitudeThreshold != 0.0 && (missionAltKm < missionRange && missionAltKm > missionAltitude)){
                try {
                    Double calculateOrbitLifetime = calculateOrbitLifetime(orbit, calcAbsDate, missionAltKm, missionAltitude, satelliteMass, dragArea, dragCoeff, srpArea, srpCoeff);
                    orbitEvolutionAnalysisDTO.setOrbitLifetime(calculateOrbitLifetime);
                    hadCalc = true;
                } catch (Exception e) {
                    log.error("calculateOrbitLifetime exception", e);
                }
            }
            if(lifeAltitude != 0.0 && lifeAltitudeThreshold != 0.0 && (missionAltKm < lifeRange && missionAltKm > lifeAltitude)){
                try {
                    Double calculateOrbitLifetime = calculateOrbitLifetime(orbit, calcAbsDate, missionAltKm, lifeAltitude, satelliteMass, dragArea, dragCoeff, srpArea, srpCoeff);
                    orbitEvolutionAnalysisDTO.setMissionLifetime(calculateOrbitLifetime);
                    hadCalc = true;
                } catch (Exception e) {
                    log.error("calculateMissionLifetime exception", e);
                }
            }

                // 第八个  需要等待有可输入数据（剩余工质），算法和配置，此算法暂时不可用
                //轨道可延长寿命：剩余工质全部用于升轨后的寿命估算
                // 默认物理参数（卫星干重 kg、剩余工质 g、比冲 s）
//                double dryMassKg = satelliteMass;
//                double fuelMassG = 366.0;
//                double ispSec    = 220.0;
//                calculateExtendedOrbitLifetime(orbit, calcAbsDate, dryMassKg, fuelMassG, ispSec,
//                        missionAltKm, 100.0, orbitEvolutionAnalysisDTO, satelliteMass, dragArea, dragCoeff,srpArea, srpCoeff);
            if(AlgorithmCalcTypeEnum.NORMAL.equals(algorithmCalcType) && hadCalc) {
                VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                    ISatTelemetryStatisticsFeignService satTelemetryStatisticsConsumerFeignService = SpringUtil.getBean(ISatTelemetryStatisticsFeignService.class);
                    satTelemetryStatisticsConsumerFeignService.tleUpdateCallBack(Arrays.asList(orbitEvolutionAnalysisDTO));
                });
            }
            return orbitEvolutionAnalysisDTO;
        }

        return null;
    }


    /**
     * 轨道寿命估算（数值递推法）
     * <p>步骤一：以 TLE 初始状态为起点，构建含 J4 重力场、NRLMSISE-00 大气阻力、
     * 太阳光压、日月第三体的数值传播器，并分别添加任务高度 h1 和寿命高度 h2 的
     * AltitudeDetector 事件检测器。</p>
     * <p>步骤二：递推至事件触发或最大 50 年，记录首次降至 h1 的时刻为任务寿命 Tlife1，
     * 降至 h2 的时刻为轨道寿命 Tlife2，单位均为天（精度 3 位小数）。</p>
     *
     * @param orbit          初始平根轨道（TOD 惯性系）
     * @param startDate      递推起始时刻（UTC）
     * @param missionAltKm   任务高度 h1（km）
     * @param lifeAltKm      寿命高度 h2（km），默认 100 km
     * @param satelliteMass  // 卫星重量 kg
     * @param dragArea    // m²（迎风面积）
     * @param dragCoeff    // 气阻系数 Cd
     * @param srpArea   // m²（光压面积）
     * @param srpCoeff   // 光压系数 Cr
     */
    public static Double calculateOrbitLifetime(KeplerianOrbit orbit, AbsoluteDate startDate,
                                               double missionAltKm, double lifeAltKm,
                                       double satelliteMass,
                                       double dragArea,
                                       double dragCoeff,
                                       double srpArea,
                                       double srpCoeff) {
        try {
            // ==========================
            // 1. 地球参考模型
            // ==========================
            Frame itrfFrame = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
            OneAxisEllipsoid earth = new OneAxisEllipsoid(
                    Constants.WGS84_EARTH_EQUATORIAL_RADIUS,
                    Constants.WGS84_EARTH_FLATTENING,
                    itrfFrame
            );

            // ==========================
            // 2. 初始状态（含卫星质量）
            // ==========================
            SpacecraftState initialState = new SpacecraftState(orbit, satelliteMass);

            // ==========================
            // 3. 数值积分器与传播器
            // ==========================
            double minStep = 1.0;
            double maxStep = 1000.0;
            double scalAbsoluteTolerance = 1.0;
            double scalRelativeTolerance = 1.0e-8;
            DormandPrince853Integrator integrator =
                    new DormandPrince853Integrator(minStep, maxStep, scalAbsoluteTolerance, scalRelativeTolerance);
            NumericalPropagator propagator = new NumericalPropagator(integrator);
            propagator.setOrbitType(OrbitType.CARTESIAN);
            propagator.setInitialState(initialState);

            // ==========================
            // 4. 地球引力场（Holmes-Featherstone 8x8）
            // ==========================
            NormalizedSphericalHarmonicsProvider gravityProvider =
                    GravityFieldFactory.getNormalizedProvider(8, 8);
            propagator.addForceModel(
                    new HolmesFeatherstoneAttractionModel(earth.getBodyFrame(), gravityProvider)
            );

            // ==========================
            // 5. 大气阻力（NRLMSISE-00）
            // ==========================
            CssiSpaceWeatherData cssiData = new CssiSpaceWeatherData(
                    CssiSpaceWeatherData.DEFAULT_SUPPORTED_NAMES
            );
            Atmosphere atmosphere = new NRLMSISE00(
                    cssiData,
                    CelestialBodyFactory.getSun(),
                    earth
            );
            propagator.addForceModel(
                    new DragForce(atmosphere, new IsotropicDrag(dragArea, dragCoeff))
            );

            // ==========================
            // 6. 太阳光压（SRP）
            // ==========================
            CelestialBody sun = CelestialBodyFactory.getSun();
            IsotropicRadiationSingleCoefficient srpModel =
                    new IsotropicRadiationSingleCoefficient(srpArea, srpCoeff);
            propagator.addForceModel(
                    new SolarRadiationPressure(sun, earth, srpModel)
            );

            // ==========================
            // 7. 日月第三体引力
            // ==========================
            CelestialBody moon = CelestialBodyFactory.getMoon();
            propagator.addForceModel(new ThirdBodyAttraction(moon));
            propagator.addForceModel(new ThirdBodyAttraction(sun));

            // ==========================
            // 9. 高度事件检测器
            // ==========================
            double missionAltMeters = missionAltKm * 1000.0;
            double lifeAltMeters = lifeAltKm * 1000.0;

            // 任务高度事件：继续传播以追踪更低的寿命高度
            AltitudeDetector missionAltDetector = new AltitudeDetector(missionAltMeters, earth)
                    .withHandler(new ContinueOnEvent());
            propagator.addEventDetector(missionAltDetector);

            // 寿命高度事件：触发即停止传播
            AltitudeDetector lifeAltDetector = new AltitudeDetector(lifeAltMeters, earth)
                    .withHandler(new StopOnEvent());
            propagator.addEventDetector(lifeAltDetector);

            // ==========================
            // 10. 传播至事件触发或最大 10 年
            // ==========================
            double maxPropagationSeconds = 10.0 * 365.0 * 86400.0;
            AbsoluteDate maxEndDate = startDate.shiftedBy(maxPropagationSeconds);

            SpacecraftState finalState = propagator.propagate(startDate, maxEndDate);

            // ==========================
            // 11. 输出结果
            // ==========================
            double lifetimeSeconds = finalState.getDate().durationFrom(startDate);
            double lifetimeDays = lifetimeSeconds / 86400.0;

            /*dto.setOrbitLifetime(Double.parseDouble(String.format("%.3f", lifetimeDays)));
            // 数值递推法中，轨道寿命与任务寿命使用同一再入判定
            dto.setMissionLifetime(Double.parseDouble(String.format("%.3f", lifetimeDays)));*/
            log.info("数值递推轨道寿命估算完成，初始高度: {} km, 轨道寿命: {} 天",
                    String.format("%.1f", (orbit.getA() - Constants.WGS84_EARTH_EQUATORIAL_RADIUS) / 1000.0),
                    String.format("%.3f", lifetimeDays));
            return lifetimeDays;
        } catch (Exception e) {
            log.error("calculateOrbitLifetime 数值递推异常", e);
           throw new RuntimeException("calculateOrbitLifetime 数值递推异常", e);
        }
    }








    /**
     * 轨道可延长寿命估算
     * <p>步骤一：读取当前平根半长轴 a0，根据卫星干重 m、剩余工质 mf(g)、比冲 Isp(s)
     * 计算剩余工质可产生的总冲量 It、速度增量 dv、变轨量 Da，得到升轨后半长轴 af。</p>
     * <p>步骤二：以 af 替换原半长轴（其余轨道根数保持不变）构建新轨道，
     * 调用 calculateOrbitLifetime 进行寿命递推，得到 Tf1（延长任务寿命）和 Tf2（延长轨道寿命）。</p>
     *
     * @param orbit        当前平根轨道
     * @param startDate    递推起始时刻（UTC）
     * @param dryMassKg    卫星干重 m（kg）
     * @param fuelMassG    标定剩余可用工质质量 mf（g）
     * @param ispSec       比冲 Isp（s）
     * @param missionAltKm 任务高度 h1（km）
     * @param lifeAltKm    寿命高度 h2（km），默认 100 km
     * @param dto          结果写入目标 DTO（extMissionLifetime / extOrbitLifetime）
     */
    public static void calculateExtendedOrbitLifetime(KeplerianOrbit orbit, AbsoluteDate startDate,
                                                       double dryMassKg, double fuelMassG, double ispSec,
                                                       double missionAltKm, double lifeAltKm,
                                                       OrbitEvolutionAnalysisDTO dto,
                                                      double satelliteMass,
                                                      double dragArea,
                                                      double dragCoeff,
                                                      double srpArea,
                                                      double srpCoeff) {
        final double g0 = 9.80665; // 标准重力加速度 m/s²
        double a0m = orbit.getA();  // 当前半长轴（m）
        double mu  = orbit.getMu(); // 地球引力常数 m³/s²

        // 步骤二：核心计算
        // 剩余工质可产生的总冲量 It (N·s) = Isp * (mf/1000) * g0
        double totalImpulse = ispSec * (fuelMassG / 1000.0) * g0;
        // 剩余工质可提供的速度增量 dv (m/s) = It / m
        double dv = totalImpulse / dryMassKg;
        // 剩余工质可变轨量 Da (m) = 2 * dv * a0 / sqrt(mu/a0)
        double orbVel = Math.sqrt(mu / a0m);
        double deltaA = 2.0 * dv * a0m / orbVel;
        // 升轨后半长轴 af (m) = a0 + Da
        double af = a0m + deltaA;

        // 以 af 替换半长轴，其余根数保持不变，构建新的 KeplerianOrbit
        KeplerianOrbit raisedOrbit = new KeplerianOrbit(
                af,
                orbit.getE(),
                orbit.getI(),
                orbit.getPerigeeArgument(),
                orbit.getRightAscensionOfAscendingNode(),
                orbit.getMeanAnomaly(),
                org.orekit.orbits.PositionAngleType.MEAN,
                orbit.getFrame(),
                startDate,
                mu
        );

        // 使用临时 DTO 接收递推结果，避免覆盖第七个的 missionLifetime/orbitLifetime
       /* OrbitEvolutionAnalysisDTO tempDto = new OrbitEvolutionAnalysisDTO();
        calculateOrbitLifetime(raisedOrbit, startDate, missionAltKm, lifeAltKm, tempDto, satelliteMass, dragArea, dragCoeff, srpArea, srpCoeff);

        dto.setExtMissionLifetime(tempDto.getMissionLifetime());
        dto.setExtOrbitLifetime(tempDto.getOrbitLifetime());*/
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
}
