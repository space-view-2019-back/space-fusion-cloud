package com.ht.cloud.model.bo.tle;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.algorithmCalc.FindAlgorithmListDTO;
import com.ht.cloud.model.dto.algorithmCalc.OrbitEvolutionAnalysisDTO;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.model.entity.BTleParseResult;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmCalcTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.TriggerTimingTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import com.ht.cloud.service.IBTleService;
import com.ht.cloud.service.feign.ISatTelemetryConsumerFeignService;
import com.ht.cloud.service.feign.ISatTelemetryStatisticsFeignService;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.ht.cloud.utils.orbit.OrbitUtil;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.SpringUtil;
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
import org.orekit.propagation.PropagationType;
import org.orekit.propagation.analytical.EcksteinHechlerPropagator;
import org.orekit.propagation.analytical.tle.TLE;
import org.orekit.propagation.analytical.tle.TLEPropagator;
import org.orekit.propagation.semianalytical.dsst.DSSTPropagator;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTAtmosphericDrag;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTSolarRadiationPressure;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTTesseral;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTThirdBody;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTZonal;
import org.orekit.time.AbsoluteDate;
import org.orekit.time.TimeScale;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;
import org.orekit.utils.TimeStampedPVCoordinates;

import com.ht.cloud.utils.OrekitUtil;
import org.hipparchus.ode.events.Action;
import org.hipparchus.ode.nonstiff.DormandPrince853Integrator;
import org.orekit.bodies.OneAxisEllipsoid;
import org.orekit.forces.drag.DragForce;
import org.orekit.forces.drag.IsotropicDrag;
import org.orekit.forces.gravity.HolmesFeatherstoneAttractionModel;
import org.orekit.forces.gravity.ThirdBodyAttraction;
import org.orekit.forces.gravity.potential.NormalizedSphericalHarmonicsProvider;
import org.orekit.forces.radiation.IsotropicRadiationSingleCoefficient;
import org.orekit.forces.radiation.SolarRadiationPressure;
import org.orekit.models.earth.atmosphere.Atmosphere;
import org.orekit.models.earth.atmosphere.NRLMSISE00;
import org.orekit.models.earth.atmosphere.data.CssiSpaceWeatherData;
import org.orekit.models.earth.atmosphere.data.MarshallSolarActivityFutureEstimation;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.events.AltitudeDetector;
import org.orekit.propagation.events.handlers.ContinueOnEvent;
import org.orekit.propagation.events.handlers.StopOnEvent;
import org.orekit.propagation.numerical.NumericalPropagator;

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
public class EvolutionAnalysisParse {

    private BTle bTle;
    private BSatellite satellite;
    private LocalDateTime endTime;

    private AlgorithmCalcTypeEnum algorithmCalcType;

    public EvolutionAnalysisParse(BTle bTle, BSatellite satellite, AlgorithmCalcTypeEnum algorithmCalcType) {
        this.bTle = bTle;
        this.satellite = satellite;
        this.algorithmCalcType = algorithmCalcType;
    }
    public EvolutionAnalysisParse(BTle bTle, BSatellite satellite, AlgorithmCalcTypeEnum algorithmCalcType, LocalDateTime endTime) {
        this(bTle,satellite, algorithmCalcType);
        this.endTime = endTime;
    }
    public List<OrbitEvolutionAnalysisDTO> parse() {
        try{
            return startParse();
        }catch (Exception e){
            log.error("startParse算法计算TLE数据  ",e);
            return null;
        }
    }

    public List<OrbitEvolutionAnalysisDTO> startParse() {
        if(AlgorithmCalcTypeEnum.NORMAL.equals(this.algorithmCalcType)){
            ISatTelemetryStatisticsFeignService satTelemetryStatisticsConsumerFeignService = SpringUtil.getBean(ISatTelemetryStatisticsFeignService.class);
            FindAlgorithmListDTO dto = new FindAlgorithmListDTO();
            dto.setSatelliteId(satellite.getId());
            dto.setTriggerTimingType(TriggerTimingTypeEnum.TLE_UPDATE);
            CommonResponse<List<FindAlgorithmVo>> findAlgorithmListResp = satTelemetryStatisticsConsumerFeignService.findAlgorithmList(dto);
            if(!findAlgorithmListResp.isStatus()){
                log.error("查询算法列表失败: satelliteId"+ satellite.getId());
                return null;
            }
            List<FindAlgorithmVo> findAlgorithmList = findAlgorithmListResp.getInfo();
            if(CollectionUtil.isEmpty(findAlgorithmList)){
                log.info("未查询到tle轨道算法关联: satelliteId"+ satellite.getId());
                return null;
            }
        }

        TLE tle = new TLE (bTle.getTleLine1(), bTle.getTleLine2());
        log.info("星历时间："+ tle.getDate());
        log.info("星历时间东八区："+ AbsoluteDateUtil.toUTC8LocaldateTime(tle.getDate()));
        int tleExtHours = 1;
        LocalDateTime queryDataStartTime = null;
        LocalDateTime queryDataEndTime = null;
        if(ObjectUtil.isNull(endTime)){
            //如果没有设置时间，使用TLE时间
            endTime =bTle.getTleTime();
            queryDataEndTime = bTle.getTleTime();
            queryDataStartTime = queryDataEndTime.minusDays(30);
        }else {
            tleExtHours = (int)LocalDateTimeUtil.between(bTle.getTleTime(), endTime, ChronoUnit.HOURS);
            queryDataEndTime = endTime;
            queryDataStartTime = bTle.getTleTime().minusDays(30);
        }
        IBTleService tleService = SpringUtil.getBean(IBTleService.class);
        List<BTle> tleList = tleService.lambdaQuery().eq(BTle::getSatelliteId, satellite.getId())
                .le(BTle::getTleTime, queryDataEndTime)
                .ge(BTle::getTleTime, queryDataStartTime)
                .orderByAsc(BTle::getTleTime).list();
        if(CollectionUtil.isNotEmpty(tleList)) {
            tleList = tleList.stream()
                    .collect(Collectors.toMap(
                            BTle::getTleTime,
                            Function.identity(),
                            (oldVal, newVal) -> newVal // 同一tleTime保留后者（可按需求改）
                    ))
                    .values()
                    .stream()
                    .sorted(Comparator.comparing(BTle::getTleTime))
                    .collect(Collectors.toList());
        }
        // 两两计算轨道数据,看看所有数据中后一个轨道是否大于前一个
        List<LocalDateTime> orbitChangeTimeList = new ArrayList<>();
        Map<LocalDateTime, BTle> tleMap = new HashMap<>();
        if(CollectionUtil.isNotEmpty(tleList)) {
            for (int i = 0; i < tleList.size() - 1; i++) {
                BTle tle1 = tleList.get(i);
                com.ht.cloud.model.bo.geo.TLE geoTle1 = new com.ht.cloud.model.bo.geo.TLE(tle1.getTleLine1(), tle1.getTleLine2());
                double orbitalAltitudeAtTleTime1 = geoTle1.getOrbitalAltitudeAtTleTime();
                BTle tle2 = tleList.get(i + 1);
                com.ht.cloud.model.bo.geo.TLE geoTle2 = new com.ht.cloud.model.bo.geo.TLE(tle2.getTleLine1(), tle2.getTleLine2());
                double orbitalAltitudeAtTleTime2 = geoTle2.getOrbitalAltitudeAtTleTime();
                if (orbitalAltitudeAtTleTime2 > orbitalAltitudeAtTleTime1) {
                    orbitChangeTimeList.add(tle2.getTleTime());
                }
            }
            tleMap.putAll(tleList.stream().collect(Collectors.toMap(BTle::getTleTime, v -> v)));
        }
        log.info("{} 数据清除 {}",satellite.getCnName(), endTime);
        List<OrbitEvolutionAnalysisDTO> dtoList = new ArrayList<>();
        //获取外推时长限制，每小时生成一次报告
        for (int hourIdx = 0; hourIdx < tleExtHours; hourIdx++) {

            LocalDateTime calcTime = bTle.getTleTime().plusHours(hourIdx);

            // 将目标时间转换为UTC时间（北京时间减8小时）
            AbsoluteDate calcAbsDate = AbsoluteDateUtil.utc8ToAbsoluteDate(calcTime);
            KeplerianOrbit orbit = computeEcksteinHechlerMeanElements(tle, calcAbsDate);

            //1)计算轨道角速度
            double a = orbit.getA() / 1000.0; // m → km
            double n0 = Math.sqrt(OrbitUtil.EARTH_MU_KM / Math.pow(a, 3)); // 单位：rad/s

            // 第一个
            //2)计算轨道周期
            double T0 = OrbitUtil.PI2 / n0; // 单位：秒

            OrbitEvolutionAnalysisDTO orbitEvolutionAnalysisDTO = new OrbitEvolutionAnalysisDTO(satellite.getId(), calcTime);
            orbitEvolutionAnalysisDTO.setOrbitPeriod(
                    Double.parseDouble(String.format("%.3f", T0))
            );

            // 第二个 轨道半长轴衰减率 (计算【当前衰减率】)
            boolean isChangeOrbitSmaDecayRateCalc = false;
            LocalDateTime calcTimePrev30Days = calcTime.minusDays(30);

            if (CollectionUtil.isNotEmpty(orbitChangeTimeList)) {
                // 性能优化：直接过滤并取最大值，避免两次 Stream 遍历
                Optional<LocalDateTime> latestChangeTimeOpt = orbitChangeTimeList.stream()
                        .filter(v -> !v.isBefore(calcTimePrev30Days) && !v.isAfter(calcTime))
                        .max(Comparator.naturalOrder());

                if (latestChangeTimeOpt.isPresent()) {
                    LocalDateTime orbitChangeTime = latestChangeTimeOpt.get();
                    if (!orbitChangeTime.equals(calcTime)) {
                        // 计算间隔时间 dt (天)
                        Duration duration = Duration.between(orbitChangeTime, calcTime); // 过去到现在的Duration
                        double days = duration.toMillis() / (24.0 * 60 * 60 * 1000);

                        // 注意：这里 dt 不需要取绝对值，保证是正的时间跨度
                        if (days > 0) {
                            BTle bTleChangeOrbit = tleMap.get(orbitChangeTime);
                            TLE tleChangeOrbit = new TLE(bTleChangeOrbit.getTleLine1(), bTleChangeOrbit.getTleLine2());
                            KeplerianOrbit orbitChangeTimeKeplerianOrbit = computeEcksteinHechlerMeanElements(tleChangeOrbit, AbsoluteDateUtil.utc8ToAbsoluteDate(bTleChangeOrbit.getTleTime()));

                            double aIChaneTime = orbitChangeTimeKeplerianOrbit.getA() / 1000.0; // 过去的半长轴 a_{i-t}

                            // 【修正符号】：(当前a - 过去a) / dt * 1000
                            double dotA = (a - aIChaneTime) / days * 1000.0;
                            orbitEvolutionAnalysisDTO.setSmaDecayRate(
                                    Double.parseDouble(String.format("%.3f", dotA))
                            );
                            isChangeOrbitSmaDecayRateCalc = true;
                        }
                    }
                }
            }
            // IF 30天之内无轨控
            if(!isChangeOrbitSmaDecayRateCalc) {
                //轨道半长轴衰减率 dot_a = (a_i - a_{i-1}) / dt * 1000  单位：m/天
                KeplerianOrbit next30DayOrbit = computeEcksteinHechlerMeanElements(tle, AbsoluteDateUtil.utc8ToAbsoluteDate(calcTime.plusDays(30)));
                double aINext30Day = next30DayOrbit.getA() / 1000.0; // m → km
                double dt = 30.0; // 间隔时长：天
                double dotA = (aINext30Day - a) / dt * 1000.0; // km/天 → m/天
                orbitEvolutionAnalysisDTO.setSmaDecayRate(
                        Double.parseDouble(String.format("%.3f", dotA))
                );
            }

            // 第三个
            //轨道纬度幅角角速率
            // 1. 计算交点周期 T_Omega (单位：秒)
            // 公式：T_Omega = T * (1 + 1.5 * J2 * (Re/a)^2 * (1 - 4 * (cos(inc))^2))
            double cosInc = Math.cos(orbit.getI()); // orbit.getI() 已经是弧度
            double term1 = 1.5 * OrbitUtil.J2_EVO_USE * Math.pow(OrbitUtil.RE / a, 2);
            double term2 = 1.0 - 4.0 * cosInc * cosInc;
            double tOmega = T0 * (1.0 + term1 * term2);

            // 2. 计算纬度幅角角速率 omega (单位：度/天)
            // 公式：omega = 86400 / T_Omega * 360
            double omega = (86400.0 / tOmega) * 360.0;
            orbitEvolutionAnalysisDTO.setArgLatRate(
                    Double.parseDouble(String.format("%.3f", omega))
            );

            // 第四个
            //轨道面进动速率
            // dot_Omega = -1.5 * J2 * sqrt(mu) * Re^2 / a^(3.5) * cos(inc) / (1 - e^2)  单位：弧度/秒
            double dotOmega = -1.5 * OrbitUtil.J2_EVO_USE * Math.sqrt(OrbitUtil.EARTH_MU_KM) * Math.pow(OrbitUtil.RE, 2) / Math.pow(a, 3.5)
                    * cosInc / (1.0 - Math.pow(orbit.getE(), 2));
            // 弧度/秒 → 度/天
            orbitEvolutionAnalysisDTO.setPrecessionRate(
                    Double.parseDouble(String.format("%.6f", Math.toDegrees(dotOmega) * 86400.0))
            );

            // 第五个
            //轨道降交点地方时漂移率
            // 步骤一：获取降交点地方时 LT、平根数中的半长轴 a 和轨道倾角 inc
            // 步骤二：按公式计算 dinc → Inc → dH → dot_LT（秒/天），保留3位小数
            double dotLt = calculateLtdnDriftRate(orbit, calcAbsDate);
            orbitEvolutionAnalysisDTO.setDnLtDriftRate(
                    Double.parseDouble(String.format("%.3f", dotLt))
            );

            // 第六个
            //轨道光照分析（30天地影仿真）
            calculateOrbitIllumination(tle, calcAbsDate, T0, orbitEvolutionAnalysisDTO);

            // 第七个
            //轨道寿命估算：数值递推至高度低于任务高度(h1)和寿命高度(h2=100km)
/*            double missionAltKm = 200.0;
            if (satellite.getOrbitHeight() != null) {
                try { missionAltKm = Double.parseDouble(satellite.getOrbitHeight().trim()); }
                catch (NumberFormatException ignored) {}
            }*/

           /* com.ht.cloud.model.bo.geo.TLE tleGEO = new com.ht.cloud.model.bo.geo.TLE(tle.getLine1(), tle.getLine2());
            double missionAltKm = tleGEO.getOrbitalAltitudeAtTleTime();
//            SatelliteExpInfo satelliteExpInfo = BSatellite.transExp(satellite.getExpInfo());
            SatelliteExpInfo satelliteExpInfo = new SatelliteExpInfo();
            if(Objects.nonNull(satelliteExpInfo)){
                if(hourIdx == 0) {  // 同一个tle只计算一次
                    FactoryParameters factoryParameters = satelliteExpInfo.getFactoryParameters();
                    // 典型小卫星默认物理参数
//                    final double satelliteMass = factoryParameters.getSatelliteWeight();   // 卫星重量 kg
//                    final double dragArea = factoryParameters.getWindwardArea();    // m²（迎风面积）
//                    final double dragCoeff = factoryParameters.getDragCoefficient();    // 气阻系数 Cd
//                    final double srpArea = factoryParameters.getSolarPressureArea();    // m²（光压面积）
//                    final double srpCoeff = factoryParameters.getSolarPressureCoefficient();    // 光压系数 Cr
                    final double satelliteMass = 235;   // 卫星重量 kg
                    final double dragArea = 2.71;    // m²（迎风面积）
                    final double dragCoeff = 2.1;    // 气阻系数 Cd
                    final double srpArea = 3.55;    // m²（光压面积）
                    final double srpCoeff = 1;    // 光压系数 Cr
                    try {
//                        calculateOrbitLifetimeDSST2(orbit, calcAbsDate, missionAltKm, 100.0, orbitEvolutionAnalysisDTO, satelliteMass, dragArea, dragCoeff, srpArea, srpCoeff);
//                        calculateOrbitLifetimeKingHele(orbit, calcAbsDate, missionAltKm, 100.0, orbitEvolutionAnalysisDTO, satelliteMass, dragArea, dragCoeff);
                        calculateOrbitLifetime(orbit, calcAbsDate, missionAltKm, 100.0, orbitEvolutionAnalysisDTO, satelliteMass, dragArea, dragCoeff, srpArea, srpCoeff);
                    } catch (Exception e) {
                       log.error("calculateOrbitLifetimeDSST2 exception", e);
                    }
//                calculateOrbitLifetimeDSST(orbit, calcAbsDate, missionAltKm, 100.0, orbitEvolutionAnalysisDTO, satelliteMass, dragArea, dragCoeff,srpArea, srpCoeff);

                    // 第八个  需要等待weili算法和配置，此算法暂时不可用
                    //轨道可延长寿命：剩余工质全部用于升轨后的寿命估算
                    // 默认物理参数（卫星干重 kg、剩余工质 g、比冲 s）
//                double dryMassKg = satelliteMass;
//                double fuelMassG = 366.0;
//                double ispSec    = 220.0;
//                calculateExtendedOrbitLifetime(orbit, calcAbsDate, dryMassKg, fuelMassG, ispSec,
//                        missionAltKm, 100.0, orbitEvolutionAnalysisDTO, satelliteMass, dragArea, dragCoeff,srpArea, srpCoeff);
                } else {
                    OrbitEvolutionAnalysisDTO orbitEvolutionAnalysisDTOZero = dtoList.get(0);
                    orbitEvolutionAnalysisDTO.setOrbitLifetime(orbitEvolutionAnalysisDTOZero.getOrbitLifetime());
                    orbitEvolutionAnalysisDTO.setMissionLifetime(orbitEvolutionAnalysisDTOZero.getMissionLifetime());
                    orbitEvolutionAnalysisDTO.setExtMissionLifetime(orbitEvolutionAnalysisDTOZero.getExtMissionLifetime());
                    orbitEvolutionAnalysisDTO.setExtOrbitLifetime(orbitEvolutionAnalysisDTOZero.getExtOrbitLifetime());
                }
            }*/

            if(AlgorithmCalcTypeEnum.NORMAL.equals(algorithmCalcType)) {
                VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                    ISatTelemetryStatisticsFeignService satTelemetryStatisticsConsumerFeignService = SpringUtil.getBean(ISatTelemetryStatisticsFeignService.class);
                    satTelemetryStatisticsConsumerFeignService.tleUpdateCallBack(Arrays.asList(orbitEvolutionAnalysisDTO));
                });
            }

            // 计算外推时长并更新轨道参数
//            double extrapolationHours  =  targetDate.durationFrom(tle.getDate()) / 3600.0;;
//            log.info("{}开始计算外推时长{},差值{}",satellite.getCnName(),calcTime,extrapolationHours);
            dtoList.add(orbitEvolutionAnalysisDTO);
        }
        return dtoList;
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
     * @param dto            结果写入目标 DTO
     * @param satelliteMass  // 卫星重量 kg
     * @param dragArea    // m²（迎风面积）
     * @param dragCoeff    // 气阻系数 Cd
     * @param srpArea   // m²（光压面积）
     * @param srpCoeff   // 光压系数 Cr
     */
    public static void calculateOrbitLifetime(KeplerianOrbit orbit, AbsoluteDate startDate,
                                               double missionAltKm, double lifeAltKm,
                                               OrbitEvolutionAnalysisDTO dto,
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

            dto.setOrbitLifetime(Double.parseDouble(String.format("%.3f", lifetimeDays)));
            // 数值递推法中，轨道寿命与任务寿命使用同一再入判定
            dto.setMissionLifetime(Double.parseDouble(String.format("%.3f", lifetimeDays)));

            log.info("数值递推轨道寿命估算完成，初始高度: {} km, 轨道寿命: {} 天",
                    String.format("%.1f", (orbit.getA() - Constants.WGS84_EARTH_EQUATORIAL_RADIUS) / 1000.0),
                    String.format("%.3f", lifetimeDays));

        } catch (Exception e) {
            log.error("calculateOrbitLifetime 数值递推异常", e);
            dto.setOrbitLifetime(null);
            dto.setMissionLifetime(null);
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
        OrbitEvolutionAnalysisDTO tempDto = new OrbitEvolutionAnalysisDTO();
        calculateOrbitLifetime(raisedOrbit, startDate, missionAltKm, lifeAltKm, tempDto, satelliteMass, dragArea, dragCoeff, srpArea, srpCoeff);

        dto.setExtMissionLifetime(tempDto.getMissionLifetime());
        dto.setExtOrbitLifetime(tempDto.getOrbitLifetime());
    }

    /**
     * 轨道光照分析（30天地影仿真）
     * <p>步骤一：调用 OrekitUtil 递推 30 天内所有地影进出事件（st_i / et_i）</p>
     * <p>步骤二：统计地影时长 di = et_i - st_i（分钟），计算 max/min/avg；
     * 筛选光照时长 light_i = st_{i+1} - et_i 中大于轨道周期 T 的连续光照段 clight_i，
     * 取最大值 max_light（天）</p>
     *
     * @param tle      TLE 卫星根数
     * @param startDate 仿真起始时刻（UTC）
     * @param orbitPeriodSec 轨道周期 T（单位：秒）
     * @param dto      结果写入目标 DTO
     */
    public static void calculateOrbitIllumination(TLE tle, AbsoluteDate startDate,
                                                   double orbitPeriodSec,
                                                   OrbitEvolutionAnalysisDTO dto) {
        AbsoluteDate endDate = startDate.shiftedBy(30.0 * 86400.0);
        List<OrekitUtil.EclipseCycle> eclipseCycles =
                OrekitUtil.calculateSatelliteEclipseCycles(tle, startDate, endDate);

        if (eclipseCycles.isEmpty()) {
            // 30天内无地影事件，卫星处于连续光照
            dto.setContSunlight(30.00);
            dto.setMaxSunlight(30.00);
            return;
        }

        // 地影时长列表 di（分钟）
        List<Double> diList = new ArrayList<>(eclipseCycles.size());
        for (OrekitUtil.EclipseCycle cycle : eclipseCycles) {
            double di = cycle.exitShadow.durationFrom(cycle.enterShadow) / 60.0;
            diList.add(di);
        }
        double maxDi = diList.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
        double minDi = diList.stream().mapToDouble(Double::doubleValue).min().orElse(0.0);
        double avgDi = diList.stream().mapToDouble(Double::doubleValue).sum() / diList.size();
        dto.setEclipseDuration(Double.parseDouble(String.format("%.2f", avgDi)));
        dto.setMaxEclipse(Double.parseDouble(String.format("%.2f", maxDi)));
        dto.setMinEclipse(Double.parseDouble(String.format("%.2f", minDi)));
        dto.setAvgEclipse(Double.parseDouble(String.format("%.2f", avgDi)));

        // 光照时长 light_i = st_{i+1} - et_i（天）；筛选 light_i > T 的连续光照段
        double orbitPeriodDays = orbitPeriodSec / 86400.0;
        List<Double> clightList = new ArrayList<>();
        for (int i = 0; i < eclipseCycles.size() - 1; i++) {
            double lightI = eclipseCycles.get(i + 1).enterShadow
                    .durationFrom(eclipseCycles.get(i).exitShadow) / 86400.0;
            if (lightI > orbitPeriodDays) {
                clightList.add(lightI);
            }
        }
        if (!clightList.isEmpty()) {
            double maxLight = clightList.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
            dto.setContSunlight(Double.parseDouble(String.format("%.2f", maxLight)));
            dto.setMaxSunlight(Double.parseDouble(String.format("%.2f", maxLight)));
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

        double j2 = OrbitUtil.J2_EVO_USE;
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




    /**
     * 轨道寿命估算（King-Hele 解析衰减）
     *
     * @param orbit          初始平根轨道（Orekit KeplerianOrbit）
     * @param startDate      递推起始时刻
     * @param missionAltKm   任务高度 h1 (km)
     * @param lifeAltKm      寿命高度 h2 (km)
     * @param dto            结果写入对象
     * @param satelliteMass  卫星质量 (kg)
     * @param dragArea       迎风面积 (m²)
     * @param dragCoeff      气阻系数 Cd
     */
    public static void calculateOrbitLifetimeKingHele(KeplerianOrbit orbit, AbsoluteDate startDate,
                                                      double missionAltKm, double lifeAltKm,
                                                      OrbitEvolutionAnalysisDTO dto,
                                                      double satelliteMass,
                                                      double dragArea,
                                                      double dragCoeff) {

        // ==========================================
        // 0. 常量与初始参数转换
        // ==========================================
        final double RE_METERS = OrbitUtil.RE * 1000.0; // 地球半径转换为米
        final double MU = OrbitUtil.EARTH_MU;           // 地球引力常数 (m³/s²)
        final double PI2 = OrbitUtil.PI2;               // 2 * PI

        double a = orbit.getA(); // 半长轴 (m)
        double e = orbit.getE(); // 离心率

        double initialAltKm = (a - RE_METERS) / 1000.0;

        // 根据初始高度设定最大仿真年限，避免死循环
        double maxYears = (initialAltKm <= 400.0) ? 2.0 : (initialAltKm <= 600.0 ? 15.0 : 25.0);
        double maxSeconds = maxYears * 365.25 * 86400.0;

        // 弹道系数 B = Cd * A / m (m²/kg)
        double ballisticCoeff = dragCoeff * dragArea / satelliteMass;

        double elapsedSeconds = 0.0;
        Double missionLifetimeDays = null;
        Double orbitLifetimeDays = null;

        // 初始状态检查：如果当前已经低于任务高度
        if (initialAltKm <= missionAltKm) {
            missionLifetimeDays = 0.0;
        }

        long startTimeMillis = System.currentTimeMillis();

        // ==========================================
        // 1. King-Hele 解析递推循环
        // ==========================================
        while (elapsedSeconds < maxSeconds) {
            // 当前轨道特征高度
            double hPerigeeKm = (a * (1.0 - e) - RE_METERS) / 1000.0;
            double hMeanKm = (a - RE_METERS) / 1000.0;

            // 检查是否达到任务高度
            if (missionLifetimeDays == null && hMeanKm <= missionAltKm) {
                missionLifetimeDays = elapsedSeconds / 86400.0;
            }

            // 检查是否达到寿命高度（或坠入稠密大气层 100km）
            if (hMeanKm <= lifeAltKm || hPerigeeKm <= 100.0) {
                orbitLifetimeDays = elapsedSeconds / 86400.0;
                break;
            }

            // 获取当前高度的大气参数（引用 OrbitUtil 中的 ATMO_TABLE）
            double rho = getAtmosphericDensity(hPerigeeKm, OrbitUtil.ATMO_TABLE);
            double hScaleM = getScaleHeight(hPerigeeKm, OrbitUtil.ATMO_TABLE) * 1000.0;

            // 计算轨道周期 T = 2π * sqrt(a³/μ)
            double T = PI2 * Math.sqrt(Math.pow(a, 3) / MU);

            // 计算 z = ae / H
            double z = Math.max(a * e / hScaleM, 1e-9);
            double i0 = besselI0(z);
            double i1 = besselI1(z);
            double expZ = Math.exp(-z);

            // King-Hele 公式更新量（每圈的变化）
            // Δa = -2π * B * a² * ρ * exp(-z) * I₀(z)
            double deltaA = -PI2 * ballisticCoeff * a * a * rho * expZ * i0;
            // Δe = -2π * B * a * ρ * exp(-z) * I₁(z)
            double deltaE = -PI2 * ballisticCoeff * a * rho * expZ * i1;

            // 自适应步长策略：限制单步半长轴变化不超过 0.1%，且单步不超过 500 圈
            if (Math.abs(deltaA) < 1e-20) {
                // 衰减极其微弱（通常在高轨道），跳出循环
                break;
            }
            int revsByA = (int) (a * 0.001 / Math.abs(deltaA));
            int revsPerStep = Math.max(1, Math.min(500, revsByA));

            // 更新状态
            a += deltaA * revsPerStep;
            e += deltaE * revsPerStep;
            if (e < 0) e = 1e-6; // 保证离心率非负

            elapsedSeconds += T * revsPerStep;

            // 安全边界检查
            if (a < RE_METERS + 80000.0) {
                orbitLifetimeDays = elapsedSeconds / 86400.0;
                break;
            }
        }

        long costTime = System.currentTimeMillis() - startTimeMillis;
        log.info("King-Hele 寿命估算完成，耗时: {} ms, 初始高度: {} km, 轨道寿命: {} 天",
                costTime, String.format("%.1f", initialAltKm), orbitLifetimeDays);

        // ==========================================
        // 2. 结果写入 DTO
        // ==========================================
        dto.setMissionLifetime(missionLifetimeDays);
        dto.setOrbitLifetime(orbitLifetimeDays);
    }

    /**
     * 辅助方法：基于 OrbitUtil.ATMO_TABLE 计算大气密度
     */
    private static double getAtmosphericDensity(double altKm, double[][] atmoTable) {
        int idx = 0;
        if (altKm <= atmoTable[0][0]) return atmoTable[0][1];
        for (int i = atmoTable.length - 1; i >= 0; i--) {
            if (altKm >= atmoTable[i][0]) {
                idx = i;
                break;
            }
        }
        double hBase = atmoTable[idx][0];
        double rhoBase = atmoTable[idx][1];
        double H = atmoTable[idx][2];
        return rhoBase * Math.exp(-(altKm - hBase) / H);
    }

    /**
     * 辅助方法：基于 OrbitUtil.ATMO_TABLE 获取标高 H
     */
    private static double getScaleHeight(double altKm, double[][] atmoTable) {
        if (altKm <= atmoTable[0][0]) return atmoTable[0][2];
        for (int i = atmoTable.length - 1; i >= 0; i--) {
            if (altKm >= atmoTable[i][0]) {
                return atmoTable[i][2];
            }
        }
        return atmoTable[atmoTable.length - 1][2];
    }

    /**
     * 零阶修正贝塞尔函数 I₀(x) 的多项式近似
     */
    private static double besselI0(double x) {
        double ax = Math.abs(x);
        if (ax < 3.75) {
            double t = x / 3.75;
            double t2 = t * t;
            return 1.0 + t2 * (3.5156229 + t2 * (3.0899424 + t2 * (1.2067492
                    + t2 * (0.2659732 + t2 * (0.0360768 + t2 * 0.0045813)))));
        } else {
            double t = 3.75 / ax;
            return (Math.exp(ax) / Math.sqrt(ax)) * (0.39894228 + t * (0.01328592
                    + t * (0.00225319 + t * (-0.00157565 + t * (0.00916281
                    + t * (-0.02057706 + t * (0.02635537 + t * (-0.01647633
                    + t * 0.00392377))))))));
        }
    }

    /**
     * 一阶修正贝塞尔函数 I₁(x) 的多项式近似
     */
    private static double besselI1(double x) {
        double ax = Math.abs(x);
        if (ax < 3.75) {
            double t = x / 3.75;
            double t2 = t * t;
            return ax * (0.5 + t2 * (0.87890594 + t2 * (0.51498869 + t2 * (0.15084934
                    + t2 * (0.02658733 + t2 * (0.00301532 + t2 * 0.00032411))))));
        } else {
            double t = 3.75 / ax;
            return (Math.exp(ax) / Math.sqrt(ax)) * (0.39894228 + t * (-0.03988024
                    + t * (-0.00362018 + t * (0.00163801 + t * (-0.01031555
                    + t * (0.02282967 + t * (-0.02895312 + t * (0.01787654
                    + t * -0.00420059))))))));
        }
    }



}
