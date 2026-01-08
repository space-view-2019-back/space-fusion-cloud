package com.ht.cloud.utils.gnss;

import com.ht.cloud.model.bo.SatelliteState;
import com.ht.cloud.model.bo.gnss.GnssPvtData;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.sf.core.exception.InvalidParamException;
import lombok.extern.slf4j.Slf4j;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.hipparchus.optim.nonlinear.vector.leastsquares.LeastSquaresOptimizer;
import org.hipparchus.optim.nonlinear.vector.leastsquares.LevenbergMarquardtOptimizer;
import org.orekit.attitudes.AttitudeProvider;
import org.orekit.attitudes.NadirPointing;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.bodies.OneAxisEllipsoid;
import org.orekit.estimation.leastsquares.BatchLSEstimator;
import org.orekit.estimation.measurements.ObservableSatellite;
import org.orekit.estimation.measurements.PV;
import org.orekit.forces.drag.DragForce;
import org.orekit.forces.drag.IsotropicDrag;
import org.orekit.forces.gravity.HolmesFeatherstoneAttractionModel;
import org.orekit.forces.gravity.OceanTides;
import org.orekit.forces.gravity.SolidTides;
import org.orekit.forces.gravity.ThirdBodyAttraction;
import org.orekit.forces.gravity.potential.GravityFieldFactory;
import org.orekit.forces.gravity.potential.NormalizedSphericalHarmonicsProvider;
import org.orekit.forces.radiation.IsotropicRadiationSingleCoefficient;
import org.orekit.forces.radiation.SolarRadiationPressure;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.models.earth.atmosphere.Atmosphere;
import org.orekit.models.earth.atmosphere.NRLMSISE00;
import org.orekit.models.earth.atmosphere.data.MarshallSolarActivityFutureEstimation;
import org.orekit.orbits.CartesianOrbit;
import org.orekit.orbits.Orbit;
import org.orekit.orbits.PositionAngleType;
import org.orekit.propagation.Propagator;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.conversion.DormandPrince853IntegratorBuilder;
import org.orekit.propagation.conversion.NumericalPropagatorBuilder;
import org.orekit.time.AbsoluteDate;
import org.orekit.time.TimeScalesFactory;
import org.orekit.utils.Constants;
import org.orekit.utils.IERSConventions;
import org.orekit.utils.PVCoordinates;

import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-08-28
 **/
@Slf4j
public class BatchLSEstimatorSatelliteStatePredictor {
    private final OneAxisEllipsoid earth;
    private final Frame ecef;
    private final Frame eci;
    private final BatchLSEstimator estimator;
    private Propagator propagator;

    /**
     * 构造函数
     *
     * @param initialDataList 过去24小时的卫星GNSS数据列表
     */
    public BatchLSEstimatorSatelliteStatePredictor(List<GnssPvtData> initialDataList) {
        // 初始化坐标系
        this.ecef = FramesFactory.getITRF(IERSConventions.IERS_2010, true);
        this.eci = FramesFactory.getEME2000();

        /* 创建初始轨道 */
        // 使用初始数据设置初始状态
        GnssPvtData firstGnssPvtData = initialDataList.getFirst();
        PVCoordinates initialPVEcef = new PVCoordinates(
                new Vector3D(firstGnssPvtData.getPositionX(), firstGnssPvtData.getPositionY(), firstGnssPvtData.getPositionZ()),
                new Vector3D(firstGnssPvtData.getVelocityX(), firstGnssPvtData.getVelocityY(), firstGnssPvtData.getVelocityZ())
        );
        // 转换初始状态到ECI坐标系
        AbsoluteDate initialDate = AbsoluteDateUtil.utc8ToAbsoluteDate(firstGnssPvtData.getGnssTime());
        PVCoordinates initialPVEci = ecef.getTransformTo(eci, initialDate).transformPVCoordinates(initialPVEcef);
        // 创建初始轨道，CartesianOrbit使用位置和速度向量描述轨道，适用于直接从位置和速度数据构建轨道的情况（如 GNSS 数据）。
        Orbit initialOrbit = new CartesianOrbit(initialPVEci, eci, initialDate, Constants.WGS84_EARTH_MU);

        /* 创建数值传播器构建器 */
        // 定义地球模型
        this.earth = new OneAxisEllipsoid(Constants.WGS84_EARTH_EQUATORIAL_RADIUS, Constants.WGS84_EARTH_FLATTENING, ecef);
        // 创建 Dormand-Prince 853 积分器
        DormandPrince853IntegratorBuilder dormandPrince853IntegratorBuilder = new DormandPrince853IntegratorBuilder(0.01, 1000, 0.001);
        // DormandPrince853IntegratorBuilder dormandPrince853IntegratorBuilder = new DormandPrince853IntegratorBuilder(1.0e-6, 1000.0, 0.001);
        // 使用 NadirPointing 姿态提供器
        AttitudeProvider attitudeProvider = new NadirPointing(eci, earth);
        // 创建数值传播器构建器
        NumericalPropagatorBuilder propagatorBuilder = new NumericalPropagatorBuilder(
                initialOrbit,
                dormandPrince853IntegratorBuilder,
                PositionAngleType.TRUE,
                1.0,
                attitudeProvider);
        // 设置卫星质量
        double satelliteMass = 51.134 + 0.366; // 净重 + 燃料质量
        propagatorBuilder.setMass(satelliteMass);
        // 添加传播器的各种力模型
        addForceModels(propagatorBuilder);

        /* 创建最小二乘优化器 */
        LeastSquaresOptimizer optimizer = new LevenbergMarquardtOptimizer();
        // 创建 BatchLSEstimator
        this.estimator = new BatchLSEstimator(optimizer, propagatorBuilder);
        // 设置收敛阈值和最大迭代次数
        final int maxIterations = 1000;
        // final int maxIterations = 200;
        // estimator.setParametersConvergenceThreshold(1.0e-3);
        estimator.setParametersConvergenceThreshold(1.0e-5);
        estimator.setMaxIterations(maxIterations);
        estimator.setMaxEvaluations(maxIterations << 1);
        // 添加测量数据
        ObservableSatellite satellite = new ObservableSatellite(0);
        for (GnssPvtData gnssData : initialDataList) {
            PVCoordinates pvEcef = new PVCoordinates(
                    new Vector3D(gnssData.getPositionX(), gnssData.getPositionY(), gnssData.getPositionZ()),
                    new Vector3D(gnssData.getVelocityX(), gnssData.getVelocityY(), gnssData.getVelocityZ())
            );

            // 转换到ECI
            AbsoluteDate gnssDataTime = AbsoluteDateUtil.utc8ToAbsoluteDate(gnssData.getGnssTime());
            PVCoordinates pvEci = ecef.getTransformTo(eci, gnssDataTime).transformPVCoordinates(pvEcef);

            // 根据 GNSS 接收机的实时定位精度和实时测速精度设置测量误差
            double sigmaPosition = 10.0; // 实时定位精度：≤10m (RMS)
            double sigmaVelocity = 0.2;  // 实时测速精度：≤0.2m/s (RMS)

            // 调整测量权重为1.0（中性）
            final double baseWeight = 1.0;
            PV pvMeasurement = new PV(
                    gnssDataTime,
                    pvEci.getPosition(),
                    pvEci.getVelocity(),
                    sigmaPosition,
                    sigmaVelocity,
                    baseWeight,
                    satellite
            );

            estimator.addMeasurement(pvMeasurement);
        }

        // 执行估计
        try {
            log.info("开始轨道估计...");
            Propagator[] estimatedPropagators = estimator.estimate();
            this.propagator = estimatedPropagators[0];
            propagator.getInitialState().getOrbit();
            log.info("轨道估计完成。迭代次数: " + estimator.getIterationsCount());
        } catch (Exception e) {
            log.error("轨道估计失败", e);
           throw new InvalidParamException("轨道估计失败", e);
        }
    }

    /**
     * 配置和添加影响卫星轨道的各种力模型到传播器构建器。
     *
     * @param propagatorBuilder 传播器构建器，用于配置和构建卫星的数值传播器
     */
    private void addForceModels(NumericalPropagatorBuilder propagatorBuilder) {
        /* 添加地球引力场模型 */
        // 加载 EGM2008 重力场模型，设置阶数和次数为 70
        NormalizedSphericalHarmonicsProvider gravityProvider = GravityFieldFactory.getNormalizedProvider(70, 70);
        propagatorBuilder.addForceModel(new HolmesFeatherstoneAttractionModel(eci, gravityProvider));

        /* 添加大气阻力模型 */
        final double crossSectionalArea = 0.217;  // 实际的迎风面积（平方米）
        final double dragCoefficient = 3.48;  // 实际的气阻系数
        // 创建 NRLMSISE-00 大气模型
        MarshallSolarActivityFutureEstimation msafe = new MarshallSolarActivityFutureEstimation(
                MarshallSolarActivityFutureEstimation.DEFAULT_SUPPORTED_NAMES,
                MarshallSolarActivityFutureEstimation.StrengthLevel.AVERAGE);
        Atmosphere atmosphere = new NRLMSISE00(msafe, CelestialBodyFactory.getSun(), this.earth);
        // 创建大气阻力力模型
        DragForce dragForce = new DragForce(atmosphere, new IsotropicDrag(crossSectionalArea, dragCoefficient));
        // 添加大气阻力模型到传播器构建器
        propagatorBuilder.addForceModel(dragForce);

        /* 添加光压模型 */
        double srpArea = 0.98; // 光压面积（平方米）
        double srpCoefficient = 1.0; // 光压系数
        IsotropicRadiationSingleCoefficient isotropicRadiationSingleCoefficient = new IsotropicRadiationSingleCoefficient(srpArea, srpCoefficient);
        SolarRadiationPressure srpForceModel = new SolarRadiationPressure(CelestialBodyFactory.getSun(), this.earth, isotropicRadiationSingleCoefficient);
        propagatorBuilder.addForceModel(srpForceModel);

        /* 添加第三体引力（太阳和月球） */
        // 添加太阳引力
        propagatorBuilder.addForceModel(new ThirdBodyAttraction(CelestialBodyFactory.getSun()));
        // 添加月球引力（影响小）
        propagatorBuilder.addForceModel(new ThirdBodyAttraction(CelestialBodyFactory.getMoon()));

        /* 添加地球极移效应（影响小） */
        SolidTides solidTides = new SolidTides(
                this.ecef,
                Constants.WGS84_EARTH_EQUATORIAL_RADIUS, Constants.WGS84_EARTH_MU,
                gravityProvider.getTideSystem(), IERSConventions.IERS_2010,
                TimeScalesFactory.getUT1(IERSConventions.IERS_2010, true));
        propagatorBuilder.addForceModel(solidTides);

        /* 添加海洋潮汐效应（影响小） */
        OceanTides oceanTides = new OceanTides(
                this.ecef,
                Constants.WGS84_EARTH_EQUATORIAL_RADIUS, Constants.WGS84_EARTH_MU,
                21, 21, IERSConventions.IERS_2010,
                TimeScalesFactory.getUT1(IERSConventions.IERS_2010, true));
        propagatorBuilder.addForceModel(oceanTides);
    }

    /**
     * 预测指定时间的卫星状态
     *
     * @param predictionTime 预测时间
     * @return 预测的卫星状态
     */
    public synchronized SatelliteState predict(AbsoluteDate predictionTime) {
        if (this.propagator == null) {
            throw new IllegalStateException("轨道尚未估计");
        }

        // 传播到预测时间
        SpacecraftState predictedState = propagator.propagate(predictionTime);
        PVCoordinates pvEci = predictedState.getPVCoordinates();

        // 将ECI坐标转换回ECEF坐标
        PVCoordinates pvEcef = eci.getTransformTo(ecef, predictionTime).transformPVCoordinates(pvEci);

        return SatelliteState.builder()
                .x(pvEcef.getPosition().getX())
                .y(pvEcef.getPosition().getY())
                .z(pvEcef.getPosition().getZ())
                .vx(pvEcef.getVelocity().getX())
                .vy(pvEcef.getVelocity().getY())
                .vz(pvEcef.getVelocity().getZ())
                .time(AbsoluteDateUtil.toUTC8LocaldateTime(predictionTime))
                .build();
    }
}