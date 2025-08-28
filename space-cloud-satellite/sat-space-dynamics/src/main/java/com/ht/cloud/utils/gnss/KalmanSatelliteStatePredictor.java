package com.ht.cloud.utils.gnss;

import com.ht.cloud.model.bo.SatelliteState;
import com.ht.cloud.model.bo.gnss.GnssPvtData;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.hipparchus.linear.Array2DRowRealMatrix;
import org.hipparchus.linear.RealMatrix;
import org.orekit.attitudes.AttitudeProvider;
import org.orekit.attitudes.NadirPointing;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.bodies.OneAxisEllipsoid;
import org.orekit.estimation.measurements.ObservableSatellite;
import org.orekit.estimation.measurements.ObservedMeasurement;
import org.orekit.estimation.measurements.PV;
import org.orekit.estimation.sequential.ConstantProcessNoise;
import org.orekit.estimation.sequential.KalmanEstimator;
import org.orekit.estimation.sequential.KalmanEstimatorBuilder;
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

import java.util.ArrayList;
import java.util.List;

/**
 * KalmanSatelliteStatePredictor 类封装了使用卡尔曼滤波器根据 GNSS 数据预测卫星状态的功能。
 */
public class KalmanSatelliteStatePredictor {
    private final OneAxisEllipsoid earth;
    private final KalmanEstimator kalmanEstimator;
    private final ObservableSatellite satellite;
    private Propagator[] propagators;
    private final Frame ecef;
    private final Frame eci;

    /**
     * 构造函数使用初始 GNSS 数据集初始化卡尔曼滤波器。
     *
     * @param initialDataList 用于配置卡尔曼滤波器的初始 GNSS 数据集。
     */
    public KalmanSatelliteStatePredictor(List<GnssPvtData> initialDataList) {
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
        DormandPrince853IntegratorBuilder dormandPrince853IntegratorBuilder = new DormandPrince853IntegratorBuilder(0.001, 1000, 0.001);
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

        /* 设置初始协方差和过程噪声 */
        // 对于8秒更新频率，可以假设位置的不确定性在几十米范围内，速度在厘米/秒范围内
        final double[] cartesianOrbitalP = {50.0, 50.0, 50.0, 0.05, 0.05, 0.05};
        // 过程噪声应该反映8秒内可能的状态变化
        final double[] cartesianOrbitalQ = {0.01, 0.01, 0.01, 0.0001, 0.0001, 0.0001};

        RealMatrix initialCovariance = new Array2DRowRealMatrix(6, 6);
        RealMatrix processNoise = new Array2DRowRealMatrix(6, 6);
        for (int i = 0; i < 6; ++i) {
            initialCovariance.setEntry(i, i, cartesianOrbitalP[i]);
            processNoise.setEntry(i, i, cartesianOrbitalQ[i]);
        }
        ConstantProcessNoise constantProcessNoise = new ConstantProcessNoise(initialCovariance, processNoise);

        // 创建ObservableSatellite对象，用于关联测量
        this.satellite = new ObservableSatellite(0);

        KalmanEstimatorBuilder kalmanBuilder = new KalmanEstimatorBuilder()
                .addPropagationConfiguration(propagatorBuilder, constantProcessNoise);
        this.kalmanEstimator = kalmanBuilder.build();

        // 初始化卡尔曼滤波器
        processMeasurements(initialDataList);
    }

    /**
     * 处理初始的 GNSS 数据集以初始化卡尔曼滤波器。
     *
     * @param dataSet GNSS 数据集。
     */
    private void processMeasurements(List<GnssPvtData> dataSet) {
        List<ObservedMeasurement<?>> measurements = new ArrayList<>();
        for (GnssPvtData gnssData : dataSet) {
            PVCoordinates pvEcef = new PVCoordinates(
                    new Vector3D(gnssData.getPositionX(), gnssData.getPositionY(), gnssData.getPositionZ()),
                    new Vector3D(gnssData.getVelocityX(), gnssData.getVelocityY(), gnssData.getVelocityZ())
            );

            // 转换到ECI
            AbsoluteDate gnssDataTime = AbsoluteDateUtil.utc8ToAbsoluteDate(gnssData.getGnssTime());
            PVCoordinates pvEci = ecef.getTransformTo(eci, gnssDataTime).transformPVCoordinates(pvEcef);

            // 根据 GNSS 接收机的实时定位精度和实时测速精度设置测量误差，这里经过测试扩大一倍
            double sigmaPosition = 20.0; // 实时定位精度：≤10m (RMS)
            double sigmaVelocity = 0.4;  // 实时测速精度：≤0.2m/s (RMS)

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

            // 添加测量到测量列表中
            measurements.add(pvMeasurement);
        }

        // 处理所有测量数据并获取传播器，存储在类字段中
        this.propagators = kalmanEstimator.processMeasurements(measurements);
    }

    /**
     * 配置和添加影响卫星轨道的各种力模型到传播器构建器。
     *
     * @param propagatorBuilder 传播器构建器，用于配置和构建卫星的数值传播器
     */
    private void addForceModels(NumericalPropagatorBuilder propagatorBuilder) {
        /* 添加地球引力场模型 */
        // 加载 EGM2008 重力场模型，设置阶数和次数为 120（高精度，低精度设置为50就可以）
        NormalizedSphericalHarmonicsProvider gravityProvider = GravityFieldFactory.getNormalizedProvider(120, 120);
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
     * 使用卡尔曼滤波器预测在指定时间的卫星状态。
     *
     * @param predictionTime 需要预测的时间。
     * @return 给定时间点的预测卫星状态。
     */
    public synchronized SatelliteState predict(AbsoluteDate predictionTime) {
        if (propagators == null || propagators.length == 0) {
            throw new IllegalStateException("卡尔曼滤波器未能生成有效的传播器。");
        }

        // 使用存储的传播器预测指定时间点的状态
        SpacecraftState predictedState = propagators[0].propagate(predictionTime);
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