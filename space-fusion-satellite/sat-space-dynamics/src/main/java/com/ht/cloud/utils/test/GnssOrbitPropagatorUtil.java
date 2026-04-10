package com.ht.cloud.utils.test;

import com.ht.cloud.model.dto.formation.SatelliteGnssData;
import com.ht.cloud.utils.OrekitUtil;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.hipparchus.ode.nonstiff.ClassicalRungeKuttaIntegrator;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.bodies.OneAxisEllipsoid;
import org.orekit.forces.drag.DragForce;
import org.orekit.forces.drag.HarrisPriester;
import org.orekit.forces.drag.IsotropicDrag;
import org.orekit.forces.gravity.HolmesFeatherstoneAttractionModel;
import org.orekit.forces.gravity.potential.GravityFieldFactory;
import org.orekit.forces.gravity.potential.UnnormalizedSphericalHarmonicsProvider;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.frames.Transform;
import org.orekit.orbits.CartesianOrbit;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.numerical.NumericalPropagator;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;
import org.orekit.utils.PVCoordinates;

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
     */
    public static List<SatelliteGnssData> propagateOrbit(
            SatelliteGnssData gnssData,
            int durationHours,
            int stepMinutes,
            double satelliteMass,
            double dragCoefficient,
            double crossSectionArea) {
        // TODO: 实现
        return new ArrayList<>();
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