package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBTleService;
import com.ht.cloud.utils.AscendingNodeUtil;
import com.sf.core.model.bo.CommonResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2022-09-13
 **/
@Slf4j
@RestController
@RequestMapping("/propagate")
public class PropagateController {

    @Autowired
    private IBTleService tleService;

    @Autowired
    private IBSatelliteService satelliteService;

    @RequestMapping("/propagatePeriodNumber")
    public CommonResponse<Integer> propagatePeriodNumber(
            Long satelliteId,
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime taskStartTime) {
        /* 获取卫星轨道周期计数偏移量 */
        BSatellite satellite = satelliteService.getById(satelliteId);
        Integer periodNumOffset = satellite.getPeriodNumOffset();
        if (ObjectUtil.isNull(periodNumOffset)) {
            throw new RuntimeException(String.format("卫星[%s]未设置与地面站的轨道周期计数偏差", satelliteId));
        }

        /* 寻找最近两行 */
        BTle tle = CacheManager.getClosestTle(satelliteId, taskStartTime);
        if (ObjectUtil.isNull(tle)) {
            throw new RuntimeException(String.format("卫星[%s]找不到最近两行数！", satelliteId));
        }

        /* 寻找两行时间最近的升交点赤经 */
        LocalDateTime tleTime = tle.getTleTime();
        LocalDateTime startTime = tleTime.minusMinutes(100);
        List<LocalDateTime> ascendingNodeTimes = AscendingNodeUtil.propagateAscendingNodeTimes(tle, startTime, tleTime);
        if (CollectionUtil.isEmpty(ascendingNodeTimes)) {
            throw new RuntimeException(String.format("过升交点时间推导失败！start：[%s]，end：[%s]", startTime, tleTime));
        }

        /* 计算给定时间的轨道周期 */
        // 设置基准时间、基准周期、轨道周期纳秒
        LocalDateTime baseTime = ascendingNodeTimes.get(0);
        int basePeriodNum = tle.getTotalOrbitalPeriod();
        Long orbitalPeriodNanoSec = tle.getOrbitalPeriod();
        int propagatePeriodNum = propagatePeriodNumber(taskStartTime, baseTime, basePeriodNum, orbitalPeriodNanoSec) + periodNumOffset;
        log.info("推导卫星[{}]轨道周期成功！时间[{}]的任务对应的轨道周期为[{}]！", satellite.getCnName(), taskStartTime, propagatePeriodNum);

        return CommonResponse.success(propagatePeriodNum);
    }

    /**
     * 获取时间段的平均推到周期
     *
     * @param satelliteId
     * @param startTime
     * @param endTime
     * @return
     */
    @RequestMapping("/getOrbitalPeriod")
    public CommonResponse<Long> getOrbitalPeriod(
            Long satelliteId,
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
        /* 获取卫星轨道周期计数偏移量 */
        BSatellite satellite = satelliteService.getById(satelliteId);
        if (ObjectUtil.isNull(satellite)) {
            return CommonResponse.error("当前卫星不存在两行数");
        }
        List<BTle> tleList = tleService.lambdaQuery().eq(BTle::getSatelliteId, satelliteId).between(BTle::getTleTime, startTime, endTime).list();
        if (CollectionUtil.isEmpty(tleList)) {
            return CommonResponse.error("当前卫星不存在两行数");
        }
        AtomicLong orbitalPeriodTotal = new AtomicLong(0L);
        tleList.forEach(bTle -> {
            orbitalPeriodTotal.getAndAdd(bTle.getOrbitalPeriod());
        });
        // 计算出平均周期的纳秒值并转化为分钟
        return CommonResponse.success(TimeUnit.NANOSECONDS.toMinutes((orbitalPeriodTotal.get() / tleList.size())));
    }

    /**
     * 推测给定时间轨道周期数
     *
     * @param guessTime             给定时间
     * @param passAscendingNodeTime 最近的过升交点时间
     * @param periodNum             轨道周期数
     * @param orbitalPeriodNanoSec  轨道周期（纳秒）
     */
    private Integer propagatePeriodNumber(LocalDateTime guessTime,
                                          LocalDateTime passAscendingNodeTime,
                                          Integer periodNum,
                                          Long orbitalPeriodNanoSec) {
        boolean positiveSearch = !guessTime.isBefore(passAscendingNodeTime);

        LocalDateTime start = null;
        LocalDateTime end;
        int guessPeriodNum = periodNum;
        while (true) {
            if (positiveSearch) {
                if (ObjectUtil.isNull(start)) {
                    start = passAscendingNodeTime;
                } else {
                    start = start.plusNanos(orbitalPeriodNanoSec);
                }
                end = start.plusNanos(orbitalPeriodNanoSec);
            } else {
                if (ObjectUtil.isNull(start)) {
                    start = passAscendingNodeTime.minusNanos(orbitalPeriodNanoSec);
                } else {
                    start = start.minusNanos(orbitalPeriodNanoSec);
                }
                end = start.plusNanos(orbitalPeriodNanoSec);
            }

            if (!positiveSearch) {
                guessPeriodNum--;
            }
            // log.info("当前周期数[{}]，开始时间[{}]，结束时间[{}]", guessPeriodNum, DateUtil.formatByDefault(start), DateUtil.formatByDefault(end));
            if ((start.isBefore(guessTime) || start.isEqual(guessTime)) &&
                    (end.isAfter(guessTime) || end.isEqual(guessTime))) {
                break;
            }

            if (positiveSearch) {
                guessPeriodNum++;
            }
        }
        // log.info("轨道周期推导完毕，推测轨道周期为[{}]", guessPeriodNum);
        return guessPeriodNum;
    }
}
