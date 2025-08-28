package com.ht.cloud.telemetry.param.factory;

import com.ht.cloud.model.entity.BParam;
import lombok.Getter;
import lombok.Setter;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2022-06-20
 **/

@Getter
@Setter
public class YTParamDataFactory extends CustomFunctionFactory {
    public YTParamDataFactory(BParam param) {
        super(param);
    }

    /**
     * 计算△a
     */
    // public Double produceDeltaA(Long taskId) throws ParamDataNullException {
    //     LocalDateTime satelliteTime = DateUtil.toLocalDateTime(CacheManager.getSatelliteTime(super.satelliteId, taskId, DelayFlagEnum.REALTIME));
    //     BTle bTle = SpringUtil.getBean(IBTleService.class).getLatest(super.satelliteId, satelliteTime);
    //     TLE tle = new TLE(bTle.getTleLine1(), bTle.getTleLine2());
    //
    //     double zd063 = CacheManager.getParamValue(taskId, super.satelliteId, "ZD063", DelayFlagEnum.REALTIME);
    //     double revsPerDay = tle.getRevsPerDay();
    //     return Math.abs((zd063 / 1000) - (42241.097730 / Math.pow(revsPerDay, 2.0 / 3.0)));
    // }
    //
    // /**
    //  * 计算△u
    //  */
    // public Double produceDeltaU(Long taskId) throws ParamDataNullException {
    //     LocalDateTime satelliteTime = DateUtil.toLocalDateTime(CacheManager.getSatelliteTime(super.satelliteId, taskId, DelayFlagEnum.REALTIME));
    //     BTle bTle = SpringUtil.getBean(IBTleService.class).getLatest(satelliteId, satelliteTime);
    //     TLE tle = new TLE(bTle.getTleLine1(), bTle.getTleLine2());
    //
    //     double epoch = tle.getEpoch();
    //     double perigeeArgumentDeg = tle.getPerigeeArgumentDeg();
    //     double meanAnomalyDeg = tle.getMeanAnomalyDeg();
    //     double revsPerDay = tle.getRevsPerDay();
    //
    //     double zd062 = CacheManager.getParamValue(taskId, super.satelliteId, "ZD062", DelayFlagEnum.REALTIME);
    //     double yy001 = CacheManager.getParamValue(taskId, super.satelliteId, "YY001", DelayFlagEnum.REALTIME);
    //     double yy002 = CacheManager.getParamValue(taskId, super.satelliteId, "YY002", DelayFlagEnum.REALTIME);
    //     return Math.abs(zd062 - (perigeeArgumentDeg + meanAnomalyDeg + (revsPerDay / 240.0) * (yy001 + (yy002 / 1000) - 86400 * (2190 + epoch))) % 360);
    // }
    //
    // /**
    //  * 计算△Ω
    //  */
    // public Double produceDeltaΩ(Long taskId) throws ParamDataNullException {
    //     LocalDateTime satelliteTime = DateUtil.toLocalDateTime(CacheManager.getSatelliteTime(super.satelliteId, taskId, DelayFlagEnum.REALTIME));
    //     BTle bTle = SpringUtil.getBean(IBTleService.class).getLatest(satelliteId, satelliteTime);
    //     TLE tle = new TLE(bTle.getTleLine1(), bTle.getTleLine2());
    //
    //     double zd059 = CacheManager.getParamValue(taskId, super.satelliteId, "ZD059", DelayFlagEnum.REALTIME);
    //     double yy001 = CacheManager.getParamValue(taskId, super.satelliteId, "YY001", DelayFlagEnum.REALTIME);
    //     double yy002 = CacheManager.getParamValue(taskId, super.satelliteId, "YY002", DelayFlagEnum.REALTIME);
    //
    //     double epoch = tle.getEpoch();
    //     double iDeg = tle.getIDeg();
    //     double raanDeg = tle.getRaanDeg();
    //     Double revsPerDay = tle.getRevsPerDay();
    //     return Math.abs(zd059 - raanDeg + 0.013336763 * Math.pow(revsPerDay, 7.0 / 3) * ((yy001 + yy002 / 1000) / 86400 - 2190 - epoch) * Math.cos(Math.PI * iDeg / 180));
    // }
}
