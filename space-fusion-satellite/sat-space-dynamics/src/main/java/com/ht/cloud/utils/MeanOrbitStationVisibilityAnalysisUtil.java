package com.ht.cloud.utils;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.bo.geo.StationVisibilityResult;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hipparchus.ode.events.Action;
import org.hipparchus.ode.nonstiff.DormandPrince853Integrator;
import org.hipparchus.util.FastMath;
import org.orekit.attitudes.AttitudeProvider;
import org.orekit.attitudes.FrameAlignedProvider;
import org.orekit.bodies.BodyShape;
import org.orekit.bodies.GeodeticPoint;
import org.orekit.bodies.OneAxisEllipsoid;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.forces.gravity.potential.GravityFieldFactory;
import org.orekit.forces.gravity.potential.UnnormalizedSphericalHarmonicsProvider;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.frames.TopocentricFrame;
import org.orekit.orbits.KeplerianOrbit;
import org.orekit.orbits.PositionAngleType;
import org.orekit.propagation.PropagationType;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.analytical.tle.TLE;
import org.orekit.propagation.events.ElevationDetector;
import org.orekit.propagation.events.EventDetector;
import org.orekit.propagation.sampling.OrekitFixedStepHandler;
import org.orekit.propagation.semianalytical.dsst.DSSTPropagator;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTTesseral;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTThirdBody;
import org.orekit.propagation.semianalytical.dsst.forces.DSSTZonal;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 基于平根轨道参数的地面站可见性分析工具类
 *
 * @author wh
 * @since 2026-04-08
 */
@Data
@NoArgsConstructor
@Slf4j
public class MeanOrbitStationVisibilityAnalysisUtil {

    private TopocentricFrame stationFrame;
    private Double preElevation;
    private List<StationVisibilityResult> stationVisibilityResults;
    private int count = 0;
    private boolean isPassing;

    /**
     * 基于平根轨道参数分析地面站可见性
     *
     * @param meanOrbit  平根轨道参数
     * @param station    地面站信息
     * @param startTime  分析开始时间（UTC+8）
     * @param endTime    分析结束时间（UTC+8）
     * @return 可见性分析结果列表
     */
    public List<StationVisibilityResult> analysisStationByMeanOrbit(
            BAlnesMeanOrbit meanOrbit,
            BStation station,
            LocalDateTime startTime,
            LocalDateTime endTime) {

       BSatellite satellite =  CacheManager.getSatellite(meanOrbit.getSatelliteId());
       String satelliteName = "未知";
       if(ObjectUtil.isNotNull(satellite)){
           satelliteName = satellite.getCnName();
       }
        log.info("{} 寻找 {}至{} 时段可见数据 ",satelliteName,startTime,endTime);

        /* 初始化公共变量 */
        this.stationVisibilityResults = new ArrayList<>();
        this.count = 0;
        this.isPassing = false;
        this.preElevation = null;

        /* 1. 初始化时间范围 */
        final AbsoluteDate startDate = AbsoluteDateUtil.utc8ToAbsoluteDate(startTime);
        final AbsoluteDate endDate = AbsoluteDateUtil.utc8ToAbsoluteDate(endTime);

        /* 2. 从平根构建初始轨道 */
        // 单位转换：km -> m，deg -> rad
        double a = meanOrbit.getSemiMajorAxisM(); // m
        double e = meanOrbit.getEccentricity();
        double i = FastMath.toRadians(meanOrbit.getInclination());
        double raan = FastMath.toRadians(meanOrbit.getRightAscensionOfAscendingNode());
        double aop = FastMath.toRadians(meanOrbit.getArgumentOfPerigee());
        double M = FastMath.toRadians(meanOrbit.getMeanAnomaly());

        AbsoluteDate initialDate = AbsoluteDateUtil.utc8ToAbsoluteDate(meanOrbit.getSatelliteAt());
        double mu = Constants.IERS2010_EARTH_MU;

        /* 3. 参考系: TOD */
        Frame tod = FramesFactory.getTOD(IERSConventions.IERS_2010, true);
        AttitudeProvider attitudeProvider = new FrameAlignedProvider(tod);

        /* 4. 构造初始轨道（平根数） */
        KeplerianOrbit initialOrbit = new KeplerianOrbit(
                a, e, i, aop, raan, M,
                PositionAngleType.MEAN,
                tod,
                initialDate,
                mu
        );

        /* 5. 创建 DSST 传播器 */
        DormandPrince853Integrator integrator =
                new DormandPrince853Integrator(1e-3, 1000.0, 1e-10, 1e-10);

        DSSTPropagator propagator =
                new DSSTPropagator(integrator, PropagationType.MEAN, attitudeProvider);

        /* 6. 添加摄动力模型 */
        UnnormalizedSphericalHarmonicsProvider gravityProvider =
                GravityFieldFactory.getUnnormalizedProvider(8, 8);

        // 地球带谐项
        propagator.addForceModel(new DSSTZonal(gravityProvider, 4, 3, 4));

        // 地球田谐项
        Frame itrf = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
        propagator.addForceModel(new DSSTTesseral(
                itrf,
                Constants.WGS84_EARTH_ANGULAR_VELOCITY,
                gravityProvider,
                8, 8, 4, 8, 8, 8, 4
        ));

        // 第三体引力（太阳、月球）
        propagator.addForceModel(new DSSTThirdBody(CelestialBodyFactory.getSun(), mu));
        propagator.addForceModel(new DSSTThirdBody(CelestialBodyFactory.getMoon(), mu));

        /* 7. 设置初始状态（平根） */
        SpacecraftState initialState = new SpacecraftState(initialOrbit);
        propagator.setInitialState(initialState, PropagationType.MEAN);

        /* 8. 地面站信息 */
        Long stationId = station.getId();
        String stationName = satelliteName+"@"+station.getName();

        final double longitude = FastMath.toRadians(station.getLongitude());
        final double latitude = FastMath.toRadians(station.getLatitude());
        final double altitude = station.getAltitude();

        // 最低仰角（默认5度）
        Double minElevation = station.getMinElevation();

        /* 9. Earth and frame */
        final Frame earthFrame = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
        final BodyShape earth = new OneAxisEllipsoid(
                Constants.WGS84_EARTH_EQUATORIAL_RADIUS,
                Constants.WGS84_EARTH_FLATTENING,
                earthFrame
        );

        /* 10. 建立以站点为中心的框架 */
        this.stationFrame = new TopocentricFrame(
                earth,
                new GeodeticPoint(latitude, longitude, altitude),
                stationName
        );

        /* 11. 配置事件检测器 */
        final double maxCheck = 60.0;
        final double threshold = 0.1;
        final double elevationRad = FastMath.toRadians(minElevation);

        final EventDetector stationVisibleEventDetector =
                new ElevationDetector(maxCheck, threshold, this.stationFrame)
                        .withConstantElevation(elevationRad)
                        .withHandler((s, detector, increasing) -> {
                            ++count;
                            LocalDateTime currentTime = AbsoluteDateUtil.toUTC8LocaldateTime(s.getDate());
                            if (increasing && count % 2 == 1) {
                                // 进入可见区域
                                StationVisibilityResult visiblePlan = new StationVisibilityResult();
                                visiblePlan.setTargetName(stationName);
                                visiblePlan.setTargetType(1);
                                visiblePlan.setTargetId(stationId);
                                visiblePlan.setStartTime(currentTime);
                                visiblePlan.setMinElevation(minElevation);
                                stationVisibilityResults.add(visiblePlan);
                                isPassing = true;
                            }

                            if (!increasing && count % 2 == 0) {
                                // 离开可见区域
                                StationVisibilityResult visiblePlan = stationVisibilityResults.get(count / 2 - 1);
                                visiblePlan.setEndTime(currentTime);
                                long seconds = Duration.between(visiblePlan.getStartTime(), visiblePlan.getEndTime()).getSeconds();
                                double durationMinutes = BigDecimal.valueOf(seconds)
                                        .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_DOWN)
                                        .doubleValue();
                                visiblePlan.setDuration(durationMinutes);
                                isPassing = false;
                            }
                            if (!increasing && count % 2 != 0) {
                                count  = 0;
                            }

                            return Action.CONTINUE;
                        });

        /* 12. 给传播器添加事件检测器 */
        propagator.addEventDetector(stationVisibleEventDetector);

        /* 13. 设置步长处理器 */
        final double step = 10;
        propagator.setStepHandler(step, new StepHandler());

        /* 14. 开始传播 */
        propagator.propagate(startDate, endDate);

        return stationVisibilityResults;
    }

    private class StepHandler implements OrekitFixedStepHandler {
        protected boolean isPassedMaxElevation;

        @Override
        public void handleStep(final SpacecraftState s) {
            if (!isPassing) {
                return;
            }

            double elevation = FastMath.toDegrees(
                    stationFrame.getElevation(
                            s.getPVCoordinates().getPosition(),
                            s.getFrame(),
                            s.getDate()
                    )
            );

            if (preElevation == null) {
                preElevation = elevation;
                return;
            }

            if (preElevation > elevation) {
                if (!isPassedMaxElevation) {
                    isPassedMaxElevation = true;
                    double formattedElevation = Double.parseDouble(String.format("%.2f", elevation));
                    // 索引计算：(count - 1) / 2，因为进入事件时 count 已经递增
                    int resultIndex = (count - 1) / 2;
                    if (resultIndex >= 0 && resultIndex < stationVisibilityResults.size()) {
                        stationVisibilityResults.get(resultIndex).setMaxElevation(formattedElevation);
                    }
                }
            } else {
                isPassedMaxElevation = false;
            }

            preElevation = elevation;
        }
    }

    public static void main(String[] args) {

    }
}