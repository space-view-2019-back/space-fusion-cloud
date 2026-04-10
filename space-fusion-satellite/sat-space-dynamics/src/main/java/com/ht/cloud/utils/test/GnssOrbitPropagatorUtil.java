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
     */
    public static PVCoordinates convertITRFToJ2000(
            Vector3D positionITRF,
            Vector3D velocityITRF,
            AbsoluteDate date) {
        // TODO: 实现
        return null;
    }

    /**
     * 将 J2000 坐标系下的位置速度转换为 ITRF 坐标系
     */
    public static PVCoordinates convertJ2000ToITRF(
            PVCoordinates pvJ2000,
            AbsoluteDate date) {
        // TODO: 实现
        return null;
    }
}