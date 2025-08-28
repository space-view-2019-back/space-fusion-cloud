package com.ht.cloud.utils.imaging;

import com.ht.cloud.model.bo.geo.TLE;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.utils.OrekitUtil;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.ht.cloud.utils.geojson.GeoToolsUtil;
import lombok.extern.slf4j.Slf4j;
import org.geotools.geometry.jts.JTSFactoryFinder;
import org.hipparchus.geometry.euclidean.threed.RotationOrder;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.hipparchus.util.FastMath;
import org.locationtech.jts.geom.*;
import org.orekit.attitudes.AttitudeProvider;
import org.orekit.attitudes.LofOffset;
import org.orekit.bodies.GeodeticPoint;
import org.orekit.bodies.OneAxisEllipsoid;
import org.orekit.frames.LOFType;
import org.orekit.frames.Transform;
import org.orekit.geometry.fov.DoubleDihedraFieldOfView;
import org.orekit.geometry.fov.FieldOfView;
import org.orekit.orbits.Orbit;
import org.orekit.propagation.Propagator;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.analytical.EcksteinHechlerPropagator;
import org.orekit.propagation.analytical.tle.TLEPropagator;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.Constants;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: FOV工具类
 * @author: JiachengLai
 * @create: 2024-02-25
 **/
@Slf4j
public class FovUtil {

    /**
     * 获取卫星的成像FOV对应的多边形几何对象
     *
     * @param state 卫星状态，包含位置、速度和姿态信息
     * @param fov   视场(Field of View)，定义了卫星成像的视角范围
     * @return 成像区域的多边形几何对象
     */
    public static Polygon calculateFovGeometry(SpacecraftState state, FieldOfView fov) {
        GeometryFactory geometryFactory = JTSFactoryFinder.getGeometryFactory();

        // 获取足迹边界回路
        OneAxisEllipsoid earthModel = OrekitUtil.getSimpleEopEarthModel();
        Transform inertToBody = state.getFrame().getTransformTo(earthModel.getBodyFrame(), state.getDate());
        Transform fovToBody = new Transform(state.getDate(), state.toTransform().getInverse(), inertToBody);
        final List<List<GeodeticPoint>> boundaryLoops = fov.getFootprint(fovToBody, earthModel, 10);

        // 取第一个边界回路构建多边形
        List<GeodeticPoint> boundaryLoop = boundaryLoops.get(0);
        int boundaryLoopSize = boundaryLoop.size();
        // 创建坐标数组，加1以闭合多边形
        Coordinate[] coordinates = new Coordinate[boundaryLoopSize + 1];

        for (int i = 0; i < boundaryLoopSize; i++) {
            GeodeticPoint point = boundaryLoop.get(i);
            double lon = FastMath.toDegrees(point.getLongitude());
            double lat = FastMath.toDegrees(point.getLatitude());
            coordinates[i] = new Coordinate(lon, lat);
        }
        // 闭合多边形
        coordinates[boundaryLoopSize] = coordinates[0];

        // 创建线环
        LinearRing ring = geometryFactory.createLinearRing(coordinates);
        // 根据线环创建多边形
        return geometryFactory.createPolygon(ring, null);
    }

    /**
     * 根据给定的轨道状态、姿态提供者、视场（FOV）和目标时间计算卫星视场对应的地面覆盖区域的几何对象。
     * <p>
     * 本函数通过EcksteinHechlerPropagator根据提供的初始轨道状态在指定时刻推算卫星的轨道位置。姿态提供者定义了卫星的姿态控制策略，影响视场对地面的覆盖方式。结合卫星的视场参数，计算出该时刻卫星视场对应的地面覆盖区域，并以几何对象的形式返回，适用于分析卫星在特定时刻的观测范围。
     *
     * @param initialOrbit     卫星的初始轨道状态，决定了计算的起始点。
     * @param attitudeProvider 姿态提供者，定义了卫星在轨道上的姿态变化方式。
     * @param fov              卫星的视场（Field Of View），指定了卫星观测地面的角度范围。
     * @param targetTime       目标时间，即需要计算视场覆盖区域的具体时刻。
     * @return 该时刻卫星视场对应的地面覆盖区域的几何对象。
     */
    public static Geometry calculateMomentFovGeometry(Orbit initialOrbit, AttitudeProvider attitudeProvider, FieldOfView fov, LocalDateTime targetTime) {
        Propagator propagator = new EcksteinHechlerPropagator(
                initialOrbit,
                Constants.EIGEN5C_EARTH_EQUATORIAL_RADIUS,
                Constants.EIGEN5C_EARTH_MU,
                Constants.EIGEN5C_EARTH_C20,
                Constants.EIGEN5C_EARTH_C30,
                Constants.EIGEN5C_EARTH_C40,
                Constants.EIGEN5C_EARTH_C50,
                Constants.EIGEN5C_EARTH_C60);

        // 姿态设置
        propagator.setAttitudeProvider(attitudeProvider);
        // 在指定的时间段内，以给定的时间步长推算卫星轨道
        SpacecraftState state = propagator.propagate(AbsoluteDateUtil.utc8ToAbsoluteDate(targetTime));
        // 据卫星状态和FOV参数计算地面覆盖区域的几何对象
        return calculateFovGeometry(state, fov);
    }

    /**
     * 在指定时间段内，计算并合并卫星视场（FOV）对应的地面覆盖区域的几何对象。
     * <p>
     * 本函数通过EcksteinHechlerPropagator根据提供的初始轨道状态，在开始时间到结束时间的时间段内，以固定的时间步长推算卫星的轨道位置。结合姿态提供者和视场参数，计算每个时间点卫星视场对应的地面覆盖区域，并将这些覆盖区域合并成一个总的几何对象。该几何对象可用于分析卫星在整个时间段内的观测范围。
     *
     * @param yawAngle            飞行偏转角度（偏航角）
     * @param verticalHalfAngle   垂直半视场角
     * @param horizontalHalfAngle 水平半视场角
     * @param bTle                卫星的两行轨道根数
     * @param startTime           分析的开始时间。
     * @param endTime             分析的结束时间。
     * @return 合并后的卫星视场在指定时间段内的地面覆盖区域的几何对象。
     */
    public static Geometry calculateFovFootprintGeometry(Double yawAngle,
                                                         Double verticalHalfAngle, Double horizontalHalfAngle,
                                                         BTle bTle,
                                                         LocalDateTime startTime, LocalDateTime endTime) {
        // 解析卫星轨道参数
        TLE tle = new TLE(bTle.getTleLine1(), bTle.getTleLine2());
        TLEPropagator tlePropagator = TLEPropagator.selectExtrapolator(tle);
        Orbit initialOrbit = tlePropagator.propagate(AbsoluteDateUtil.utc8ToAbsoluteDate(startTime)).getOrbit();

        // 设置卫星姿态与侧摆角
        LofOffset attitudeProvider = new LofOffset(initialOrbit.getFrame(),
                LOFType.VVLH,
                RotationOrder.XYZ,
                FastMath.toRadians(yawAngle), // 飞行方向偏转，侧摆角
                0.0,
                0.0);

        // 设置成像视场
        FieldOfView fov = new DoubleDihedraFieldOfView(Vector3D.PLUS_K,
                Vector3D.PLUS_I, FastMath.toRadians(verticalHalfAngle),
                Vector3D.PLUS_J, FastMath.toRadians(horizontalHalfAngle),
                0.0);

        return calculateFovFootprintGeometry(initialOrbit, attitudeProvider, fov, startTime, endTime, tle.calculateMaxCheckInterval(horizontalHalfAngle));
    }

    /**
     * 在指定时间段内，计算并合并卫星视场（FOV）对应的地面覆盖区域的几何对象。
     * <p>
     * 本函数通过EcksteinHechlerPropagator根据提供的初始轨道状态，在开始时间到结束时间的时间段内，以固定的时间步长推算卫星的轨道位置。结合姿态提供者和视场参数，计算每个时间点卫星视场对应的地面覆盖区域，并将这些覆盖区域合并成一个总的几何对象。该几何对象可用于分析卫星在整个时间段内的观测范围。
     *
     * @param initialOrbit     卫星的初始轨道状态，决定了计算的起始点。
     * @param attitudeProvider 姿态提供者，定义了卫星在轨道上的姿态变化方式。
     * @param fov              卫星的视场（Field Of View），指定了卫星观测地面的角度范围。
     * @param startTime        分析的开始时间。
     * @param endTime          分析的结束时间。
     * @param stepSize         分析步长。
     * @return 合并后的卫星视场在指定时间段内的地面覆盖区域的几何对象。
     */
    public static Geometry calculateFovFootprintGeometry(Orbit initialOrbit, AttitudeProvider attitudeProvider, FieldOfView fov, LocalDateTime startTime, LocalDateTime endTime, Double stepSize) {
        Propagator propagator = new EcksteinHechlerPropagator(
                initialOrbit,
                Constants.EIGEN5C_EARTH_EQUATORIAL_RADIUS,
                Constants.EIGEN5C_EARTH_MU,
                Constants.EIGEN5C_EARTH_C20,
                Constants.EIGEN5C_EARTH_C30,
                Constants.EIGEN5C_EARTH_C40,
                Constants.EIGEN5C_EARTH_C50,
                Constants.EIGEN5C_EARTH_C60);

        // 姿态设置
        propagator.setAttitudeProvider(attitudeProvider);

        // 创建一个用于存储FOV几何对象的容器
        List<Geometry> fovGeometries = new ArrayList<>();

        // 在指定的时间段内，以给定的时间步长推算卫星轨道
        stepSize = stepSize * 0.98; // 留余量确保轨迹重合
        AbsoluteDate startAbsoluteDate = AbsoluteDateUtil.utc8ToAbsoluteDate(startTime);
        AbsoluteDate endAbsoluteDate = AbsoluteDateUtil.utc8ToAbsoluteDate(endTime);
        AbsoluteDate tempAbsoluteDate = startAbsoluteDate;
        while (!tempAbsoluteDate.isAfter(endAbsoluteDate)) {
            // 使用propagator获取当前时间的卫星状态
            SpacecraftState state = propagator.propagate(tempAbsoluteDate);

            // 据卫星状态和FOV参数计算地面覆盖区域的几何对象
            Geometry fovGeometry = calculateFovGeometry(state, fov);
            fovGeometries.add(fovGeometry);

            // 更新tempAbsoluteDate，同时确保不超过endAbsoluteDate
            AbsoluteDate nextAbsoluteDate = tempAbsoluteDate.shiftedBy(stepSize);
            if (tempAbsoluteDate.equals(endAbsoluteDate)) {
                break;
            }
            tempAbsoluteDate = nextAbsoluteDate.isAfter(endAbsoluteDate) ? endAbsoluteDate : nextAbsoluteDate;
        }

        // 合并所有时刻的FOV几何对象为一个总的几何对象
        return GeoToolsUtil.union(fovGeometries);
    }

}
