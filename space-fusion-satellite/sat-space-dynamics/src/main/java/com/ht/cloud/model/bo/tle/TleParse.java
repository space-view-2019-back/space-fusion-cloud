package com.ht.cloud.model.bo.tle;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.google.common.util.concurrent.AtomicDouble;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.model.bo.DingTalkMessage;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BSatelliteDegConfig;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.model.entity.BTleParseResult;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.ht.cloud.service.IBSatelliteDegConfigService;
import com.ht.cloud.service.IBTleParseResultService;

import com.ht.cloud.utils.OrekitUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.ht.cloud.utils.orbit.OrbitUtil;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.utils.SpringUtil;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hipparchus.ode.nonstiff.DormandPrince853Integrator;
import org.hipparchus.util.FastMath;
import org.orekit.errors.OrekitException;
import org.orekit.forces.gravity.HolmesFeatherstoneAttractionModel;
import org.orekit.forces.gravity.potential.GravityFieldFactory;
import org.orekit.forces.gravity.potential.UnnormalizedSphericalHarmonicsProvider;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.frames.Transform;
import org.orekit.orbits.CircularOrbit;
import org.orekit.orbits.KeplerianOrbit;
import org.orekit.orbits.OrbitType;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.analytical.EcksteinHechlerPropagator;
import org.orekit.propagation.analytical.tle.TLE;
import org.orekit.propagation.analytical.tle.TLEPropagator;
import org.orekit.propagation.events.EventsLogger;
import org.orekit.propagation.events.NodeDetector;
import org.orekit.propagation.events.handlers.ContinueOnEvent;
import org.orekit.propagation.numerical.NumericalPropagator;
import org.orekit.time.AbsoluteDate;
import org.orekit.time.TimeScale;
import org.orekit.time.TimeScalesFactory;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;
import org.orekit.utils.TimeStampedPVCoordinates;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@NoArgsConstructor
public class TleParse {

    private BTle bTle;
    private BSatellite satellite;
    private LocalDateTime startTime;


    public TleParse(BTle bTle, BSatellite satellite) {
        this.bTle = bTle;
        this.satellite = satellite;

    }
    public TleParse(BTle bTle, BSatellite satellite, LocalDateTime startTime) {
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
        if(ObjectUtil.isNull(startTime)){
            //如果没有设置时间，统一往后推一个小时
            startTime = LocalDateTimeUtil.parse(LocalDateTimeUtil.format(bTle.getTleTime(),"yyyy-MM-dd HH"),"yyyy-MM-dd HH").plusHours(1);
        }
        IBSatelliteDegConfigService satelliteDegConfigService = SpringUtil.getBean(IBSatelliteDegConfigService.class);
        IBTleParseResultService tleParseResultService = SpringUtil.getBean(IBTleParseResultService.class);
        //清除掉TLE之后的解析数据，保留最新的TLE解析数据
        tleParseResultService.lambdaUpdate().eq(BTleParseResult::getSatelliteId,satellite.getId()).ge(BTleParseResult::getEpochTime,startTime).remove();
        log.info("{} 数据清除 {}",satellite.getCnName(),startTime);
        //获取外推时长限制，每小时生成一次报告
        //##########
//        int tleExtHours = Integer.parseInt(SpringUtil.getBean(IDEnumerateService.class).getValue("TLE_EXT_HOURS"));
        int tleExtHours =24*7;
        //找到基础配置
        List<BSatelliteDegConfig> satelliteDegConfigs = satelliteDegConfigService.getEnableCfgList();
        Map<Long,BSatelliteDegConfig> satelliteDegConfigServiceMap = satelliteDegConfigs.stream().collect(Collectors.toMap(BSatelliteDegConfig::getSatelliteId, Function.identity()));

        BSatelliteDegConfig satelliteDegConfig = satelliteDegConfigServiceMap.get(satellite.getId());

        List<BTleParseResult> virtualTleParseResultList = new ArrayList<>();
        List<BTleParseResult> tleParseResultList = new ArrayList<>();

        // 当前高度
        Double currentOrbitHeight = null;
        // 当前降交地方时
        String currentDnTime = null;

        for (int hourIdx = 0; hourIdx < tleExtHours; hourIdx++) {
            BTleParseResult  tleParseResult = new BTleParseResult(satellite.getId(), bTle);
            LocalDateTime calcTime = startTime.plusHours(hourIdx);

            tleParseResult.setEpochTime(calcTime);
            // 将目标时间转换为UTC时间（北京时间减8小时）
            AbsoluteDate targetDate = AbsoluteDateUtil.utc8ToAbsoluteDate(calcTime);
            // 计算外推时长并更新轨道参数
            double extrapolationHours  =  targetDate.durationFrom(tle.getDate()) / 3600.0;;
            log.info("{}开始计算外推时长{},差值{}",satellite.getCnName(),calcTime,extrapolationHours);
            tleParseResult.setExtHours(extrapolationHours);
            try{
                calcOrbitParams(tleParseResult,tle,targetDate);

                // 第一条数据为当前数据，用于报警
                if(hourIdx == 0){
                    currentOrbitHeight = tleParseResult.getSemiMajorAxis() - OrbitUtil.RE;
                    currentDnTime = tleParseResult.getLocalTimeDn();
                }
                // 最后一条数据，用于最后报警
                if(hourIdx + 1 == tleExtHours) {
                    // 报警校验
                    alertValidMakeAsync(tleParseResult, satelliteDegConfig, tle, startTime, calcTime, currentOrbitHeight, currentDnTime);
                }
            }catch (Exception e){
                log.error("更新卫星 {} 的轨道参数时发生错误:", satellite.getCnName(), e);
                continue;
            }
            tleParseResultList.add(tleParseResult);

            if(ObjectUtil.isNotNull(satelliteDegConfig.getRefSatelliteId())){
                boolean isBasicSat = satellite.getId().equals(satelliteDegConfig.getRefSatelliteId());
                //计算构型参数
                tleParseResult.setRefDegConfigId(satelliteDegConfig.getId());
                List<Long> satelliteDegCfgs =  satelliteDegConfigs.stream()
                        .filter(item->satelliteDegConfig.getRefSatelliteId().equals(item.getRefSatelliteId())
                            && !item.getId().equals(satelliteDegConfig.getId() )
                            && !item.getSatelliteId().equals(item.getVirtualRefSatelliteId() )
                        ) .map(BSatelliteDegConfig::getSatelliteId).toList();

                List<BTleParseResult> refTleParseResult = tleParseResultService.lambdaQuery()
                        .in(BTleParseResult::getSatelliteId,satelliteDegCfgs)
                        .eq(BTleParseResult::getEpochTime,calcTime).list();
                if(CollectionUtil.isNotEmpty(refTleParseResult)){
                    virtualTleParseResultList.addAll(refTleParseResult);
                }
                //如果被认为基准星，更新关联的其他解析，判断构型
                if(isBasicSat){
                    refTleParseResult.forEach(itemResult->{
                        BSatelliteDegConfig itemCfg =  satelliteDegConfigServiceMap.get(itemResult.getSatelliteId());
                        //求与基准星相位差
                        itemResult.calcRelativePhase(tleParseResult,itemCfg);
                        //求与基准星RAAN差
                        itemResult.calRelativeRAAN(tleParseResult,itemCfg);
                        itemResult.calcOutOfBounds(itemCfg);
                        virtualTleParseResultList.add(itemResult );
                    });
                }else {
                    //找同一时刻基准星的解析结果
                    BTleParseResult refResult =  tleParseResultService.lambdaQuery()
                            .eq(BTleParseResult::getSatelliteId,satelliteDegConfig.getRefSatelliteId())
                            .eq(BTleParseResult::getEpochTime,calcTime).one();

                    if(ObjectUtil.isNull(refResult)){
                        log.error("基准星{}#{}未更新TLE", satellite.getCnName(),calcTime);
                        continue;
                    }
                    //求与基准星相位差
                    tleParseResult.calcRelativePhase(refResult,satelliteDegConfig);
                    //求与基准星RAAN差
                    tleParseResult.calRelativeRAAN(refResult,satelliteDegConfig);
                }
                AtomicDouble avgDeg  = new AtomicDouble(),avgRaanDeg =  new AtomicDouble();
                //如果包含虚拟构型，需要计算平均值
                if(ObjectUtil.isNotNull(satelliteDegConfig.getVirtualRefSatelliteId())){
                    AtomicDouble defDegAtom = new AtomicDouble(),defRaanDegAtom = new AtomicDouble();
                    refTleParseResult.forEach(curResult->{
                        defDegAtom.addAndGet(curResult.getRelativeArgLat());
                        defRaanDegAtom.addAndGet(curResult.getRelativeRaan());
                    });
                    int calcLength = virtualTleParseResultList.size();
                    if(satelliteDegConfig.getRefSatelliteId().equals(satelliteDegConfig.getVirtualRefSatelliteId())){
                        defDegAtom.addAndGet(tleParseResult.getRelativeArgLat());
                        defRaanDegAtom.addAndGet(tleParseResult.getRelativeRaan());
                        calcLength += 1;
                    }
                    //求平均差
                    avgDeg.set( defDegAtom.get() / calcLength);
                    avgRaanDeg.set( defRaanDegAtom.get() / calcLength);
                    virtualTleParseResultList.forEach(curResult->{
                        curResult.setRelativeArgLat(curResult.getRelativeArgLat()- avgDeg.get());
                        curResult.setRelativeRaan(curResult.getRelativeRaan() -avgRaanDeg.get());
                    });
                }
                if(!isBasicSat){
                    tleParseResult.setRelativeArgLat(tleParseResult.getRelativeArgLat()- avgDeg.get());
                    tleParseResult.setRelativeRaan(tleParseResult.getRelativeRaan() -avgRaanDeg.get());
                    tleParseResult.calcOutOfBounds(satelliteDegConfig);
                }
            }
        }
        if(CollectionUtil.isNotEmpty(virtualTleParseResultList)){
            virtualTleParseResultList.forEach(item->{
                item.calcOutOfBounds(satelliteDegConfigServiceMap.get(item.getSatelliteId()));
            });
            tleParseResultService.updateRelativeInfo(virtualTleParseResultList);
        }

        tleParseResultService.saveBatch(tleParseResultList);
        satelliteDegConfigService.lambdaUpdate().eq(BSatelliteDegConfig::getId,satelliteDegConfig.getId()).set(BSatelliteDegConfig::getLastParseId,tleParseResultList.get(tleParseResultList.size()-1).getId()).update();
    }

    private void alertValidMakeAsync(BTleParseResult tleParseResult, BSatelliteDegConfig satelliteDegConfig, TLE tle,LocalDateTime totalStartTime, LocalDateTime calcTime, Double currentOrbitHeight, String currentDnTime) {
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            alertValidMake(tleParseResult, satelliteDegConfig, tle, totalStartTime, calcTime, currentOrbitHeight, currentDnTime);
        });
    }

    private void alertValidMake(BTleParseResult tleParseResult, BSatelliteDegConfig satelliteDegConfig, TLE tle, LocalDateTime totalStartTime, LocalDateTime calcTime, Double currentOrbitHeight, String currentDnTime) {
        LocalDate calcDate = calcTime.toLocalDate();
        if(ObjectUtil.isNotNull(satelliteDegConfig)){
            List<String> alertMessages = new ArrayList<>();
            Double orbitHeightThreshold = satelliteDegConfig.getOrbitHeightThreshold();
           /* com.ht.cloud.model.bo.geo.TLE tleGEO = new com.ht.cloud.model.bo.geo.TLE(tle.getLine1(), tle.getLine2());
            double orbitHeightm = tleGEO.getOrbitalAltitudeAtTleTime();
            double orbitHeight = orbitHeightm / 1000;*/
            double orbitHeight = tleParseResult.getSemiMajorAxis() - OrbitUtil.RE;
            if(ObjectUtil.isNotNull(orbitHeightThreshold)){
                if(orbitHeight < orbitHeightThreshold){
                    // 实际轨道高度小于阈值，报警，“7天后轨道高度低于阈值”
                    // 显示当前值，阈值边界，预计哪天超界，三个值
                    String alertMsg = String.format("7天后%s轨道高度低于阈值, 当前值:%s km，预计值：%s km，阈值:%s km", calcDate, BigDecimal.valueOf(currentOrbitHeight).setScale(3, RoundingMode.HALF_UP), BigDecimal.valueOf(orbitHeight).setScale(3, RoundingMode.HALF_UP), orbitHeightThreshold);
                    alertMessages.add(alertMsg);
                }
            }
            LocalTime localTimeDnUpper = satelliteDegConfig.getLocalTimeDnUpper();
            LocalTime localTimeDnDown = satelliteDegConfig.getLocalTimeDnDown();
            if(ObjectUtil.isNotNull(localTimeDnDown) && ObjectUtil.isNotNull(localTimeDnUpper)){
                String localTimeDn = tleParseResult.getLocalTimeDn();
                // 按时:分:秒转成LocalTime,没有毫秒
                LocalTime localTimeDnTime = LocalTime.parse(localTimeDn, DateTimeFormatter.ofPattern("HH:mm:ss"));
                if(localTimeDnTime.isBefore(localTimeDnDown) || localTimeDnTime.isAfter(localTimeDnUpper)){
                    // 报警，“7天后降交点地方时漂移出可行范围”
//                    alertSend("7天后降交点地方时漂移出可行范围");
                    String alertMsg = String.format("7天后%s降交点地方时漂移出可行范围, 当前值:%s, 预计值:%s, 边界值:%s-%s", calcDate,currentDnTime, localTimeDn, localTimeDnDown, localTimeDnUpper);
                    alertMessages.add(alertMsg);
                }
            }
            alertContinuousIllumination(tleParseResult, tle, totalStartTime, alertMessages);
            if (CollectionUtil.isNotEmpty(alertMessages)) {
                alertSend(String.join("<br>----------------<br>", alertMessages));
            }
        }
    }

    /**
     * 进出连续光照区报警检测
     *
     * <p><b>步骤一：</b>设置卫星对象，构建轨道递推所需力学模型，配置地影检测相关事件检测器；
     * 读取轨道根数（平根），通过半长轴 a 计算轨道周期 T。
     *
     * <p><b>步骤二：核心计算</b>
     * 调用 Orekit 递推，仿真 30 天内（t0 ~ tf）地影开始与结束的时刻。
     * 设共 N 次地影事件，第 i 次地影开始、结束时间分别为 st_i、et_i，
     * 计算连续光照时长：dLight = st_{i+1} - et_i
     *
     * <p><b>步骤三：报警判别</b>
     * <pre>
     * IF dLight > T
     *   IF et_i &gt; t0 AND st_{i+1} &lt; tf
     *     报警："连续光照将从 et_i 持续至 st_{i+1}"
     * ELSE IF tf - et_N > T   // 最后一次地影结束到 tf 一直光照
     *   报警："将从 et_N 开始连续光照"
     * ELSE IF st_1 - t0 > T   // t0 后光照很久才开始第一次地影
     *   报警："将连续光照至 st_1"
     * ELSE
     *   正常
     * </pre>
     *
     * @param tleParseResult  当前 TLE 解析结果（含交点周期 T）
     * @param tle             TLE 轨道根数
     * @param totalStartTime  仿真起始时间 t0（北京时间）
     */
    private void alertContinuousIllumination(BTleParseResult tleParseResult, TLE tle, LocalDateTime totalStartTime, List<String> alertMessages) {
        // 步骤一：读取轨道交点周期 T（由半长轴推算，单位：秒）
        double T = tleParseResult.getNodalPeriod();

        // 仿真窗口 t0 ~ tf（30天）
        AbsoluteDate t0 = AbsoluteDateUtil.utc8ToAbsoluteDate(totalStartTime);
        AbsoluteDate tf = t0.shiftedBy(30.0 * 24 * 3600);

        // 步骤二：调用 Orekit 递推，获取仿真窗口内全部地影周期
        List<OrekitUtil.EclipseCycle> cycles = OrekitUtil.calculateSatelliteEclipseCycles(tle, t0, tf);

        if (CollectionUtil.isEmpty(cycles)) {
            // 整个仿真窗口内无地影，全程光照
            LocalDateTime utc8Tf = AbsoluteDateUtil.toUTC8LocaldateTime(tf);
            alertMessages.add(String.format("将连续光照至 %s", utc8Tf));
            return;
        }

        int N = cycles.size();

        // 步骤三：报警判别
        // 3.1 检查相邻两次地影之间的连续光照时长
        for (int i = 0; i < N - 1; i++) {
            AbsoluteDate etI    = cycles.get(i).exitShadow;       // 第 i 次地影结束时刻
            AbsoluteDate stNext = cycles.get(i + 1).enterShadow;  // 第 i+1 次地影开始时刻
            double dLight = stNext.durationFrom(etI);              // 连续光照时长（秒）
            if (dLight > T) {
                // 确保两端时刻均在仿真窗口内
                if (etI.durationFrom(t0) > 0 && tf.durationFrom(stNext) > 0) {
                    LocalDateTime etILocal    = cycles.get(i).exitShadowLocal;
                    LocalDateTime stNextLocal = cycles.get(i + 1).enterShadowLocal;
                    log.info("连续光照报警：将从 {} 持续光照至 {}", etILocal, stNextLocal);
                    LocalDateTime utc8EtI = AbsoluteDateUtil.toUTC8LocaldateTime(etI);
                    LocalDateTime utc8StNext = AbsoluteDateUtil.toUTC8LocaldateTime(stNext);
                    alertMessages.add(String.format("连续光照将从 %s 持续至 %s", utc8EtI, utc8StNext));
                    return;
                }
            }
        }

        // 3.2 最后一次地影结束到 tf 一直处于光照
        AbsoluteDate etN = cycles.get(N - 1).exitShadow;
        if (tf.durationFrom(etN) > T) {
            LocalDateTime etNLocal = cycles.get(N - 1).exitShadowLocal;
            log.info("连续光照报警：将从 {} 开始持续光照至仿真结束", etNLocal);
            LocalDateTime utc8EtN = AbsoluteDateUtil.toUTC8LocaldateTime(etN);
            // 仿真结束时间
            LocalDateTime utc8Tf = AbsoluteDateUtil.toUTC8LocaldateTime(tf);
            alertMessages.add(String.format("将从 %s 持续光照至仿真结束 %s", utc8EtN, utc8Tf));
            return;
        }

        // 3.3 t0 之后光照持续很久才发生第一次地影
        AbsoluteDate st1 = cycles.get(0).enterShadow;
        if (st1.durationFrom(t0) > T) {
            LocalDateTime st1Local = cycles.get(0).enterShadowLocal;
            log.info("连续光照报警：将持续光照至第一次地影开始 {}", st1Local);
            LocalDateTime utc8St1 = AbsoluteDateUtil.toUTC8LocaldateTime(st1);
            alertMessages.add(String.format("将连续光照至 %s", utc8St1));
            return;
        }

        // 正常，无连续光照风险
        log.debug("连续光照检测正常，无超周期连续光照段");
    }

    /**
     * 使用外推时长更新卫星轨道参数
     */
    private void calcOrbitParams(BTleParseResult  tleParseResult,TLE tle,AbsoluteDate targetDate) {
        KeplerianOrbit orbit = computeEcksteinHechlerMeanElements(tle,targetDate);
//        TLEPropagator propagator = TLEPropagator.selectExtrapolator(tle);
//        // 计算外推后的时间点转换为开普勒轨道要素
//        KeplerianOrbit orbit = OrbitUtil.getKeplerianOrbit(propagator,targetDate);

        // 更新卫星参数
        tleParseResult.setSemiMajorAxis(orbit.getA() / 1000.0); // 转换为km

        tleParseResult.setEccentricity(orbit.getE());
        tleParseResult.setInclination(OrbitUtil.normalDeg(FastMath.toDegrees(orbit.getI())));
        double raan = OrbitUtil.normalDeg(FastMath.toDegrees(orbit.getRightAscensionOfAscendingNode()));
        tleParseResult.setRaan(raan);
        tleParseResult.setArgOfPerigee(OrbitUtil.normalDeg(FastMath.toDegrees(orbit.getPerigeeArgument())));
        tleParseResult.setMeanAnomaly(OrbitUtil.normalDeg(FastMath.toDegrees(orbit.getMeanAnomaly())));

        // 计算降交点地方时（数值传播法，与 Python LTDN.py 一致）
        tleParseResult.setLocalTimeDn(calculateLtdn(orbit));

        // 计算远地点时刻 - 使用平根数轨道参数进行计算
        tleParseResult.setApogeeTime(calculateApogeeTime(tleParseResult));

        // 计算近地点和远地点高度 - 使用平根数轨道参数进行计算
        calcPerigeeHeight(tleParseResult);

        // 计算漂移率
        calculateDriftRates(tleParseResult);
        // 计算纬度辐角
        double argOfLatitude = FastMath.toDegrees(orbit.getTrueAnomaly() + orbit.getPerigeeArgument());
        tleParseResult.setArgOfLatitude(OrbitUtil.normalDeg(argOfLatitude));
    }

    /**
     * 地球赤道半径（单位：千米），采用 WGS 84 标准。
     * 这是卫星和航天计算中常用的参考值。
     */
    private static final double EARTH_EQUATORIAL_RADIUS_KM = 6378.1370;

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
        double argpDotRad = 0.75 * n0 * j2 * Math.pow(re / p, 2) * (5 * cosI * cosI - 1);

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
                    GravityFieldFactory.getUnnormalizedProvider(2, 0);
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
     * 计算降交点地方时 (LTDN)，与 Python LTDN.py 中 compute_ltdn 逻辑一致。
     *
     * @param meanOrbit 平均开普勒轨道根数（TOD 参考系）
     * @return LTDN 时间字符串，格式为 "HH:mm:ss"
     */
    public static String calculateLtdn(KeplerianOrbit meanOrbit) {
        IERSConventions conv  = IERSConventions.IERS_2010;
        Frame todFrame        = meanOrbit.getFrame();
        Frame itrfFrame       = FramesFactory.getITRF(conv, false);
        AbsoluteDate epoch    = meanOrbit.getDate();

        // 构建数值传播器，仅含 J2 摄动
        SpacecraftState state0 = new SpacecraftState(meanOrbit, 100.0);
        NumericalPropagator propagator = new NumericalPropagator(
                new DormandPrince853Integrator(1e-3, 10.0, 1e-12, 1e-12));
        propagator.setInitialState(state0);
        propagator.setOrbitType(OrbitType.CARTESIAN);
        propagator.addForceModel(new HolmesFeatherstoneAttractionModel(
                itrfFrame, GravityFieldFactory.getNormalizedProvider(2, 0)));

        // 记录全部赤道面穿越事件，传播 2 个开普勒周期
        EventsLogger logger = new EventsLogger();
        propagator.addEventDetector(
                logger.monitorDetector(new NodeDetector(todFrame).withHandler(new ContinueOnEvent())));
        double tKep = 2.0 * Math.PI * Math.sqrt(
                Math.pow(meanOrbit.getA(), 3) / Constants.WGS84_EARTH_MU);
        propagator.propagate(epoch.shiftedBy(2.0 * tKep));

        // 找第一个降交点（纬度辐角 ≈ 180°，递减穿越）
        SpacecraftState dnState = null;
        for (EventsLogger.LoggedEvent event : logger.getLoggedEvents()) {
            SpacecraftState st = event.getState();
            KeplerianOrbit orb = new KeplerianOrbit(
                    st.getPVCoordinates(todFrame), todFrame, st.getDate(), Constants.WGS84_EARTH_MU);
            double argLat = FastMath.toDegrees(
                    orb.getTrueAnomaly() + orb.getPerigeeArgument()) % 360.0;
            if (argLat < 0) argLat += 360.0;
            if (!event.isIncreasing() && FastMath.abs(argLat - 180.0) < 10.0) {
                dnState = st;
                break;
            }
        }
        // fallback：取任意递减穿越（与 Python fallback 逻辑相同）
        if (dnState == null) {
            for (EventsLogger.LoggedEvent event : logger.getLoggedEvents()) {
                if (!event.isIncreasing()) {
                    dnState = event.getState();
                    break;
                }
            }
        }

        // 在 ITRF 系下获取降交点的地理经度
        TimeStampedPVCoordinates pvEarth = dnState.getPVCoordinates(itrfFrame);
        double lonDeg = FastMath.toDegrees(
                FastMath.atan2(pvEarth.getPosition().getY(), pvEarth.getPosition().getX()));

        // 地方时 = UTC 日内秒 / 3600 + 经度 / 15
        double secOfDay = dnState.getDate()
                .getComponents(TimeScalesFactory.getUTC())
                .getTime().getSecondsInUTCDay();
        double hours = (secOfDay / 3600.0 + lonDeg / 15.0) % 24.0;
        if (hours < 0) hours += 24.0;

        return formatHoursAsTime(hours);
    }
    /**
     * 将十进制小时格式化为 "HH:mm:ss" 字符串。
     * @param hours 十进制表示的小时数
     * @return 格式化后的时间字符串
     */
    private static String formatHoursAsTime(double hours) {
        int h = (int) hours;
        double minutesFraction = (hours - h) * 60.0;
        int m = (int) minutesFraction;
        double secondsFraction = (minutesFraction - m) * 60.0;
        int s = (int) Math.round(secondsFraction);

        // 处理秒进位
        if (s == 60) { s = 0; m++; }
        if (m == 60) { m = 0; h++; }
        if (h == 24) { h = 0; }

        return String.format("%02d:%02d:%02d", h, m, s);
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

    public static void main(String[] args) {
        try {
            double mean_anomaly  = 229.420377;
            double subM = 180 - mean_anomaly;
            if(subM < 0){
                subM += 360;
            }
            double subSec  = subM/ (360.0/5618.792919);
            LocalDateTime now = LocalDateTimeUtil.parse("2025-04-28 14:00:00",DatePattern.NORM_DATETIME_PATTERN);
            System.out.println( now.plusSeconds((int)subSec));
        } catch (RuntimeException e) {
            // 捕获由 Orekit 数据路径错误等问题抛出的异常
            System.err.println("计算失败: " + e.getMessage());
        }
    }

    private void alertSend(String warningMsg){
        DingTalkMessage msg = new DingTalkMessage(satellite.getId(), satellite.getCnName(), warningMsg,
                DingTalkLogEnum.ORBIT_RAAN_EXCEPTION);
        ServiceUtil.instance.getRocketMQService().syncSendOrderly(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(msg.getSatelliteId())), msg);
        log.info("{}#{} 发送消息到钉钉", satellite.getCnName(), warningMsg);
    }

}
