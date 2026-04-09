package com.ht.cloud.model.bo.tle;

import com.ht.cloud.model.dto.algorithmCalc.OrbitEvolutionAnalysisDTO;
import lombok.extern.slf4j.Slf4j;
import org.hipparchus.ode.events.Action;
import org.hipparchus.ode.nonstiff.DormandPrince853Integrator;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.bodies.OneAxisEllipsoid;
import org.orekit.data.DataSource;
import org.orekit.errors.OrekitException;
import org.orekit.forces.drag.DragForce;
import org.orekit.forces.drag.IsotropicDrag;
import org.orekit.forces.gravity.HolmesFeatherstoneAttractionModel;
import org.orekit.forces.gravity.ThirdBodyAttraction;
import org.orekit.forces.gravity.potential.GravityFieldFactory;
import org.orekit.forces.gravity.potential.NormalizedSphericalHarmonicsProvider;
import org.orekit.forces.radiation.IsotropicRadiationSingleCoefficient;
import org.orekit.forces.radiation.SolarRadiationPressure;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.models.earth.atmosphere.Atmosphere;
import org.orekit.models.earth.atmosphere.NRLMSISE00;
import org.orekit.models.earth.atmosphere.data.CssiSpaceWeatherData;
import org.orekit.orbits.KeplerianOrbit;
import org.orekit.orbits.OrbitType;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.events.AltitudeDetector;
import org.orekit.propagation.numerical.NumericalPropagator;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
public class OrbitLifetimeCalculator {

    /**
     * 轨道寿命估算（数值递推法 - 高性能隔离版）
     * * 前置条件：系统启动时已通过全局配置加载了基础的 orekit-data (极移、跳秒、重力场等)
     * 本方法仅独立动态加载 SW-All.txt 空间天气数据，确保每次计算使用最新预测且不污染全局缓存。
     */
    public static void calculateOrbitLifetime(KeplerianOrbit orbit, AbsoluteDate startDate,
                                              double missionAltKm, double lifeAltKm,
                                              OrbitEvolutionAnalysisDTO dto,
                                              double satelliteMass,
                                              double dragArea,
                                              double dragCoeff,
                                              double srpArea,
                                              double srpCoeff) {

        // ==========================================
        // 1. 独立加载空间天气数据 (DataSource 模式)
        // ==========================================
        // TODO: 生产环境中，建议将此路径改为从配置文件读取的动态路径
        String swFilePath = "D:\\orekit-test-data\\space-weather\\SW-All.txt";
        File swFile = new File(swFilePath);

        if (!swFile.exists()) {
            log.error("未找到空间天气数据文件，无法进行寿命计算: {}", swFile.getAbsolutePath());
            return;
        }

        // ==========================================
        // 核心修复：终极状态机隔离修复法
        // 严格区分数据的三个生命周期，绝不误伤
        // ==========================================
        byte[] cleanedData;
        try {
            List<String> lines = Files.readAllLines(swFile.toPath(), StandardCharsets.UTF_8);
            List<String> cleanedLines = new ArrayList<>(lines.size());

            // 状态机：0 = 历史数据, 1 = 每日预测(Daily), 2 = 月度预测(Monthly)
            int currentSection = 0;

            for (String line : lines) {
                // 监听分界线，切换状态
                if (line.contains("BEGIN DAILY_PREDICTED")) {
                    currentSection = 1;
                    cleanedLines.add(line);
                    continue;
                } else if (line.contains("BEGIN MONTHLY_PREDICTED")) {
                    currentSection = 2;
                    cleanedLines.add(line);
                    continue;
                }

                // 仅针对 Daily Predict 区域实施“空格填平手术”
                if (currentSection == 1 && (line.startsWith("20") || line.startsWith("19"))) {
                    StringBuilder sb = new StringBuilder(line);

                    // Error #4 证明了这组缝隙能完美修复 CelesTrak 在 Daily 区域留下的 Integer 解析陷阱
                    int[] safeGaps = {98, 99, 100, 106, 112, 118, 124, 130, 131};
                    for (int idx : safeGaps) {
                        if (idx < sb.length() && sb.charAt(idx) == ' ') {
                            sb.setCharAt(idx, '0');
                        }
                    }
                    cleanedLines.add(sb.toString());
                } else {
                    // 核心关键：历史数据（状态0）和月度预测（状态2）绝对原封不动！
                    // 这保证了历史数据的红黑树不为空，且月度数据的庞大空格阵列不被污染
                    cleanedLines.add(line);
                }
            }
            String cleanedString = String.join("\n", cleanedLines);
            cleanedData = cleanedString.getBytes(StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("清洗空间天气数据失败: {}", e.getMessage(), e);
            return;
        }

        // 使用 DataSource 封装文件流，脱离全局缓存机制
        /*DataSource swDataSource = new DataSource(swFile.getName(), () -> new FileInputStream(swFile));
        CssiSpaceWeatherData spaceWeather;
        try {
            spaceWeather = new CssiSpaceWeatherData(swDataSource);
        } catch (Exception e) {
            log.error("解析 SW-All.txt 数据失败: {}", e.getMessage(), e);
            return;
        }*/

        // 使用清洗后的 ByteArrayInputStream 替代直接读文件
        DataSource swDataSource = new DataSource(swFile.getName(), () -> new ByteArrayInputStream(cleanedData));
        CssiSpaceWeatherData spaceWeather;
        try {
            spaceWeather = new CssiSpaceWeatherData(swDataSource);
            log.info("空间天气数据解析成功！历史、每日、月度预测链路已全线贯通！");
        } catch (Exception e) {
            log.error("解析 SW-All.txt 数据失败: {}", e.getMessage(), e);
            return;
        }

        // ==========================================
        // 2. 构建基础物理模型与坐标系
        // ==========================================
        Frame ecef = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
        OneAxisEllipsoid earth = new OneAxisEllipsoid(
                Constants.WGS84_EARTH_EQUATORIAL_RADIUS,
                Constants.WGS84_EARTH_FLATTENING, ecef);

        // 性能优化：位置容差放宽至 1000 米，大幅提升长期递推速度
        double positionTolerance = 1000.0;
        double[][] tolerances = NumericalPropagator.tolerances(positionTolerance, orbit, OrbitType.KEPLERIAN);

        DormandPrince853Integrator integrator = new DormandPrince853Integrator(
                1.0, 600.0, tolerances[0], tolerances[1]);

        NumericalPropagator propagator = new NumericalPropagator(integrator);
        propagator.setInitialState(new SpacecraftState(orbit, satelliteMass));

        // J4x4 重力场
        NormalizedSphericalHarmonicsProvider gravityProvider = GravityFieldFactory.getNormalizedProvider(4, 4);
        propagator.addForceModel(new HolmesFeatherstoneAttractionModel(ecef, gravityProvider));

        // 注入独立解析的大气模型
        Atmosphere atmosphere = new NRLMSISE00(spaceWeather, CelestialBodyFactory.getSun(), earth);
        propagator.addForceModel(new DragForce(atmosphere, new IsotropicDrag(dragArea, dragCoeff)));

        // 太阳光压与日月第三体引力
        propagator.addForceModel(new SolarRadiationPressure(
                CelestialBodyFactory.getSun(), earth,
                new IsotropicRadiationSingleCoefficient(srpArea, srpCoeff)));
        propagator.addForceModel(new ThirdBodyAttraction(CelestialBodyFactory.getSun()));
        propagator.addForceModel(new ThirdBodyAttraction(CelestialBodyFactory.getMoon()));

        // ==========================================
        // 3. 配置事件检测器 (优化寻根性能)
        // ==========================================
        double missionAltM = missionAltKm * 1000.0;
        double lifeAltM    = lifeAltKm    * 1000.0;
        final AbsoluteDate[] missionEndDate = {null};
        final AbsoluteDate[] lifeEndDate    = {null};

        // 放宽 maxCheck(1500s) 和 threshold(10s)，避免无意义的微秒级寻根计算
        propagator.addEventDetector(
                new AltitudeDetector(missionAltM, earth)
                        .withMaxCheck(1500.0)
                        .withThreshold(10.0)
                        .withHandler((s, d, increasing) -> {
                            if (!increasing && missionEndDate[0] == null) {
                                missionEndDate[0] = s.getDate();
                            }
                            return Action.CONTINUE;
                        })
        );

        propagator.addEventDetector(
                new AltitudeDetector(lifeAltM, earth)
                        .withMaxCheck(1500.0)
                        .withThreshold(10.0)
                        .withHandler((s, d, increasing) -> {
                            if (!increasing) {
                                lifeEndDate[0] = s.getDate();
                                return Action.STOP;
                            }
                            return Action.CONTINUE;
                        })
        );

        // ==========================================
        // 4. 执行递推计算
        // ==========================================
        double initialAltKm = (orbit.getA() - Constants.WGS84_EARTH_EQUATORIAL_RADIUS) / 1000.0;
        double maxYears;
        if (initialAltKm <= 400.0) {
            maxYears = 2.0;
        } else if (initialAltKm <= 550.0) {
            maxYears = 10.0;
        } else {
            maxYears = 25.0;
        }

        AbsoluteDate endDate = startDate.shiftedBy(maxYears * 365.25 * 86400.0);

        try {
            long startTimeMillis = System.currentTimeMillis();
            propagator.propagate(startDate, endDate);
            log.info("轨道寿命递推完成，耗时: {} ms", (System.currentTimeMillis() - startTimeMillis));
        } catch (OrekitException e) {
            log.error("轨道寿命递推异常: {}", e.getMessage(), e);
        }

        // ==========================================
        // 5. 结果处理封装
        // ==========================================
        if (missionEndDate[0] != null) {
            double tlife1Days = missionEndDate[0].durationFrom(startDate) / 86400.0;
            // 四舍五入保留三位小数返回，统一单位：天
            dto.setMissionLifetime(Math.round(tlife1Days * 1000.0) / 1000.0);
        }
        if (lifeEndDate[0] != null) {
            double tlife2Days = lifeEndDate[0].durationFrom(startDate) / 86400.0;
            dto.setOrbitLifetime(Math.round(tlife2Days * 1000.0) / 1000.0);
        }
    }
}

