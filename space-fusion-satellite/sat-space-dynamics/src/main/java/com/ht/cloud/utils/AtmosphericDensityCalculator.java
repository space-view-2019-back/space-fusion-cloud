package com.ht.cloud.utils;

import com.ht.cloud.model.bo.geo.TLE;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.sf.core.utils.DateUtil;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.orekit.bodies.BodyShape;
import org.orekit.bodies.CelestialBodyFactory;
import org.orekit.data.DataContext;
import org.orekit.frames.FramesFactory;
import org.orekit.models.earth.atmosphere.Atmosphere;
import org.orekit.models.earth.atmosphere.NRLMSISE00;
import org.orekit.models.earth.atmosphere.NRLMSISE00InputParameters;
import org.orekit.models.earth.atmosphere.data.MarshallSolarActivityFutureEstimation;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.analytical.tle.TLEPropagator;
import org.orekit.time.AbsoluteDate;
import org.orekit.time.TimeScale;
import org.orekit.utils.ExtendedPositionProvider;
import org.orekit.utils.IERSConventions;
import org.orekit.utils.PVCoordinatesProvider;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-07-30
 **/
public class AtmosphericDensityCalculator {
    /**
     * 根据两行数和指定时间获取卫星所在位置的大气密度
     *
     * @param bTle TLE 对象，包含两行根数
     * @param date 指定的时间
     * @return 大气密度（kg/m³）
     * @throws Exception 如果初始化或计算过程中出现问题
     */
    public static double getAtmosphericDensity(BTle bTle, AbsoluteDate date) throws Exception {
        // 创建TLE轨道模型
        TLEPropagator propagator = TLEPropagator.selectExtrapolator(new TLE(bTle));

        // 推导指定时间的状态
        SpacecraftState state = propagator.propagate(date);

        // 获取卫星位置
        Vector3D position = state.getPVCoordinates().getPosition();

        // 创建太阳位置提供者
        ExtendedPositionProvider sun = CelestialBodyFactory.getSun();

        // 创建地球形状
        BodyShape earth = OrekitUtil.getSimpleEopEarthModel();

        // 创建大气模型
        TimeScale utc = DataContext.getDefault().getTimeScales().getUTC();
        NRLMSISE00InputParameters parameters = new MarshallSolarActivityFutureEstimation(MarshallSolarActivityFutureEstimation.DEFAULT_SUPPORTED_NAMES, MarshallSolarActivityFutureEstimation.StrengthLevel.AVERAGE);
        Atmosphere atmosphere = new NRLMSISE00(parameters, sun, earth, utc);

        // 获取大气密度
        return atmosphere.getDensity(date, position, FramesFactory.getITRF(IERSConventions.IERS_2010, true));
    }

    public static void main(String[] args) {
        OrekitUtil.init();
        try {
            String line1 = "1 49319U 21091E   24204.79421815  .00015138  00000-0  50099-3 0  9992";
            String line2 = "2 49319  97.4484  37.9552 0011337 324.3658  35.6825 15.31360512154029";

            AbsoluteDate date = AbsoluteDateUtil.utcToAbsoluteDate(DateUtil.toLocalDateTime("2024-07-23 05:00:00"));

            // 获取大气密度
            double density = getAtmosphericDensity(new BTle(line1, line2), date);

            System.out.println("大气密度: " + density + " kg/m³");
            System.out.println("大气密度: " + density * 1e9 + " g/km³");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
