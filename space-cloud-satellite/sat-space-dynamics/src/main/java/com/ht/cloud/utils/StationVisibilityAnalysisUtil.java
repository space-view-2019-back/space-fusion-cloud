package com.ht.cloud.utils;

import com.ht.cloud.model.bo.geo.StationVisibilityResult;
import com.ht.cloud.model.entity.BProvider;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hipparchus.ode.events.Action;
import org.hipparchus.util.FastMath;
import org.orekit.bodies.BodyShape;
import org.orekit.bodies.GeodeticPoint;
import org.orekit.bodies.OneAxisEllipsoid;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.frames.TopocentricFrame;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.analytical.tle.TLE;
import org.orekit.propagation.analytical.tle.TLEPropagator;
import org.orekit.propagation.events.ElevationDetector;
import org.orekit.propagation.events.EventDetector;
import org.orekit.propagation.sampling.OrekitFixedStepHandler;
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
 * @program: sat_manager
 * @description: 可见性分析工具类
 * @author: JiachengLai
 * @create: 2020-11-17
 **/
@Data
@NoArgsConstructor
public class StationVisibilityAnalysisUtil {
    private TopocentricFrame stationFrame;
    private Double preElevation;
    private List<StationVisibilityResult> stationVisibilityResults;
    private int count = 0;
    private boolean isPassing;// 是否正在过目标点

    /**
     * 根据卫星两行、地面站id和时间分析可见性
     *
     * @param bTle      可见性分析所用两行数
     * @param station   可见性分析针对的地面站
     * @param startTime 可见性分析开始时间（UTC+8）
     * @param endTime   可见性分析结束时间（UTC+8）
     * @return StationVisibilityResult
     */
    public List<StationVisibilityResult> analysisStation(BTle bTle, BStation station, LocalDateTime startTime, LocalDateTime endTime) {
        /* 初始化公共变量 */
        this.stationVisibilityResults = new ArrayList<>();

        /* 1. 初始化时间范围 */
        final AbsoluteDate startDate = AbsoluteDateUtil.utc8ToAbsoluteDate(startTime);
        final AbsoluteDate endDate = AbsoluteDateUtil.utc8ToAbsoluteDate(endTime);

        /* 2. 初始化卫星轨道 */
        TLE tle = new TLE(bTle.getTleLine1(), bTle.getTleLine2());
        TLEPropagator tlePropagator = TLEPropagator.selectExtrapolator(tle);

        /* 3. Earth and frame */
        final Frame earthFrame = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
        final BodyShape earth = new OneAxisEllipsoid(Constants.WGS84_EARTH_EQUATORIAL_RADIUS, Constants.WGS84_EARTH_FLATTENING, earthFrame);

        /* 4. 地面站信息 */
        /* 获取地面站id、运营商与地面站任务类型 */
        Long stationId = station.getId();
        String stationName = station.getName();
        BProvider provider = station.getProvider();
        String taskType = station.getTaskType();
        /* 获取地面站经纬高 */
        final double longitude = Math.toRadians(station.getLongitude());
        final double latitude = Math.toRadians(station.getLatitude());
        final double altitude = station.getAltitude();
        /* 获取地面站最低仰角 */
        Double minElevation = station.getMinElevation();// 这里需要设置minElevation
        /* 建立以站点为中心的框架 */
        this.stationFrame = new TopocentricFrame(earth, new GeodeticPoint(latitude, longitude, altitude), stationName);

        /* 5. 配置事件检测器 */
        final double maxCheck = 60.0;
        final double threshold = 0.1; // 计算最小仰角的经度
        final double elevation = FastMath.toRadians(minElevation);
        final EventDetector stationVisibleEventDetector =
                new ElevationDetector(maxCheck, threshold, this.stationFrame).
                        withConstantElevation(elevation).
                        withHandler((s, detector, increasing) -> {
                            ++count;
                            // System.out.println("当前count为：" + count);
                            LocalDateTime currentTime = AbsoluteDateUtil.toUTC8LocaldateTime(s.getDate());

                            if (increasing && count % 2 == 1) {
                                StationVisibilityResult visiblePlan = new StationVisibilityResult();
                                visiblePlan.setTargetName(stationName);
                                visiblePlan.setTargetType(1);
                                visiblePlan.setTargetId(stationId);
                                visiblePlan.setTargetProvider(provider);
                                visiblePlan.setStartTime(currentTime);
                                visiblePlan.setMaxElevation(minElevation);
                                visiblePlan.setTaskType(taskType);
                                visiblePlan.setTle(bTle);
                                stationVisibilityResults.add(visiblePlan);
                                isPassing = true;
                                // System.out.println("开始时间：" + current);
                            }
                            if (!increasing && count % 2 == 0) {
                                StationVisibilityResult visiblePlan = stationVisibilityResults.get(count / 2 - 1);
                                visiblePlan.setEndTime(currentTime);
                                long seconds = Duration.between(visiblePlan.getStartTime(), visiblePlan.getEndTime()).getSeconds();
                                double minus = BigDecimal.valueOf(seconds).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_DOWN).doubleValue();
                                visiblePlan.setDuration(minus);
                                // System.out.println("结束时间：" + current);
                                isPassing = false;
                            }
                            // double elevation1 = FastMath.toDegrees(stationFrame.getElevation(s.getPVCoordinates().getPosition(), s.getFrame(), s.getDate()));
                            // System.out.println("当前仰角：" + elevation1);
                            return Action.CONTINUE;
                        });
        /* 6. 给传播器添加事件 */
        tlePropagator.addEventDetector(stationVisibleEventDetector);
        /* 7. TLE传播器设置主模式：当用户需要在集成过程中每个最终步骤的末尾调用一些自定义功能时，使用此模式。
            （主）传播器集成循环在每个完成的步骤中调用（从）应用程序回调方法 */
        final double step = 10;
        tlePropagator.setStepHandler(step, new StepHandler());
        /* 8. 开始传播 */
        final SpacecraftState state = tlePropagator.propagate(startDate, endDate);
        // System.out.println(" Final state : " + state.getDate().durationFrom(startDate));
        return stationVisibilityResults;
    }

    /**
     * 此类扩展了步骤处理程序，以便在给定步骤在输出流上进行操作
     */
    private class StepHandler implements OrekitFixedStepHandler {
        protected boolean isPassedMaxElevation;// 是否仰角处于递增过程

        @Override
        public void handleStep(final SpacecraftState s) {
            if (!isPassing) {
                return;
            }
            double elevation = FastMath.toDegrees(stationFrame.getElevation(s.getPVCoordinates().getPosition(), s.getFrame(), s.getDate()));
            if (preElevation == null) {
                preElevation = elevation;
                return;
            }

            if (preElevation > elevation) {
                if (!isPassedMaxElevation) {
                    isPassedMaxElevation = true;
                    double formattedElevation = Double.parseDouble(String.format("%.2f", elevation));
                    stationVisibilityResults.get(((count - 1) / 2)).setMaxElevation(formattedElevation);
                }
            } else {
                isPassedMaxElevation = false;
            }
            preElevation = elevation;
        }
    }
}
