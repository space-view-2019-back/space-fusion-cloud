package com.ht.cloud.utils;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.bo.geo.StationVisibilityResult;
import com.ht.cloud.model.bo.satellite.FactoryParameters;
import com.ht.cloud.model.bo.satellite.SatelliteExpInfo;
import com.ht.cloud.model.dto.formation.SatelliteGnssData;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.sf.core.utils.JacksonUtil;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.hipparchus.ode.nonstiff.ClassicalRungeKuttaIntegrator;
import org.jetbrains.annotations.NotNull;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.bodies.OneAxisEllipsoid;
import org.orekit.forces.drag.DragForce;
import org.orekit.forces.drag.IsotropicDrag;
import org.orekit.forces.gravity.HolmesFeatherstoneAttractionModel;
import org.orekit.forces.gravity.potential.GravityFieldFactory;
import org.orekit.forces.gravity.potential.NormalizedSphericalHarmonicsProvider;
import org.orekit.forces.radiation.IsotropicRadiationSingleCoefficient;
import org.orekit.forces.radiation.SolarRadiationPressure;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.frames.Transform;
import org.orekit.models.earth.atmosphere.Atmosphere;
import org.orekit.models.earth.atmosphere.NRLMSISE00;
import org.orekit.models.earth.atmosphere.data.MarshallSolarActivityFutureEstimation;
import org.orekit.orbits.CartesianOrbit;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.numerical.NumericalPropagator;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;
import org.orekit.utils.PVCoordinates;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * GNSS 轨道递推工具类
 * 基于 Orekit 库实现 ITRF 坐标系下的 GNSS 数据轨道递推
 */
public class GnssOrbitPropagatorUtil {
    /**
     * 基于 GNSS 数据进行轨道递推，生成指定时间范围内的轨位数据
     *
     * @param gnssData        输入的 GNSS 数据（ITRF坐标系，北京时间）
     * @param tarTime   目标时间（秒）
     * @param stepMinutes     数据输出间隔（分钟）
     * @param factoryParameters     卫星出厂参数
     * @return List<SatelliteGnssData> 递推生成的轨位数据列表（ITRF坐标系，北京时间）
     */
    public static List<SatelliteGnssData> propagateOrbit(
            SatelliteGnssData gnssData,
            LocalDateTime tarTime,
            int stepMinutes, FactoryParameters factoryParameters) {
        return propagateOrbit(gnssData,tarTime,stepMinutes,factoryParameters);
    }

    /**
     * 基于 GNSS 数据进行轨道递推，生成指定时间范围内的轨位数据
     *
     * @param gnssData              输入的 GNSS 数据（ITRF坐标系，北京时间）
     * @param tarTime               指定时间
     * @param factoryParameters     卫星出厂参数
     * @return List<SatelliteGnssData> 递推生成的轨位数据列表（J2000坐标系，北京时间）
     */
    public static List<SatelliteGnssData> propagateOrbit(
            SatelliteGnssData gnssData,
           LocalDateTime tarTime, FactoryParameters factoryParameters){

        return propagateOrbit(gnssData,-1,tarTime,factoryParameters);
    }

    public static List<SatelliteGnssData> propagateOrbit(
            SatelliteGnssData gnssData,
            int stepMinutes, LocalDateTime tarTime, FactoryParameters factoryParameters) {

        //卫星总质量
        double satelliteMass = factoryParameters.getSatelliteTotalWeight(),
        //阻力系数
        dragCoefficient = factoryParameters.getDragCoefficient(),
        //迎风面积（m²）
        crossSectionArea = factoryParameters.getWindwardArea(),
        // 光压面积（m²）
        radiationPressureArea = factoryParameters.getSolarPressureArea(),
        //光压系数 Cr
        radiationPressureCoefficient = factoryParameters.getSolarPressureCoefficient();

        // 时间转换：北京时 -> UTC AbsoluteDate
        AbsoluteDate startDate = AbsoluteDateUtil.utc8ToAbsoluteDate(gnssData.getTime());

        // 坐标转换：ITRF -> J2000
        Vector3D positionITRF = new Vector3D(gnssData.getRx(), gnssData.getRy(), gnssData.getRz());
        Vector3D velocityITRF = new Vector3D(gnssData.getVx(), gnssData.getVy(), gnssData.getVz());
        PVCoordinates pvJ2000 = convertITRFToJ2000(positionITRF, velocityITRF, startDate);

        // 获取坐标系
        Frame j2000 = FramesFactory.getEME2000();
        Frame itrf = FramesFactory.getITRF(IERSConventions.IERS_2010, true);

        // 创建初始轨道（J2000坐标系）
        CartesianOrbit initialOrbit = new CartesianOrbit(
                pvJ2000,
                j2000,
                startDate,
                Constants.WGS84_EARTH_MU
        );

        // 创建初始状态（使用卫星质量）
        SpacecraftState initialState = new SpacecraftState(initialOrbit, satelliteMass);

        // 创建数值传播器（使用 Runge-Kutta 积分器，步长 60秒）
        double stepSize = 60.0;
        NumericalPropagator propagator = new NumericalPropagator(
                new ClassicalRungeKuttaIntegrator(stepSize)
        );
        propagator.setInitialState(initialState);

        // 添加 J2 摄动力（使用 2阶0次引力场）
        NormalizedSphericalHarmonicsProvider gravityProvider =
                GravityFieldFactory.getNormalizedProvider(2, 0);
        HolmesFeatherstoneAttractionModel j2Force =
                new HolmesFeatherstoneAttractionModel(itrf, gravityProvider);
        propagator.addForceModel(j2Force);

        // 添加大气阻力（使用 NRLMSISE00 大气模型）
        OneAxisEllipsoid earth = OrekitUtil.getSimpleEopEarthModel();
        try {
            // 加载太阳活动数据
            MarshallSolarActivityFutureEstimation msafe = new MarshallSolarActivityFutureEstimation(
                    MarshallSolarActivityFutureEstimation.DEFAULT_SUPPORTED_NAMES,
                    MarshallSolarActivityFutureEstimation.StrengthLevel.AVERAGE);
            Atmosphere atmosphere = new NRLMSISE00(msafe, CelestialBodyFactory.getSun(), earth);
            // 创建大气阻力模型
            DragForce dragForce = new DragForce(atmosphere, new IsotropicDrag(crossSectionArea, dragCoefficient));
            propagator.addForceModel(dragForce);
        } catch (Exception e) {
            // 如果太阳活动数据加载失败，使用简化的大气模型（无大气阻力）
            System.err.println("Warning: Failed to load solar activity data, drag force not applied: " + e.getMessage());
        }

        // 添加太阳光压摄动力
        try {
            SolarRadiationPressure srp = new SolarRadiationPressure(
                    CelestialBodyFactory.getSun(),
                    earth,
                    new IsotropicRadiationSingleCoefficient(radiationPressureArea, radiationPressureCoefficient)
            );
            propagator.addForceModel(srp);
        } catch (Exception e) {
            System.err.println("Warning: Failed to add solar radiation pressure: " + e.getMessage());
        }

        List<SatelliteGnssData> result = new ArrayList<>();
        if(stepMinutes  == -1){
            // 传播到当前时刻
            AbsoluteDate currentDate = AbsoluteDateUtil.utc8ToAbsoluteDate(tarTime);
            result.add(getSatelliteGnssData(propagator, currentDate, j2000));
        }else{
            // 计算总传播时间（秒）和步长（秒）
            Integer stepSeconds = stepMinutes * 60;
            LocalDateTime startTime =  gnssData.getTime().plusSeconds(stepSeconds);
            while (startTime.isBefore(tarTime)) {
                AbsoluteDate currentDate = AbsoluteDateUtil.utc8ToAbsoluteDate(startTime);
                result.add(getSatelliteGnssData(propagator, currentDate, j2000));
                startTime = startTime.plusSeconds(stepSeconds);
            }
        }

        return result;
    }

    @NotNull
    private static SatelliteGnssData getSatelliteGnssData(NumericalPropagator propagator, AbsoluteDate currentDate, Frame j2000) {
        SpacecraftState state = propagator.propagate(currentDate);
        // 获取 J2000 坐标系下的位置速度
        PVCoordinates pvCurrentJ2000 = state.getPVCoordinates();
        // 转换为北京时
        // 构建 SatelliteGnssData
        SatelliteGnssData dataPoint = new SatelliteGnssData(
                AbsoluteDateUtil.toUTC8LocaldateTime(currentDate),
                pvCurrentJ2000.getPosition().getX(),
                pvCurrentJ2000.getPosition().getY(),
                pvCurrentJ2000.getPosition().getZ(),
                pvCurrentJ2000.getVelocity().getX(),
                pvCurrentJ2000.getVelocity().getY(),
                pvCurrentJ2000.getVelocity().getZ()
        );
        return dataPoint;
    }

    /**
     * 将 ITRF 坐标系下的位置速度转换为 J2000 坐标系
     *
     * @param positionITRF  ITRF坐标系下的位置（m）
     * @param velocityITRF  ITRF坐标系下的速度（m/s）
     * @param date          转换时刻的 AbsoluteDate
     * @return J2000坐标系下的 PVCoordinates
     */
    private static PVCoordinates convertITRFToJ2000(
            Vector3D positionITRF,
            Vector3D velocityITRF,
            AbsoluteDate date) {
        // 获取坐标系
        Frame itrf = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
        Frame j2000 = FramesFactory.getEME2000();

        // 创建 ITRF 下的 PVCoordinates
        PVCoordinates pvITRF = new PVCoordinates(positionITRF, velocityITRF);

        // 获取转换并执行
        Transform transform = itrf.getTransformTo(j2000, date);
        return transform.transformPVCoordinates(pvITRF);
    }

    public static SatelliteGnssData wgp4ToJ2000Gnss(SatelliteGnssData gnssData) {
        return transData(gnssData,FramesFactory.getITRF(IERSConventions.IERS_2010, true),FramesFactory.getEME2000());
    }


    private static SatelliteGnssData transData(SatelliteGnssData gnssData, Frame srcFrame, Frame tarFrame) {
        AbsoluteDate date = AbsoluteDateUtil.utc8ToAbsoluteDate(gnssData.getTime());
        // 2) 构造ECEF下PV
        PVCoordinates pvItrf = new PVCoordinates(
                new Vector3D(gnssData.getRx(), gnssData.getRy(), gnssData.getRz()),
                new Vector3D(gnssData.getVx(), gnssData.getVy(), gnssData.getVz())
        );
        // 3) 转到EME2000惯性系

        PVCoordinates pvEme2000 = srcFrame.getTransformTo(tarFrame, date).transformPVCoordinates(pvItrf);

        SatelliteGnssData satelliteGnssData = new SatelliteGnssData(gnssData.getTime());
        satelliteGnssData.setRx(pvEme2000.getPosition().getX());
        satelliteGnssData.setRy(pvEme2000.getPosition().getY());
        satelliteGnssData.setRz(pvEme2000.getPosition().getZ());

        satelliteGnssData.setVx(pvEme2000.getVelocity().getX());
        satelliteGnssData.setVy(pvEme2000.getVelocity().getY());
        satelliteGnssData.setVz(pvEme2000.getVelocity().getZ());
        return satelliteGnssData;
    }


    public static SatelliteGnssData j200ToWgp4Gnss(SatelliteGnssData gnssData) {
        return transData(gnssData,FramesFactory.getEME2000(),FramesFactory.getITRF(IERSConventions.IERS_2010, true));
    }


    public static void main(String[] args) {
                OrekitUtil.init();
        test();
    }

    public static void test () {

        String jsonData = "{\"time\":\"2026-04-23 03:21:00\",\"rx\":-4955436.911,\"ry\":3148673.478,\"rz\":3823593.624,\"vx\":-8.099433,\"vy\":-5614.287332,\"vz\":4609.943137,\"timeFmt\":\"2026-04-23T03:21:00.0000\"}";
        SatelliteGnssData gnssData  = JacksonUtil.parseObject(jsonData,SatelliteGnssData.class);
//        SatelliteGnssData gnssData = new SatelliteGnssData();
        //2026/4/23 3:13:00	-4388676.256	5329694.862	1207796.556	-2328.48064	-3298.1282	6045.17529

        String[] datas = "2026/4/23 3:21:00\t-4955436.911\t3148673.478\t3823593.624\t-8.099433\t-5614.287332\t4609.943137".split("\\t");
//{"time":"2026-04-23 03:21:00","rx":-4955436.911,"ry":3148673.478,"rz":3823593.624,"vx":-8.099433,"vy":-5614.287332,"vz":4609.943137,"timeFmt":"2026-04-23T03:21:00.0000"}
//        gnssData.setRx(Double.parseDouble(datas[1]));
//        gnssData.setRy(Double.parseDouble(datas[2]));
//        gnssData.setRz(Double.parseDouble(datas[3]));
//
//        gnssData.setVx(Double.parseDouble(datas[4]));
//        gnssData.setVy(Double.parseDouble(datas[5]));
//        gnssData.setVz(Double.parseDouble(datas[6]));
//
//        gnssData.setTime(LocalDateTimeUtil.parse(datas[0], "yyyy/M/dd H:mm:ss"));
        SatelliteExpInfo satelliteExpInfo = JacksonUtil.parseObject("{\"orbitControl\":{\"thrust\":6.67,\"specificImpulse\":851.4,\"maxIgnTime\":\"2400\",\"minIgnTime\":\"0\",\"maxTkOrbits\":10,\"epStartDelay\":\"208\",\"eclipseAllowTime\":\"10\",\"remainingImpulse\":0.0,\"remainingQuality\":0.0,\"remark\":\"\"},\"inOrbit\":{\"tleCode\":\"\",\"domesticCode\":\"\",\"orbitDescription\":\"\"},\"factoryParameters\":{\"satelliteWeight\":139.1191,\"fuelMass\":0.3911,\"windwardArea\":1.9,\"dragCoefficient\":2.2,\"solarPressureArea\":3.6,\"solarPressureCoefficient\":1.0,\"minFuelMass\":0.0,\"taskDescription\":\"\"}}", SatelliteExpInfo.class);
//        SatelliteGnssData satelliteGnssData = wgp4ToJ2000Gnss(gnssData);


        MeanOrbitStationVisibilityAnalysisUtil analysisUtil = new MeanOrbitStationVisibilityAnalysisUtil();


        BStation station = JacksonUtil.parseObject("{\"id\":\"1574604817321172994\",\"name\":\"未来导航济南\",\"enName\":\"WLDHJN\",\"providerId\":\"9\",\"longitude\":117.33,\"latitude\":36.62,\"altitude\":290.0,\"antennaAperture\":5.0,\"manager\":\"曹婷婷\",\"managerMobile\":\"1\",\"status\":true,\"description\":\"1\",\"bitMark\":\"1\",\"minElevation\":3.0,\"maxElevation\":90.0}",BStation.class);


        LocalDateTime startTime = LocalDateTimeUtil.parse("2026-04-24 03:37:23", DatePattern.NORM_DATETIME_PATTERN);
        LocalDateTime endTime = startTime.plusDays(5);
//        LocalDateTime startTime = gnssData.getTime();
//        LocalDateTime endTime = gnssData.getTime().plusHours(48);

//        OrbitalElements alnesOrbitParam = SatelliteFormationUtil.gnssToMeanElements(gnssData);
//        BAlnesMeanOrbit alnesMeanOrbit = alnesOrbitParam.transEty();
//        alnesMeanOrbit.setSatelliteAt(gnssData.getTime());
//        LocalDateTime now = gnssData.getTime(), endTime = now.plusHours(45);
//
//        List<StationVisibilityResult> stationVisibilityResults =
//                new MeanOrbitStationVisibilityAnalysisUtil().analysisStationByMeanOrbit(alnesMeanOrbit,station,now,endTime);


        BAlnesMeanOrbit test  =JacksonUtil.parseObject("{\"satelliteId\":\"2001841183828410368\",\"createAt\":\"2026-04-17 18:03:13\",\"satelliteAt\":\"2026-04-24 03:37:58\",\"satelliteStartAt\":\"2026-04-24 03:37:58\",\"semiMajorAxis\":7021.271821074779,\"eccentricity\":0.0021377925154769917,\"inclination\":54.97787640972873,\"rightAscensionOfAscendingNode\":257.37288986862086,\"argumentOfPerigee\":41.614605187635334,\"meanAnomaly\":337.3334858964319,\"argOfLat\":18.948091084067244,\"lastGnssData\":\"{\\\"time\\\":\\\"2026-04-24 03:37:58\\\",\\\"rx\\\":-3592853.813229946,\\\"ry\\\":5724390.93465296,\\\"rz\\\":1854502.6988963375,\\\"vx\\\":-2529.670528663269,\\\"vy\\\":-3492.6732805423044,\\\"vz\\\":5851.326071200267,\\\"timeFmt\\\":\\\"2026-04-24T03:37:58.0000\\\"}\",\"orbitalElements\":{\"semiMajorAxis\":7021.271817428169,\"eccentricity\":0.002137792037417809,\"inclination\":54.834928905818295,\"rightAscensionOfAscendingNode\":257.00972550201584,\"argumentOfPerigee\":41.657296998702904,\"meanAnomaly\":337.33348052693475},\"j2000Orbit\":\"{\\\"semiMajorAxis\\\":7021.271817428169,\\\"eccentricity\\\":0.002137792037417809,\\\"inclination\\\":54.834928905818295,\\\"rightAscensionOfAscendingNode\\\":257.00972550201584,\\\"argumentOfPerigee\\\":41.657296998702904,\\\"meanAnomaly\\\":337.33348052693475}\",\"semiMajorAxisM\":7021271.821074779}"

                ,BAlnesMeanOrbit.class);

        List<StationVisibilityResult> stationVisibilityResults =   analysisUtil.analysisStationByMeanOrbit(test,station,startTime,endTime);
        stationVisibilityResults.forEach(item->{
            System.out.println(item.toString());
        });

//        propagateOrbit(gnssData,startTime,satelliteExpInfo.getFactoryParameters()).forEach(gsdata-> {
//            System.out.println(gsdata.toCustomFormat());
//            SatelliteGnssData gnssData1 = j200ToWgp4Gnss(gsdata);
//            System.out.println(gnssData1.toCustomFormat());
//
//            OrbitalElements alnesOrbitParam = SatelliteFormationUtil.gnssToMeanElements(gnssData1);
//            alnesOrbitParam.printElements();
//            BAlnesMeanOrbit alnesMeanOrbit = alnesOrbitParam.transEty();
//            alnesMeanOrbit.setSatelliteAt(gnssData1.getTime());
//
//             List<StationVisibilityResult> stationVisibilityResults =   analysisUtil.analysisStationByMeanOrbit(alnesMeanOrbit,station,startTime,endTime);
//            stationVisibilityResults.forEach(item->{
//                System.out.println(item.toString());
//            });
//
//        });


//
//        j200ToWgp4Gnss(wgp4ToJ2000Gnss(gnssData));
//
////
//        propagateOrbit(gnssData,LocalDateTimeUtil.parse("2026-04-23 02:25:00", DatePattern.NORM_DATETIME_PATTERN),satelliteExpInfo.getFactoryParameters()).forEach(item->{

//


    }

}