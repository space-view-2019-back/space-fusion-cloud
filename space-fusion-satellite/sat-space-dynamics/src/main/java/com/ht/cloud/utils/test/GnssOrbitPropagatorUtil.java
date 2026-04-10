package com.ht.cloud.utils.test;

import com.ht.cloud.model.dto.formation.SatelliteGnssData;
import com.ht.cloud.utils.OrekitUtil;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.hipparchus.ode.nonstiff.ClassicalRungeKuttaIntegrator;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.bodies.OneAxisEllipsoid;
import org.orekit.forces.drag.DragForce;
import org.orekit.forces.drag.IsotropicDrag;
import org.orekit.forces.gravity.HolmesFeatherstoneAttractionModel;
import org.orekit.forces.gravity.potential.GravityFieldFactory;
import org.orekit.forces.gravity.potential.UnnormalizedSphericalHarmonicsProvider;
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
import java.util.Objects;

/**
 * GNSS 轨道递推工具类
 * 基于 Orekit 库实现 ITRF 坐标系下的 GNSS 数据轨道递推
 */
public class GnssOrbitPropagatorUtil {

    /**
     * 基于 GNSS 数据进行轨道递推，生成指定时间范围内的轨位数据
     *
     * @param gnssData        输入的 GNSS 数据（ITRF坐标系，北京时间）
     * @param durationHours   递推时长（小时）
     * @param stepMinutes     数据输出间隔（分钟）
     * @param satelliteMass   卫星质量（kg）- 当前版本暂未使用，预留给未来扩展
     * @param dragCoefficient 阻力系数 Cd（无量纲）
     * @param crossSectionArea 迎风面积（m²）
     * @return List<SatelliteGnssData> 递推生成的轨位数据列表（ITRF坐标系，北京时间）
     */
    public static List<SatelliteGnssData> propagateOrbit(
            SatelliteGnssData gnssData,
            int durationHours,
            int stepMinutes,
            double satelliteMass,
            double dragCoefficient,
            double crossSectionArea) {

        // 参数校验
        Objects.requireNonNull(gnssData, "GNSS data cannot be null");
        Objects.requireNonNull(gnssData.getTime(), "GNSS time cannot be null");
        if (satelliteMass <= 0) {
            throw new IllegalArgumentException("Satellite mass must be positive");
        }
        if (dragCoefficient <= 0) {
            throw new IllegalArgumentException("Drag coefficient must be positive");
        }
        if (crossSectionArea <= 0) {
            throw new IllegalArgumentException("Cross section area must be positive");
        }
        if (durationHours <= 0) {
            throw new IllegalArgumentException("Duration hours must be positive");
        }
        if (stepMinutes <= 0) {
            throw new IllegalArgumentException("Step minutes must be positive");
        }

        // 确保 Orekit 初始化
        OrekitUtil.init();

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

        // 创建初始状态
        SpacecraftState initialState = new SpacecraftState(initialOrbit);

        // 创建数值传播器（使用 Runge-Kutta 积分器，步长 60秒）
        double stepSize = 60.0;
        NumericalPropagator propagator = new NumericalPropagator(
                new ClassicalRungeKuttaIntegrator(stepSize)
        );
        propagator.setInitialState(initialState);

        // 添加 J2 摄动力（使用 2阶0次引力场）
        UnnormalizedSphericalHarmonicsProvider gravityProvider =
                GravityFieldFactory.getUnnormalizedProvider(2, 0);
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

        List<SatelliteGnssData> result = new ArrayList<>();

        // 计算总传播时间（秒）和步长（秒）
        double totalDurationSeconds = durationHours * 3600.0;
        double stepSeconds = stepMinutes * 60.0;

        // 循环传播生成数据
        for (double t = 0; t <= totalDurationSeconds; t += stepSeconds) {
            // 传播到当前时刻
            AbsoluteDate currentDate = startDate.shiftedBy(t);
            SpacecraftState state = propagator.propagate(currentDate);

            // 获取 J2000 坐标系下的位置速度
            PVCoordinates pvCurrentJ2000 = state.getPVCoordinates(j2000);

            // 转换为 ITRF 坐标系
            PVCoordinates pvCurrentITRF = convertJ2000ToITRF(pvCurrentJ2000, currentDate);

            // 转换为北京时
            LocalDateTime beijingTime = AbsoluteDateUtil.toUTC8LocaldateTime(currentDate);

            // 构建 SatelliteGnssData
            SatelliteGnssData dataPoint = new SatelliteGnssData(
                    beijingTime,
                    pvCurrentITRF.getPosition().getX(),
                    pvCurrentITRF.getPosition().getY(),
                    pvCurrentITRF.getPosition().getZ(),
                    pvCurrentITRF.getVelocity().getX(),
                    pvCurrentITRF.getVelocity().getY(),
                    pvCurrentITRF.getVelocity().getZ()
            );

            result.add(dataPoint);
        }

        return result;
    }

    /**
     * 将 ITRF 坐标系下的位置速度转换为 J2000 坐标系
     *
     * @param positionITRF  ITRF坐标系下的位置（m）
     * @param velocityITRF  ITRF坐标系下的速度（m/s）
     * @param date          转换时刻的 AbsoluteDate
     * @return J2000坐标系下的 PVCoordinates
     */
    public static PVCoordinates convertITRFToJ2000(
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

    /**
     * 将 J2000 坐标系下的位置速度转换为 ITRF 坐标系
     *
     * @param pvJ2000  J2000坐标系下的 PVCoordinates
     * @param date     转换时刻的 AbsoluteDate
     * @return ITRF坐标系下的 PVCoordinates
     */
    public static PVCoordinates convertJ2000ToITRF(
            PVCoordinates pvJ2000,
            AbsoluteDate date) {
        // 获取坐标系
        Frame itrf = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
        Frame j2000 = FramesFactory.getEME2000();

        // 获取转换并执行
        Transform transform = j2000.getTransformTo(itrf, date);
        return transform.transformPVCoordinates(pvJ2000);
    }
}