package com.ht.cloud.utils;

import com.ht.cloud.model.bo.geo.Location;
import com.ht.cloud.model.bo.geo.PointSolarInfo;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.sf.core.utils.DateUtil;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.hipparchus.util.FastMath;
import org.orekit.bodies.CelestialBody;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.bodies.GeodeticPoint;
import org.orekit.bodies.OneAxisEllipsoid;
import org.orekit.data.DataContext;
import org.orekit.data.DataProvidersManager;
import org.orekit.data.DirectoryCrawler;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.frames.TopocentricFrame;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.analytical.tle.TLE;
import org.orekit.propagation.analytical.tle.TLEPropagator;
import org.orekit.rugged.utils.ExtendedEllipsoid;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;
import org.orekit.utils.TimeStampedPVCoordinates;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.File;
import java.time.LocalDateTime;
import java.util.Locale;

/**
 * @program: sat_manager
 * @description:
 * @author: JiachengLai
 * @create: 2020-11-17
 **/

@Order(Integer.MIN_VALUE)
@Component
public class OrekitUtil implements CommandLineRunner {

    private static boolean initFlag = false;

    @Override
    public void run(String... args) throws Exception {
        // Springboot启动初始化Orekit环境
        init();
    }

    static {
        // main方法启动时初始化Orekit环境
        init();
    }

    /**
     * 初始化 Orekit 数据配置。
     * 此函数尝试从预定义位置加载 Orekit 数据文件夹。如果找不到数据文件夹，它会指示用户从指定的 URL 下载数据并正确设置。
     */
    public static void init() {
        // 避免重复的初始化
        if (initFlag) {
            return;
        }
        File orekitData = null;
        try {
            // 尝试获取 Orekit 数据文件夹的引用，该文件夹存储在公共存储中的 "qx-common-assets" 下的 "orekit-data" 目录。
            orekitData = PublicStorageUtil.getFolderByOBS(PublicStorageUtil.getRootPath(), "qx-common-assets", "space-fusion-satellite/orekit-data-january2024/");
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 检查 orekitData 文件夹是否存在。如果不存在或无法访问，则提示用户需要进行设置。
        if (orekitData == null || !orekitData.exists()) {
            // 使用错误流打印错误消息，包括找不到文件夹的信息和如何解决的指导。
            System.err.format(Locale.US, "Failed to find %s folder%n", orekitData.getAbsolutePath());
            System.err.format(Locale.US, "You need to download %s from %s, unzip it in %s and rename it 'orekit-data' for this tutorial to work%n",
                    "orekit-data-master.zip", "https://gitlab.orekit.org/orekit/orekit-data/-/archive/master/orekit-data-master.zip",
                    orekitData.getAbsolutePath());
            // 由于没有找到所需的数据文件夹，程序无法继续执行，因此退出。
            System.exit(1);
        }
        // 获取默认数据上下文中的数据提供者管理器。
        final DataProvidersManager manager = DataContext.getDefault().getDataProvidersManager();
        // 向数据提供者管理器添加一个新的提供者，该提供者将遍历指定的目录来查找 Orekit 数据文件。
        manager.addProvider(new DirectoryCrawler(orekitData));
        initFlag = true;
    }

    /**
     * 获取太阳高度角
     *
     * @param time     UTC时间
     * @param location 分析点信息
     * @return 太阳高度角
     */
    public static Double getSolarAltitude(LocalDateTime time, Location location) {
        return getSolarInfo(time, location).getAltitude();
    }

    /**
     * 获取太阳方位角
     *
     * @param time     UTC时间
     * @param location 分析点信息
     * @return 太阳方位角
     */
    public static Double getSolarAzimuth(LocalDateTime time, Location location) {
        return getSolarInfo(time, location).getAzimuth();
    }

    /**
     * 获取太阳信息
     *
     * @param time     UTC时间
     * @param location 分析点信息
     * @return 太阳相对目标点的数据信息
     */
    public static PointSolarInfo getSolarInfo(LocalDateTime time, Location location) {
        AbsoluteDate referenceDate = AbsoluteDateUtil.utcToAbsoluteDate(time);

        // Reference frames
        Frame itrf = FramesFactory.getITRF(IERSConventions.IERS_2010, false);

        // Sun's definition
        CelestialBody sun = CelestialBodyFactory.getSun();

        // Create Earth body
        ExtendedEllipsoid earth = new ExtendedEllipsoid(
                Constants.WGS84_EARTH_EQUATORIAL_RADIUS,
                Constants.WGS84_EARTH_FLATTENING,
                itrf);

        // Get Sun's position in Earth frame (ITRF) for image reference date
        TimeStampedPVCoordinates sunPV = sun.getPVCoordinates(referenceDate, itrf);
        Vector3D sunPosition = sunPV.getPosition();

        TopocentricFrame localFrame = new TopocentricFrame(earth, location.getGeodeticPoint(), "targetPoint");
        PointSolarInfo pointSolarInfo = new PointSolarInfo();
        pointSolarInfo.setX(sunPosition.getX());
        pointSolarInfo.setY(sunPosition.getY());
        pointSolarInfo.setZ(sunPosition.getZ());
        pointSolarInfo.setAltitude(FastMath.toDegrees(localFrame.getElevation(sunPosition, itrf, referenceDate)));
        pointSolarInfo.setAzimuth(FastMath.toDegrees(localFrame.getAzimuth(sunPosition, itrf, referenceDate)));

        return pointSolarInfo;
    }

    /**
     * 使用Orekit获取指定UTC时间点的卫星星下点位置。
     *
     * @param tleLine1 TLE的第一行
     * @param tleLine2 TLE的第二行
     * @param date     指定的UTC时间点
     * @return 星下点的地理位置（纬度、经度、高度）
     */
    public static GeodeticPoint getSubSatellitePoint(String tleLine1, String tleLine2, AbsoluteDate date) {
        // 创建TLE对象
        TLE tle = new TLE(tleLine1, tleLine2);

        // 使用TLE创建传播器
        TLEPropagator propagator = TLEPropagator.selectExtrapolator(tle);

        // 在指定的时间点上获取卫星的位置和速度
        SpacecraftState currentState = propagator.propagate(date);

        // 将位置转换为地理坐标（纬度、经度、高度）
        Frame earthFrame = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
        OneAxisEllipsoid earth = new OneAxisEllipsoid(Constants.WGS84_EARTH_EQUATORIAL_RADIUS, Constants.WGS84_EARTH_FLATTENING, earthFrame);

        // 从Vector3D对象获取地理坐标
        Vector3D position = currentState.getFrame().getTransformTo(earthFrame, date)
                .transformPosition(currentState.getPVCoordinates().getPosition());

        return earth.transform(position, earthFrame, date);
    }

    // 使用WGS84地球模型参数创建地球模型的单一实例
    private static final OneAxisEllipsoid SIMPLE_EOP_EARTH_MODEL = new OneAxisEllipsoid(
            Constants.WGS84_EARTH_EQUATORIAL_RADIUS,
            Constants.WGS84_EARTH_FLATTENING,
            FramesFactory.getITRF(IERSConventions.IERS_2010, true));

    /**
     * 获取地球模型的实例。
     *
     * @return OneAxisEllipsoid类型的地球模型实例
     */
    public static OneAxisEllipsoid getSimpleEopEarthModel() {
        return SIMPLE_EOP_EARTH_MODEL;
    }

    /**
     * 构建Orekit中的GeodeticPoint对象
     *
     * @param latDeg   latitude of the point (deg)
     * @param lonDeg   longitude of the point (deg)
     * @param altitude altitude of the point (m)
     */
    public static GeodeticPoint buildGeodeticPointByDeg(final double latDeg, final double lonDeg, final double altitude) {
        return new GeodeticPoint(Math.toRadians(latDeg), Math.toRadians(lonDeg), altitude);
    }

    /**
     * 获取指定时间星下点太阳高度角
     */
    public static void main(String[] args) {
        LocalDateTime time = DateUtil.toLocalDateTime("2024-02-07 10:02:00");
        GeodeticPoint subSatellitePoint = getSubSatellitePoint("1 58918U 24024B   24037.87203888  .00011741  00000-0  59406-3 0  9994",
                "2 58918  97.4060 115.2891 0009774 268.2669 143.5088 15.17136893   566",
                AbsoluteDateUtil.utcToAbsoluteDate(time));
        Location location = new Location(subSatellitePoint);
        PointSolarInfo solarInfo = getSolarInfo(time, location);
        System.out.println();
    }
}
