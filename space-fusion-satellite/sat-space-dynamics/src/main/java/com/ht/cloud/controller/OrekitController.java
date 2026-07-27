package com.ht.cloud.controller;

import cn.hutool.core.comparator.CompareUtil;
import cn.hutool.core.date.TimeInterval;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.exceptions.InvalidEventException;
import com.ht.cloud.model.bo.geo.ImagingVisibilityResult;
import com.ht.cloud.model.bo.geo.StationVisibilityResult;
import com.ht.cloud.model.bo.geo.TLE;
import com.ht.cloud.model.dto.orekitCalc.EclipseCycleQueryDTO;
import com.ht.cloud.model.dto.orekitCalc.GnssOrbitPropagateDTO;
import com.ht.cloud.model.dto.orekitCalc.SunVectorJ2000DTO;
import com.ht.cloud.model.dto.orekitCalc.TleWindowQueryDTO;
import com.ht.cloud.model.dto.ImagingAnalysisConditionDTO;
import com.ht.cloud.model.dto.ImagingBatchAnalysisConditionDTO;
import com.ht.cloud.model.dto.StationVisibilityAnalysisDTO;
import com.ht.cloud.model.vo.orekitCalc.EclipseCycleResultVO;
import com.ht.cloud.model.vo.orekitCalc.GnssOrbitPropagateVO;
import com.ht.cloud.model.vo.orekitCalc.SunVectorJ2000VO;
import com.ht.cloud.model.vo.orekitCalc.TleWindowItemVO;
import com.ht.cloud.service.IBTleService;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.utils.*;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.ht.cloud.utils.geojson.GeoToolsUtil;
import com.ht.cloud.utils.imaging.AreaVisibilityAnalysisUtil;
import com.ht.cloud.utils.imaging.FovUtil;
import com.sf.api.dto.space.PeriodNumberDTO;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.hipparchus.geometry.euclidean.threed.Rotation;
import org.hipparchus.geometry.euclidean.threed.RotationConvention;
import org.hipparchus.geometry.euclidean.threed.RotationOrder;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.hipparchus.util.FastMath;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.Polygon;

import org.orekit.attitudes.LofOffset;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.frames.LOFType;
import org.orekit.orbits.CartesianOrbit;
import org.orekit.propagation.analytical.KeplerianPropagator;
import org.orekit.time.AbsoluteDate;
import org.orekit.geometry.fov.DoubleDihedraFieldOfView;
import org.orekit.geometry.fov.FieldOfView;
import org.orekit.orbits.Orbit;
import org.orekit.propagation.analytical.tle.TLEPropagator;
import org.orekit.utils.Constants;
import org.orekit.utils.PVCoordinates;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;


/**
 * 轨道分析
 */
@Tag(name = "orekitController", description = "轨道分析相关的接口，包括测控分析、成像区域可见性分析等功能")
@Slf4j
@RestController
@RequestMapping("/orekit")
@SatPermission(apiDesc = "轨道分析", satellite = true)
public class OrekitController {

    @Autowired
    private PropagateController propagateController;

    @Autowired
    private IBTleService bTleService;

    /**
     * 测控分析可见性
     */
    @Operation(summary = "测控分析可见性", description = "分析卫星与地面站之间的可见性，包括测控和数传两种任务类型")
    @SatPermission(apiDesc = "测控分析可见性", satellite = true)
    @PostMapping("/analyseStationVisibility")
    public CommonResponse<List<StationVisibilityResult>> analyseStationVisibility(@RequestBody StationVisibilityAnalysisDTO analysisDTO) {
        /* 地面站校验 */
        List<BStation> stations = analysisDTO.getStations();
        if (stations.isEmpty()) {
            return CommonResponse.validateError("地面站分析目标不能为空！");
        }
        List<String> taskTypeCollection = new ArrayList<>() {{
            add("测控");
            add("数传");
        }};
        for (BStation station : stations) {
            String taskType = station.getTaskType();
            if (StrUtil.isBlank(taskType)) {
                return CommonResponse.error("存在任务类型为空的地面站分析目标！");
            }
            if (!taskTypeCollection.contains(taskType)) {
                return CommonResponse.error("存在任务类型不为 测控/数传 的地面站分析目标！");
            }
            Double minElevation = station.getMinElevation();
            if (minElevation == null) {
                return CommonResponse.error("存在最低仰角为空的地面站分析目标！");
            }
        }

        /* 获取合适的两行数 */
        Long satelliteId = analysisDTO.getSatelliteId();
        LocalDateTime startTime = analysisDTO.getStartTime();
        LocalDateTime endTime = analysisDTO.getEndTime();
        LocalDateTime middleTime = DateUtil.getMiddleTime(startTime, endTime);
        BTle closestTle = CacheManager.getClosestTle(satelliteId, middleTime);
        if (closestTle == null) {
            return CommonResponse.error(MessageFormat.format("卫星{0}找不到合适的两行", satelliteId));
        }

        /* 进行站点批量可见性分析 */
        int stationNum = stations.size();
        final CountDownLatch latch = new CountDownLatch(stationNum);
        List<StationVisibilityResult> stationVisibilityResults = new ArrayList<>();

        for (int i = 0; i < stationNum; i++) {
            int finalI = i;
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                try {
                    BStation station = stations.get(finalI);
                    String taskType = station.getTaskType();

                    /* 可见性分析 */
                    List<StationVisibilityResult> planList = new StationVisibilityAnalysisUtil().analysisStation(closestTle, station, startTime, endTime);

                    /* 去除因超出可见性分析时间，而缺少开始时间、结束时间的任务 */
                    Iterator<StationVisibilityResult> planIterator = planList.iterator();
                    while (planIterator.hasNext()) {
                        StationVisibilityResult next = planIterator.next();
                        if (next.getStartTime() == null || next.getEndTime() == null) {
                            planIterator.remove();
                        }
                        next.setTaskType(taskType);
                        next.setMinElevation(station.getMinElevation());
                        CommonResponse<Integer> response = propagateController.propagatePeriodNumber(new PeriodNumberDTO(satelliteId, next.getStartTime()) );
                        next.setPeriodNum(response.getInfo().toString());
                    }
                    stationVisibilityResults.addAll(planList);
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    latch.countDown();
                }
            });
        }
        ThreadUtil.safeAwait(latch, 60, TimeUnit.SECONDS);

        /* 站点可见性按分析结果按开始时间排序 */
        stationVisibilityResults.sort((v1, v2) -> CompareUtil.compare(v1.getStartTime(), v2.getStartTime()));
        return CommonResponse.success(stationVisibilityResults);
    }

    /**
     * 成像区域可见性分析
     */
    @Operation(summary = "成像区域可见性分析", description = "分析卫星对指定目标区域的成像可见性")
    @SatPermission(apiDesc = "成像区域可见性分析", satellite = true)
    @PostMapping("/analyseAreaVisibility")
    public CommonResponse<?> analyseAreaVisibility(@Valid @RequestBody ImagingAnalysisConditionDTO condition) {
        /* 卫星数据校验 */
        Long satelliteId = condition.getSatelliteId();
        BSatellite satellite = CacheManager.getSatellite(satelliteId);
        String satelliteCnName = satellite.getCnName();
        BSatellite.FovConfig fovConfig = satellite.getFovConfig();
        if (ObjectUtil.isNull(fovConfig)) {
            return CommonResponse.error(String.format("[%s]相机视场配置为空！", satelliteCnName));
        }

        /* 成像可见性分析 */
        Map<Long, List<ImagingVisibilityResult>> satIdVisibleDetailsMap = new HashMap<>();
        try {
            // 略微扩大范围，避免点目标分析失败
            LocalDateTime scheduledStartTime = condition.getScheduledStartTime().minusSeconds(5);
            LocalDateTime scheduledEndTime = condition.getScheduledEndTime().plusSeconds(5);
            LocalDateTime middleTime = DateUtil.getMiddleTime(scheduledStartTime, scheduledEndTime);
            BTle closestTle = CacheManager.getClosestTle(satelliteId, middleTime);
            if (closestTle == null) {
               throw new InvalidParamException(MessageFormat.format("卫星{0}在时间点{1}找不到最近两行！", satelliteId, DateUtil.formatByDefault(middleTime)));
            }
            Double yawAngle = condition.getYawAngle();
            List<ImagingVisibilityResult> visibleDetails = AreaVisibilityAnalysisUtil.analysis(
                    yawAngle, fovConfig.getVerticalHalfAngle(), fovConfig.getHorizontalHalfAngle(),
                    condition.getTarget(), closestTle,
                    scheduledStartTime, scheduledEndTime);
            satIdVisibleDetailsMap.put(satelliteId, visibleDetails);
        } catch (InvalidEventException e) {
            return CommonResponse.error(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
        }
        return CommonResponse.success(satIdVisibleDetailsMap);
    }

    /**
     * 成像区域可见性分析批量
     */
    @Operation(summary = "批量成像区域可见性分析", description = "批量分析多个目标的成像区域可见性")
    @SatPermission(apiDesc = "成像区域可见性分析批量", satellite = true)
    @PostMapping("/analyseAllYawAngleVisibilityBatch")
    public CommonResponse<?> analyseAllYawAngleVisibilityBatch(@Valid @RequestBody ImagingBatchAnalysisConditionDTO imagingBatchAnalysisConditionDTO) {
        Map<String, List<ImagingVisibilityResult>> targetVisibleDetailMap = new HashMap<>();
        CountDownLatch countDownLatch = new CountDownLatch(imagingBatchAnalysisConditionDTO.getAnalysiList().size());
        final String[] errorMsg = {null};
        for (ImagingAnalysisConditionDTO condition : imagingBatchAnalysisConditionDTO.getAnalysiList()) {
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                try {
                    List<ImagingVisibilityResult> imagingVisibilityResults = analyseAllYawAngleVisibility(condition);
                    targetVisibleDetailMap.put(condition.getKey(), imagingVisibilityResults);
                } catch (Exception e) {
                    e.printStackTrace();
                    errorMsg[0] = MessageFormat.format("{0}分析失败，原因为：{1}", JacksonUtil.toJsonString(condition), e.getMessage());
                } finally {
                    countDownLatch.countDown();
                }
            });
        }

        ThreadUtil.safeAwait(countDownLatch);
        if (StrUtil.isNotBlank(errorMsg[0])) {
            return CommonResponse.error(errorMsg[0]);
        }
        return CommonResponse.success(targetVisibleDetailMap);
    }

    /**
     * 成像区域可见性分析（内部方法）
     */
    public List<ImagingVisibilityResult> analyseAllYawAngleVisibility(@Valid @RequestBody ImagingAnalysisConditionDTO condition) {
        TimeInterval timer = DateUtil.timer();
        LocalDateTime scheduledStartTime = condition.getScheduledStartTime();
        LocalDateTime scheduledEndTime = condition.getScheduledEndTime();

        /* 卫星数据库成像配置与轨道校验 */
        Long satelliteId = condition.getSatelliteId();
        BSatellite satellite = CacheManager.getSatellite(satelliteId);
        BSatellite.FovConfig fovConfig = satellite.getFovConfig();
        if (ObjectUtil.isNull(fovConfig)) {
           throw new InvalidParamException(String.format("[%s]相机视场配置为空！", satellite.getCnName()));
        }

        /* 成像可见性分析 */
        List<ImagingVisibilityResult> visibleDetails = Collections.synchronizedList(new ArrayList<>());
        LocalDateTime tleMiddleTime = DateUtil.getMiddleTime(scheduledStartTime, scheduledEndTime);
        BTle closestTle = CacheManager.getClosestTle(satelliteId, tleMiddleTime);
        if (closestTle == null) {
           throw new InvalidParamException(String.format("[%s]找不到对应的两行数！", satellite.getCnName()));
        }
        int orbitalPeriodSec = (int) Math.ceil(DateUtil.nanosToSeconds(closestTle.getOrbitalPeriod()));
        List<LocalDateTime[]> splits = DateUtil.splitBySecond(scheduledStartTime, scheduledEndTime, orbitalPeriodSec);
        CountDownLatch countDownLatch = new CountDownLatch(splits.size());
        for (LocalDateTime[] split : splits) {
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                try {
                    LocalDateTime middleTime = DateUtil.getMiddleTime(split[0], split[1]);
                    BTle middleTle = CacheManager.getClosestTle(satelliteId, middleTime);
                    visibleDetails.addAll(AreaVisibilityAnalysisUtil.analysisAllYawAngle(
                            fovConfig.getMaxYawAngle(),
                            fovConfig.getVerticalHalfAngle(),
                            fovConfig.getHorizontalHalfAngle(),
                            condition.getTarget(),
                            middleTle,
                            split[0],
                            split[1]));
                } catch (Exception e) {
                    e.printStackTrace();
                   throw new InvalidParamException(String.format("成像任务规划失败，原因为：%s", e.getMessage()));
                } finally {
                    countDownLatch.countDown();
                }
            });
        }
        ThreadUtil.safeAwait(countDownLatch, 240, TimeUnit.SECONDS);
        visibleDetails.sort((v1, v2) -> CompareUtil.compare(v1.getStartTime(), v2.getStartTime()));
        log.info("粗分析结束，耗时{}ms", timer.intervalMs());
        return visibleDetails;
    }

    /**
     * 获取某时间段内卫星视场轨迹
     */
    @Operation(summary = "获取卫星视场轨迹", description = "获取指定时间段内卫星的视场轨迹数据")
    @SatPermission(apiDesc = "获取某时间段内卫星视场轨迹", satellite = true)
    @PostMapping("/analyseFovTrack")
    public CommonResponse<?> analyseFovTrack(@RequestBody ImagingAnalysisConditionDTO condition) {
        /* 卫星数据校验 */
        Long satelliteId = condition.getSatelliteId();
        BSatellite satellite = CacheManager.getSatellite(satelliteId);
        String satelliteCnName = satellite.getCnName();
        BSatellite.FovConfig fovConfig = satellite.getFovConfig();
        if (ObjectUtil.isNull(fovConfig)) {
            return CommonResponse.error(String.format("[%s]相机视场配置为空！", satelliteCnName));
        }

        /* 卫星可见轨迹分析 */
        LocalDateTime scheduledStartTime = condition.getScheduledStartTime();
        LocalDateTime scheduledEndTime = condition.getScheduledEndTime();
        LocalDateTime middleTime = DateUtil.getMiddleTime(scheduledStartTime, scheduledEndTime);
        BTle closestTle = CacheManager.getClosestTle(satelliteId, middleTime);
        if (closestTle == null) {
           throw new InvalidParamException(MessageFormat.format("卫星{0}在时间点{1}找不到最近两行！", satelliteId, DateUtil.formatByDefault(middleTime)));
        }
        try {
            Geometry footprintGeometry = FovUtil.calculateFovFootprintGeometry(
                    condition.getYawAngle(),
                    fovConfig.getVerticalHalfAngle(), fovConfig.getHorizontalHalfAngle(),
                    closestTle, scheduledStartTime, scheduledEndTime);
            return CommonResponse.success(GeoToolsUtil.toFeatureGeoJson(footprintGeometry));
        } catch (Exception e) {
            e.printStackTrace();
            return CommonResponse.error("卫星视场获取失败，原因为：" + e.getMessage());
        }
    }

    /**
     * 分析卫星对目标区域的可见侧摆角范围
     */
    @Operation(summary = "分析可见侧摆角范围", description = "分析卫星对目标区域的可见侧摆角范围")
    @SatPermission(apiDesc = "分析卫星对目标区域的可见侧摆角范围", satellite = true)
    @PostMapping("/analyseYawAngleRange")
    public CommonResponse<?> analyseYawAngleRange(@Valid @RequestBody ImagingAnalysisConditionDTO condition) throws IOException {
        Long satelliteId = condition.getSatelliteId();
        BSatellite satellite = CacheManager.getSatellite(satelliteId);
        BSatellite.FovConfig fovConfig = satellite.getFovConfig();
        if (ObjectUtil.isNull(fovConfig)) {
            return CommonResponse.error(String.format("[%s]相机视场配置为空！", satellite.getCnName()));
        }

        // 获取成像目标区域
        Polygon target = GeoToolsUtil.readUniquePolygon(condition.getTarget());

        // 时间扩充范围
        LocalDateTime scheduledStartTime = condition.getScheduledStartTime();
        LocalDateTime scheduledEndTime = condition.getScheduledEndTime();
        LocalDateTime middleTime = DateUtil.getMiddleTime(scheduledStartTime, scheduledEndTime);
        BTle closestTle = CacheManager.getClosestTle(satelliteId, middleTime);
        if (closestTle == null) {
           throw new InvalidParamException(MessageFormat.format("卫星{0}在时间点{1}找不到最近两行！", satelliteId, DateUtil.formatByDefault(middleTime)));
        }

        // 获取初始轨道
        TLE tle = new TLE(closestTle.getTleLine1(), closestTle.getTleLine2());
        TLEPropagator tlePropagator = TLEPropagator.selectExtrapolator(tle);
        Orbit initialOrbit = tlePropagator.propagate(AbsoluteDateUtil.utc8ToAbsoluteDate(scheduledStartTime)).getOrbit();

        // 设置成像视场
        Double horizontalHalfAngle = fovConfig.getHorizontalHalfAngle();
        FieldOfView fov = new DoubleDihedraFieldOfView(Vector3D.PLUS_K,
                Vector3D.PLUS_I, FastMath.toRadians(fovConfig.getVerticalHalfAngle()),
                Vector3D.PLUS_J, FastMath.toRadians(horizontalHalfAngle),
                0.0);

        double maxCheck = tle.calculateMaxCheckInterval(horizontalHalfAngle);
        int maxYawAngle = (int) Math.ceil(fovConfig.getMaxYawAngle());
        int resultNum = (maxYawAngle << 1) + 1;
        List<Integer> visibleYawAngles = Collections.synchronizedList(new ArrayList<>(resultNum));
        CountDownLatch countDownLatch = new CountDownLatch(resultNum);
        for (int yawAngle = -maxYawAngle; yawAngle <= maxYawAngle; yawAngle++) {
            int finalYawAngle = yawAngle;
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                try {
                    // 设置卫星姿态与侧摆角
                    LofOffset attitudeProvider = new LofOffset(initialOrbit.getFrame(),
                            LOFType.VVLH,
                            RotationOrder.XYZ,
                            FastMath.toRadians(finalYawAngle), // 飞行方向偏转，侧摆角
                            0.0,
                            0.0);

                    // 分析各侧摆角的卫星视场轨迹
                    Geometry footprintGeometry = FovUtil.calculateFovFootprintGeometry(
                            initialOrbit, attitudeProvider, fov,
                            scheduledStartTime, scheduledEndTime, maxCheck);

                    // 计算是否存在重合
                    if (footprintGeometry.intersects(target)) {
                        visibleYawAngles.add(finalYawAngle);
                    }
                } finally {
                    countDownLatch.countDown();
                }
            });
        }

        try {
            countDownLatch.await();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        List<Integer> sortedVisibleYawAngles = visibleYawAngles.stream()
                .sorted(Comparator.comparing(e -> e))
                .toList();
        return CommonResponse.success(ArrayUtil.getContinuousRange(sortedVisibleYawAngles.toArray(new Integer[0])));
    }

    /**
     * 查询卫星地影周期
     * 返回每圈的起止时间及理论阳照时长，供能量平衡算法使用。
     * periodCount 为 null 时返回查询时间段内所有完整圈次；不为 null 时取最新的 N 圈。
     */
    @Operation(summary = "查询卫星地影周期", description = "计算指定时间段内卫星各圈的地影进出时间及阳照时长，返回轨道切片列表")
    @SatPermission(apiDesc = "查询卫星地影周期", satellite = true)
    @PostMapping("/calculateEclipseCycles")
    public CommonResponse<EclipseCycleResultVO> calculateEclipseCycles(@Valid @RequestBody EclipseCycleQueryDTO dto) {
        Long satelliteId = dto.getSatelliteId();
        LocalDateTime startTime = dto.getStartTime();
        LocalDateTime endTime = dto.getEndTime();
        Integer periodCount = dto.getPeriodCount();

        LocalDateTime middleTime = DateUtil.getMiddleTime(startTime, endTime);
        BTle closestTle = CacheManager.getClosestTle(satelliteId, middleTime);
        if (closestTle == null) {
            return CommonResponse.error(MessageFormat.format("卫星{0}找不到合适的两行", satelliteId));
        }

        TLE tle = new TLE(closestTle.getTleLine1(), closestTle.getTleLine2());
        AbsoluteDate startDate = AbsoluteDateUtil.utc8ToAbsoluteDate(startTime);
        AbsoluteDate endDate = AbsoluteDateUtil.utc8ToAbsoluteDate(endTime);

        List<OrekitUtil.EclipseCycle> cycles = OrekitUtil.calculateSatelliteEclipseCycles(tle, startDate, endDate);

        // 过滤出进影和出影均有记录的完整圈次（Orekit 已按时间正序返回）
        List<OrekitUtil.EclipseCycle> completeCycles = cycles.stream()
                .filter(c -> c.enterShadowLocal != null && c.exitShadowLocal != null)
                .collect(java.util.stream.Collectors.toList());

        // periodCount 不为 null 时，从最新数据往前取指定圈次
        if (periodCount != null && periodCount > 0 && completeCycles.size() > periodCount) {
            completeCycles = completeCycles.subList(completeCycles.size() - periodCount, completeCycles.size());
        }

        if (completeCycles.isEmpty()) {
//            return CommonResponse.error("在指定时间段内未找到完整的卫星地影数据");
            log.info("在指定时间段内未找到完整的卫星地影数据：卫星ID={}，起始时间={}，结束时间={}", satelliteId, startTime, endTime);
            return CommonResponse.success(new EclipseCycleResultVO());
        }

        // 构建轨道切片：
        //   第 i 圈起点 = 第 i-1 圈出影时间（第 0 圈起点为查询起始时间）
        //   第 i 圈终点 = 第 i 圈出影时间
        //   理论阳照秒数 = 起点 → 本圈进影 的时长（取非负值）
        List<EclipseCycleResultVO.OrbitSliceVO> orbitSlices = new ArrayList<>();
        for (int i = 0; i < completeCycles.size(); i++) {
            OrekitUtil.EclipseCycle cycle = completeCycles.get(i);
            LocalDateTime orbitStart = (i == 0) ? startTime : completeCycles.get(i - 1).exitShadowLocal;
            LocalDateTime orbitEnd = cycle.exitShadowLocal;
            long sunlitSeconds = Math.max(0,
                    java.time.Duration.between(orbitStart, cycle.enterShadowLocal).getSeconds());

            EclipseCycleResultVO.OrbitSliceVO slice = new EclipseCycleResultVO.OrbitSliceVO();
            slice.setOrbitNo(i + 1);
            slice.setStart(orbitStart);
            slice.setEnd(orbitEnd);
            slice.setTheoreticalSunlitSeconds(sunlitSeconds);
            orbitSlices.add(slice);
        }

        LocalDateTime earliestEnterShadow = completeCycles.stream()
                .map(c -> c.enterShadowLocal).min(LocalDateTime::compareTo).orElse(null);
        LocalDateTime latestExitShadow = completeCycles.stream()
                .map(c -> c.exitShadowLocal).max(LocalDateTime::compareTo).orElse(null);

        EclipseCycleResultVO vo = new EclipseCycleResultVO();
        vo.setEarliestEnterShadow(earliestEnterShadow);
        vo.setLatestExitShadow(latestExitShadow);
        vo.setOrbitSlices(orbitSlices);
        return CommonResponse.success(vo);
    }

    /**
     * GNSS 轨道递推误差批量计算
     * <p>
     * 接收多组 GNSS 递推请求，内部使用虚拟线程并行计算，按入参顺序返回等长结果列表。
     * 单组计算失败时对应位置返回 null（不影响其余结果）。
     * </p>
     */
    @Operation(summary = "GNSS轨道递推误差批量计算", description = "批量将前一时刻GNSS递推至当前时刻，返回轨道姿态误差欧拉角列表，供星上异常定位算法使用")
    @SatPermission(apiDesc = "GNSS轨道递推误差批量计算", satellite = false)
    @PostMapping("/propagateGnssOrbitErrorBatch")
    public CommonResponse<List<GnssOrbitPropagateVO>> propagateGnssOrbitErrorBatch(@RequestBody List<GnssOrbitPropagateDTO> dtoList) {
        if (dtoList == null || dtoList.isEmpty()) {
            return CommonResponse.success(Collections.emptyList());
        }
        int size = dtoList.size();
        List<GnssOrbitPropagateVO> results = Collections.synchronizedList(
                new ArrayList<>(Arrays.asList(new GnssOrbitPropagateVO[size])));
        CountDownLatch latch = new CountDownLatch(size);
        for (int i = 0; i < size; i++) {
            final int idx = i;
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                try {
                    CommonResponse<GnssOrbitPropagateVO> resp = propagateGnssOrbitError(dtoList.get(idx));
                    if (resp != null && resp.getInfo() != null) {
                        results.set(idx, resp.getInfo());
                    }
                } catch (Exception e) {
                    log.error("批量GNSS递推第{}条计算异常：{}", idx, e.getMessage(), e);
                } finally {
                    latch.countDown();
                }
            });
        }
        ThreadUtil.safeAwait(latch, 120, TimeUnit.SECONDS);
        return CommonResponse.success(results);
    }

    /**
     * GNSS 轨道递推误差计算
     * <p>
     * 将上一有效时刻的 GNSS 位置/速度（ECI坐标系）使用开普勒传播器递推到当前时刻，
     * 将递推结果与当前实测 GNSS 位置/速度各自转换为轨道参考系（LVLH）四元数（Qoi_pk / Qoi_k），
     * 计算误差四元数并以欧拉角（123转序，单位：°）返回，供星上异常定位算法（模块四）判断轨道数据是否异常。
     * </p>
     */
    @Operation(summary = "GNSS轨道递推误差计算", description = "将前一时刻GNSS递推至当前时刻，返回轨道姿态误差欧拉角，供星上异常定位算法使用")
    @SatPermission(apiDesc = "GNSS轨道递推误差计算", satellite = false)
    @PostMapping("/propagateGnssOrbitError")
    public CommonResponse<GnssOrbitPropagateVO> propagateGnssOrbitError(@RequestBody GnssOrbitPropagateDTO dto) {
        try {
            Frame eci = FramesFactory.getEME2000();

            // 以 J2000 纪元为参考，上一时刻设为 t=0，当前时刻 t=propagateSeconds
            AbsoluteDate t0 = AbsoluteDate.J2000_EPOCH;
            AbsoluteDate t1 = t0.shiftedBy(dto.getPropagateSeconds());

            // 构造上一时刻轨道并递推到当前时刻
            PVCoordinates prevPV = new PVCoordinates(
                    new Vector3D(dto.getPrevPosX(), dto.getPrevPosY(), dto.getPrevPosZ()),
                    new Vector3D(dto.getPrevVelX(), dto.getPrevVelY(), dto.getPrevVelZ()));
            CartesianOrbit prevOrbit = new CartesianOrbit(prevPV, eci, t0, Constants.WGS84_EARTH_MU);
            KeplerianPropagator propagator = new KeplerianPropagator(prevOrbit);
            PVCoordinates propagatedPV = propagator.propagate(t1).getPVCoordinates(eci);

            // 当前时刻实测 PV
            PVCoordinates currPV = new PVCoordinates(
                    new Vector3D(dto.getCurrPosX(), dto.getCurrPosY(), dto.getCurrPosZ()),
                    new Vector3D(dto.getCurrVelX(), dto.getCurrVelY(), dto.getCurrVelZ()));

            // 计算误差四元数并转欧拉角（123转序）
            Rotation qOiPk = pvToLvlhRotation(propagatedPV);
            Rotation qOiK  = pvToLvlhRotation(currPV);
            Rotation qError = qOiPk.revert().compose(qOiK, RotationConvention.VECTOR_OPERATOR);
            double[] anglesRad = qError.getAngles(RotationOrder.XYZ, RotationConvention.VECTOR_OPERATOR);

            GnssOrbitPropagateVO result = new GnssOrbitPropagateVO(
                    FastMath.toDegrees(anglesRad[0]),
                    FastMath.toDegrees(anglesRad[1]),
                    FastMath.toDegrees(anglesRad[2]));
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("GNSS轨道递推误差计算异常：{}", e.getMessage(), e);
            return CommonResponse.error("GNSS轨道递推误差计算异常：" + e.getMessage());
        }
    }

    /**
     * 查询卫星指定月份的地影时间窗口列表。
     * <p>
     * 逻辑说明：
     * 1. 根据入参年月日确定上个月的最后一周时间范围（上月最后一天往前推6天至最后一天）。
     * 2. 在该时间范围内查询 tle_time 最晚的一条 TLE。
     * 3. 以当月1日00:00:00为开始时间，开始时间+35天为结束时间执行地影周期计算。
     * 4. 返回每段地影的序号、进影时间（Start Time LCLG）、出影时间（Stop Time LCLG）及持续分钟数。
     * </p>
     */
    @Operation(summary = "查询卫星月度地影时间窗口",
               description = "取上月最后一周最新TLE，计算当月1日起35天内的地影进出时间窗口列表")
    @SatPermission(apiDesc = "查询卫星月度地影时间窗口", satellite = false)
    @PostMapping("/queryTleEclipseWindows")
    public CommonResponse<List<TleWindowItemVO>> queryTleEclipseWindows(@Valid @RequestBody TleWindowQueryDTO dto) {
        Long satelliteId = dto.getSatelliteId();
        YearMonth yearMonth = YearMonth.from(dto.getDate());

        /* 计算上个月最后一周的时间范围 */
        YearMonth prevYearMonth = yearMonth.minusMonths(1);
        LocalDate lastDayOfPrevMonth = prevYearMonth.atEndOfMonth();
        LocalDate lastWeekStart = lastDayOfPrevMonth.minusDays(6);
        LocalDateTime rangeStart = lastWeekStart.atStartOfDay();
        LocalDateTime rangeEnd = lastDayOfPrevMonth.atTime(23, 59, 59, 999999);

        /* 查询上月最后一周中 tle_time 最晚的一条 TLE */
        BTle bTle = bTleService.getLastTleInTimeRange(satelliteId, rangeStart, rangeEnd);
        if (bTle == null) {
            return CommonResponse.error(MessageFormat.format(
                    "当前卫星在{0}年{1}月最后一周内未找到可用TLE，请检查数据是否完整",
                    prevYearMonth.getYear(), prevYearMonth.getMonthValue()));
        }

        /* 计算分析时间段：当月1日 ~ 1日+35天 */
        LocalDateTime startTime = yearMonth.atDay(1).atStartOfDay();
        LocalDateTime endTime = startTime.plusDays(35);

/*        log.info("查询卫星{}月度地影窗口，使用TLE时间={}，分析范围=[{}, {}]",
                satelliteId, bTle.getTleTime(), startTime, endTime);*/

        /* 执行地影周期计算 */
        TLE tle = new TLE(bTle.getTleLine1(), bTle.getTleLine2());
        AbsoluteDate startDate = AbsoluteDateUtil.utc8ToAbsoluteDate(startTime);
        AbsoluteDate endDate = AbsoluteDateUtil.utc8ToAbsoluteDate(endTime);
        List<OrekitUtil.EclipseCycle> cycles = OrekitUtil.calculateSatelliteEclipseCycles(tle, startDate, endDate);

        /* 过滤完整周期并组装VO */
        List<TleWindowItemVO> result = new ArrayList<>();
        int index = 1;
        for (OrekitUtil.EclipseCycle cycle : cycles) {
            if (cycle.enterShadowLocal == null || cycle.exitShadowLocal == null) {
                continue;
            }
            long durationSeconds = java.time.Duration.between(cycle.enterShadowLocal, cycle.exitShadowLocal).getSeconds();
            double durationMin = Math.round(durationSeconds / 60.0 * 100.0) / 100.0;
            result.add(new TleWindowItemVO(index++, cycle.enterShadowLocal, cycle.exitShadowLocal, durationMin));
        }

        return CommonResponse.success(result);
    }

    /**
     * 批量计算指定时刻列表在 J2000（EME2000）坐标系下的太阳方向单位矢量
     * <p>
     * 供太敏数据交叉诊断算法步骤2使用：根据星上时间 t 获取 Si（太阳矢量在 J2000 下的描述），
     * 再由姿态四元数旋转到本体系得到 Sbi。
     * 内部使用虚拟线程并行计算，按入参顺序返回等长结果列表；单条失败时对应元素为 null。
     * </p>
     */
    @Operation(summary = "批量获取J2000太阳方向矢量", description = "按输入时刻批量计算EME2000坐标系下地球到太阳的归一化单位方向矢量，供太敏诊断算法使用")
    @SatPermission(apiDesc = "批量获取J2000太阳方向矢量", satellite = false)
    @PostMapping("/getSunVectorJ2000Batch")
    public CommonResponse<List<SunVectorJ2000VO>> getSunVectorJ2000Batch(@RequestBody List<SunVectorJ2000DTO> dtoList) {
        if (dtoList == null || dtoList.isEmpty()) {
            return CommonResponse.success(Collections.emptyList());
        }
        int size = dtoList.size();
        List<SunVectorJ2000VO> results = Collections.synchronizedList(
                new ArrayList<>(Arrays.asList(new SunVectorJ2000VO[size])));
        CountDownLatch latch = new CountDownLatch(size);
        for (int i = 0; i < size; i++) {
            final int idx = i;
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                try {
                    SunVectorJ2000DTO dto = dtoList.get(idx);
                    if (dto != null && dto.getTime() != null) {
                        AbsoluteDate date = AbsoluteDateUtil.utc8ToAbsoluteDate(dto.getTime());
                        Frame j2000 = FramesFactory.getEME2000();
                        org.orekit.bodies.CelestialBody earth = org.orekit.bodies.CelestialBodyFactory.getEarth();
                        org.orekit.bodies.CelestialBody sun   = org.orekit.bodies.CelestialBodyFactory.getSun();
                        Vector3D earthPos = earth.getPVCoordinates(date, j2000).getPosition();
                        Vector3D sunPos   = sun.getPVCoordinates(date, j2000).getPosition();
                        Vector3D dir = sunPos.subtract(earthPos).normalize();
                        results.set(idx, new SunVectorJ2000VO(dir.getX(), dir.getY(), dir.getZ()));
                    }
                } catch (Exception e) {
                    log.error("批量获取J2000太阳矢量第{}条计算异常：{}", idx, e.getMessage(), e);
                } finally {
                    latch.countDown();
                }
            });
        }
        ThreadUtil.safeAwait(latch, 60, TimeUnit.SECONDS);
        return CommonResponse.success(results);
    }

    /**
     * 将 ECI 下的 PVCoordinates 转换为 LVLH 轨道参考系相对于 ECI 的旋转（Qoi）。
     * <p>
     * LVLH 定义：
     *   Z 轴：指向地心方向（-r_hat）
     *   Y 轴：轨道负法向（-(r×v)/|r×v|）
     *   X 轴：沿速度方向（Y × Z）
     * </p>
     */
    private static Rotation pvToLvlhRotation(PVCoordinates pv) {
        Vector3D r = pv.getPosition();
        Vector3D v = pv.getVelocity();
        // 轨道法向（角动量方向）
        Vector3D hVec = r.crossProduct(v).normalize();
        // 径向单位矢量（星到地心方向取反得到地心指向星）
        Vector3D rHat = r.normalize();
        // LVLH 三轴
        Vector3D zLvlh = rHat.negate();           // 指向地心
        Vector3D yLvlh = hVec.negate();            // 轨道负法向
        Vector3D xLvlh = yLvlh.crossProduct(zLvlh).normalize(); // 沿速度方向
        // 构造从 ECI 到 LVLH 的旋转（行向量为 LVLH 轴在 ECI 中的坐标）
        double[][] matrix = {
            {xLvlh.getX(), xLvlh.getY(), xLvlh.getZ()},
            {yLvlh.getX(), yLvlh.getY(), yLvlh.getZ()},
            {zLvlh.getX(), zLvlh.getY(), zLvlh.getZ()}
        };
        // revert() 取逆 → 得到从 LVLH 到 ECI 的旋转，即 Qoi
        return new Rotation(matrix, 1e-6).revert();
    }
}
