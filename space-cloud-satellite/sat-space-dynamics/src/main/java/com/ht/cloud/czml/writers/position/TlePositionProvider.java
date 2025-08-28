package com.ht.cloud.czml.writers.position;

import cesiumlanguagewriter.Cartesian;
import cesiumlanguagewriter.JulianDate;
import com.ht.cloud.czml.data.CartesianTimeList;
import com.ht.cloud.model.bo.geo.TLE;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.ht.cloud.utils.date.JulianDateUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.propagation.SpacecraftState;
import org.orekit.propagation.analytical.tle.TLEPropagator;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.PVCoordinates;

import java.util.ArrayList;
import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-02-11
 **/
@Data
@EqualsAndHashCode(callSuper = false)
public class TlePositionProvider extends PositionInfoProvider {
    private BTle tle;

    @Override
    public CartesianTimeList generateTimeList() {
        CartesianTimeList cartesianTimeList = new CartesianTimeList();
        List<JulianDate> times = new ArrayList<>();
        List<Cartesian> positions = new ArrayList<>();

        // 前后推导传入周期
        AbsoluteDate startDate = AbsoluteDateUtil.utc8ToAbsoluteDate(this.startTime.minusHours(this.predictionPeriodHours));
        AbsoluteDate endDate = AbsoluteDateUtil.utc8ToAbsoluteDate(this.startTime.plusHours(this.predictionPeriodHours));
        // 使用TLE数据创建TLEPropagator
        TLE tle = new TLE(this.tle);
        TLEPropagator propagator = TLEPropagator.selectExtrapolator(tle);

        Frame inertialFrame = FramesFactory.getEME2000();
        for (AbsoluteDate date = startDate; date.compareTo(endDate) <= 0; date = date.shiftedBy(this.timeStep)) {
            SpacecraftState state = propagator.propagate(date);
            PVCoordinates pvCoordinates = state.getPVCoordinates(inertialFrame);

            times.add(JulianDateUtil.toJulianDate(date));
            positions.add(new Cartesian(pvCoordinates.getPosition().getX(), pvCoordinates.getPosition().getY(), pvCoordinates.getPosition().getZ()));
        }

        cartesianTimeList.setPositions(positions);
        cartesianTimeList.setTimes(times);
        return cartesianTimeList;
    }
}