package com.ht.cloud.utils.imaging;

import com.ht.cloud.exceptions.InvalidEventException;
import com.ht.cloud.model.bo.geo.ImagingVisibilityResult;
import com.ht.cloud.model.bo.geo.Location;
import com.ht.cloud.model.bo.geo.PointSolarInfo;
import com.ht.cloud.model.bo.geo.TLE;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.utils.OpenWeatherUtil;
import com.ht.cloud.utils.OrekitUtil;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.ht.cloud.utils.geojson.GeoToolsUtil;
import com.sf.core.exception.InvalidParamException;
import lombok.extern.slf4j.Slf4j;
import org.geotools.api.feature.simple.SimpleFeature;
import org.hipparchus.geometry.euclidean.threed.RotationOrder;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.hipparchus.geometry.spherical.twod.S2Point;
import org.hipparchus.geometry.spherical.twod.SphericalPolygonsSet;
import org.hipparchus.util.FastMath;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;
import org.orekit.attitudes.AttitudeProvider;
import org.orekit.attitudes.LofOffset;
import org.orekit.frames.LOFType;
import org.orekit.geometry.fov.DoubleDihedraFieldOfView;
import org.orekit.geometry.fov.FieldOfView;
import org.orekit.orbits.Orbit;
import org.orekit.propagation.Propagator;
import org.orekit.propagation.analytical.EcksteinHechlerPropagator;
import org.orekit.propagation.analytical.tle.TLEPropagator;
import org.orekit.propagation.events.AbstractDetector;
import org.orekit.propagation.events.EventsLogger;
import org.orekit.propagation.events.FootprintOverlapDetector;
import org.orekit.propagation.events.handlers.ContinueOnEvent;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.Constants;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: 成像区域可见性分析工具类
 * @author: JiachengLai
 * @create: 2021-09-14
 **/

@Slf4j
public class AreaVisibilityAnalysisUtil {
    /**
     * 目标区域全侧摆角可见性分析
     *
     * @param maxYawAngle         最大侧摆角
     * @param verticalHalfAngle   垂直半视场角
     * @param horizontalHalfAngle 水平半视场角
     * @param geoJson             成像目标的GeoJson
     * @param bTle                两行数
     * @param startTime           预计开始时间（UTC+8）
     * @param endTime             预计结束时间（UTC+8）
     */
    public static List<ImagingVisibilityResult> analysisAllYawAngle(
            Double maxYawAngle, Double verticalHalfAngle, Double horizontalHalfAngle,
            String geoJson, BTle bTle,
            LocalDateTime startTime, LocalDateTime endTime) throws InvalidEventException, IOException {
        verticalHalfAngle = verticalHalfAngle + maxYawAngle;
        List<ImagingVisibilityResult> roughDetails = analysis(0.0, verticalHalfAngle, horizontalHalfAngle, geoJson, bTle, startTime, endTime);
        return roughDetails.stream()
                .sorted(Comparator.comparing(ImagingVisibilityResult::getStartTime))
                .toList();
    }

    /**
     * @param yawAngle            侧摆角
     * @param verticalHalfAngle   垂直半视场角
     * @param horizontalHalfAngle 水平半视场角
     * @param geoJson             成像目标的GeoJson
     * @param bTle                两行数
     * @param startTime           预计开始时间（UTC+8）
     * @param endTime             预计结束时间（UTC+8）
     */
    public static List<ImagingVisibilityResult> analysis(
            Double yawAngle, Double verticalHalfAngle, Double horizontalHalfAngle,
            String geoJson, BTle bTle,
            LocalDateTime startTime, LocalDateTime endTime) throws InvalidEventException, IOException {
        TLE tle = new TLE(bTle);
        TLEPropagator tlePropagator = TLEPropagator.selectExtrapolator(tle);
        AbsoluteDate absoluteStartDate = AbsoluteDateUtil.utc8ToAbsoluteDate(startTime);
        Orbit initialOrbit = tlePropagator.propagate(absoluteStartDate).getOrbit();

        Propagator propagator = new EcksteinHechlerPropagator(
                initialOrbit,
                Constants.EIGEN5C_EARTH_EQUATORIAL_RADIUS,
                Constants.EIGEN5C_EARTH_MU,
                Constants.EIGEN5C_EARTH_C20,
                Constants.EIGEN5C_EARTH_C30,
                Constants.EIGEN5C_EARTH_C40,
                Constants.EIGEN5C_EARTH_C50,
                Constants.EIGEN5C_EARTH_C60);

        /* 姿态与侧摆角设置 */
        LofOffset attitudeProvider = new LofOffset(initialOrbit.getFrame(),
                LOFType.VVLH,
                RotationOrder.XYZ,
                FastMath.toRadians(yawAngle), // 飞行方向偏转，侧摆角
                0.0,
                0.0);
        propagator.setAttitudeProvider(attitudeProvider);

        /* 设置可见性分析目标点 */
        SimpleFeature simpleFeature = GeoToolsUtil.readFeature(geoJson);
        final SphericalPolygonsSet targetPolygonsSet = buildSphericalPolygonsSet(simpleFeature);
        if (targetPolygonsSet == null) {
           throw new InvalidParamException("卫星可见性分析目标区域为空！");
        }

        /* 设定成像视场 */
        FieldOfView fov = new DoubleDihedraFieldOfView(
                Vector3D.PLUS_K,
                Vector3D.PLUS_I, FastMath.toRadians(verticalHalfAngle),
                Vector3D.PLUS_J, FastMath.toRadians(horizontalHalfAngle),
                0.0);

        /* 连续检查卫星视场与目标区域重叠情况之间的最大时间间隔，根据沿卫星飞行方向视场大小/卫星飞行速度(m/s)计算合适的maxCheck */
        // 计算轨道高度
        double orbitHeight = tle.getOrbitalAltitudeAtTleTime(); // 轨道高度，以米为单位
        // 计算卫星轨道速度（单位：米/秒）
        double orbitalVelocityMps = tle.calculateOrbitalVelocity();
        // 计算沿卫星飞行方向的视场宽度（单位：米）
        double horizontalFovWidthMeters = 2 * orbitHeight * Math.tan(FastMath.toRadians(horizontalHalfAngle));
        // maxCheck是在任意两次事件检查之间的最大时间间隔
        double maxCheck = horizontalFovWidthMeters / orbitalVelocityMps;

        /*
         * samplingStep应该小于newMaxCheck乘以卫星的移动速度
         * 假设卫星的移动速度是v米/秒，newMaxCheck是t秒。那么，在t秒内，卫星最多移动v*t米。为了确保在这段时间内卫星视场的任何部分都至少被检查一次，samplingStep应小于v*t。
         * 这样可以保证即使卫星在newMaxCheck时间间隔内移动了最大距离，通过采样点也能检测到视场内发生的任何重要变化。
         * 如果samplingStep大于v*t，那么在连续的检查间隔之间，卫星可能已经移动到了一个新的位置，而这个新位置上的目标区域尚未被采样点覆盖，导致可能错过视场与目标区域的重叠事件。
         * */
        double samplingStep = maxCheck * orbitalVelocityMps / 2.0;

        /* 初始化Detector */
        // 收敛阈值是指算法在确定覆盖重叠事件的起始和结束时间时，接受的最小时间差异。目前程序接受与真实可见时间正负0.1秒的差值
        final double THRESHOLD = 0.1;
        final FootprintOverlapDetector detector = new FootprintOverlapDetector(fov, OrekitUtil.getSimpleEopEarthModel(), targetPolygonsSet, samplingStep)
                .withMaxCheck(maxCheck)
                .withThreshold(THRESHOLD)
                .withMaxIter(AbstractDetector.DEFAULT_MAX_ITER)
                .withHandler(new ContinueOnEvent());

        /* 从初始日期推演到最终日期 */
        final EventsLogger logger = new EventsLogger();
        propagator.addEventDetector(logger.monitorDetector(detector));
        propagator.propagate(absoluteStartDate, AbsoluteDateUtil.utc8ToAbsoluteDate(endTime));

        /* 获取目标点的可见性详情 */
        List<EventsLogger.LoggedEvent> events = logger.getLoggedEvents();
        /* 对Events进行校验，判断events是否成对出现 */
        boolean startFlag = false;
        for (EventsLogger.LoggedEvent current : events) {
            if (!startFlag && !current.isIncreasing()) {
                startFlag = true;
                continue;
            }
            if (startFlag && current.isIncreasing()) {
                startFlag = false;
                continue;
            }
            /* 无进入成像目标区域事件，但却有出成像目标区域事件 */
            if (!startFlag && current.isIncreasing()) {
                /* 移除当前的event */
                // iterator.remove();
                throw new InvalidEventException("预计开始时间在成像目标可见范围内，建议预计开始时间向前推移30分钟，再进行分析！");
            }
            /*  无出成像目标区域事件，但却有进入成像目标区域事件  */
            if (startFlag && !current.isIncreasing()) {
                /* 移除当前的event */
                // iterator.remove();
                throw new InvalidEventException("预计结束时间在成像目标可见范围内，建议预计结束时间向后推移30分钟，再进行分析！");
            }
        }

        /* 对Event进行处理 */
        return buildImagingVisibilityResults(tle, initialOrbit, attitudeProvider, fov, maxCheck, events);
    }

    /**
     * 生成卫星成像可见性结果
     */
    private static List<ImagingVisibilityResult> buildImagingVisibilityResults(TLE tle,
                                                                               Orbit initialOrbit, AttitudeProvider attitudeProvider, FieldOfView fov,
                                                                               Double maxCheck,
                                                                               List<EventsLogger.LoggedEvent> events) {
        List<ImagingVisibilityResult> visibleDetails = new ArrayList<>();
        ImagingVisibilityResult visibilityResult = null;
        for (int i = 0; i < events.size(); i++) {
            EventsLogger.LoggedEvent currentEvent = events.get(i);
            /* 获取当前时间 */
            AbsoluteDate currentDate = currentEvent.getState().getDate();
            LocalDateTime eventTime = AbsoluteDateUtil.toUTC8LocaldateTime(currentDate);
            Polygon fovSimpleFeature = FovUtil.calculateFovGeometry(currentEvent.getState(), fov);
            if (i % 2 == 0) {
                visibilityResult = new ImagingVisibilityResult();
                visibilityResult.setStartTime(eventTime);
                visibilityResult.setStartAreaGeometry(fovSimpleFeature);
            } else {
                LocalDateTime startTime = visibilityResult.getStartTime();
                visibilityResult.setEndTime(eventTime);
                visibilityResult.setDuration(Duration.between(startTime, eventTime).getSeconds());
                visibilityResult.setEndAreaGeometry(fovSimpleFeature);
                visibilityResult.setVisibleAreaGeometry(FovUtil.calculateFovFootprintGeometry(initialOrbit, attitudeProvider, fov, startTime, eventTime, maxCheck));
                visibilityResult.setAscendingFlag(tle.calculateAscendingFlag(eventTime));

                /* 获取区域中心点 */
                Point centroid = visibilityResult.getVisibleAreaGeometry().getCentroid();
                try {
                    OpenWeatherUtil.CloudData cloudData = OpenWeatherUtil.getCloudData(startTime, centroid.getY(), centroid.getX());
                    visibilityResult.setCloudData(cloudData);
                } catch (Exception e) {
                    log.error("云量数据获取失败！", e);
                    visibilityResult.setCloudData(null);
                }

                Location location = new Location(false, centroid.getX(), centroid.getY(), 0);
                PointSolarInfo solarInfo = OrekitUtil.getSolarInfo(startTime.minusHours(8), location);
                visibilityResult.setPointSolarInfo(solarInfo);
                visibleDetails.add(visibilityResult);
            }
        }
        return visibleDetails;
    }

    /**
     * 从feature中解析多边形特征并构建SphericalPolygonsSet对象。
     *
     * @param feature 包含GeoJSON特征的Feature
     * @return SphericalPolygonsSet对象，表示解析的地理特征
     */
    public static SphericalPolygonsSet buildSphericalPolygonsSet(SimpleFeature feature) {
        if (feature.getDefaultGeometry() instanceof Polygon polygon) {
            // coordinates[i].x为经度，coordinates[i].y为纬度
            Coordinate[] coordinates = polygon.getExteriorRing().getCoordinates();

            // 构建SphericalPolygonsSet
            return buildSphericalPolygonsSet(coordinates);
        }
        return null; // 如果没有成功解析任何多边形，则返回null
    }

    /**
     * 将地理坐标数组转换为SphericalPolygonsSet对象。
     * 每个坐标点被转换为S2Point对象，这些点被用作构建SphericalPolygonsSet的顶点。
     *
     * @param coordinates 地理坐标数组，其中包含每个点的经度和纬度
     * @return 根据给定坐标构建的SphericalPolygonsSet对象
     */
    private static SphericalPolygonsSet buildSphericalPolygonsSet(Coordinate[] coordinates) {
        final S2Point[] vertices = new S2Point[coordinates.length];
        for (int i = 0; i < coordinates.length; ++i) {
            // 使用球面坐标系中的两个角度来创建一个点。这里的两个参数 theta 和 phi 分别对应于方位角（在 x-y 平面中的角度）和极角（从 z 轴到点的角度）
            // coordinates[i].x 是经度值，它被转换为弧度并作为 theta 参数传递。这是因为经度表示了地球表面上的点相对于本初子午线的东西位置，这可以直接映射为球面坐标系中 x-y 平面上的方位角。
            // coordinates[i].y 是纬度值，纬度表示了地球表面上的点相对于赤道的北南位置。然而，phi 参数需要的是从 z 轴（北极）到点的角度，即极角。因此，我们需要将纬度转换为与北极顶点的角度。由于纬度是从赤道（0度）到极点（90度）的测量值，我们通过计算 90.0 - points[i][1] 来得到这个角度，并将其转换为弧度。
            double theta = FastMath.toRadians(coordinates[i].x); // 方位角
            double phi = FastMath.toRadians(90.0 - coordinates[i].y); // 极角
            vertices[i] = new S2Point(theta, phi);
        }
        // 使用构建的顶点数组构建SphericalPolygonsSet对象，精度参数为4π的最小正值
        return new SphericalPolygonsSet(FastMath.ulp(4 * FastMath.PI), vertices);
    }
}