package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBTleService;
import com.ht.cloud.utils.AscendingNodeUtil;
import com.sf.api.dto.space.OrbitalPeriodDTO;
import com.sf.api.dto.space.PeriodNumberDTO;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 轨道周期接口
 */
@Tag(name = "propagateController", description = "轨道周期相关的接口，包括轨道周期数推导、平均轨道周期计算等功能")
@Slf4j
@RestController
@RequestMapping("/propagate")
@SatPermission(apiDesc = "轨道周期",satellite = true)
public class PropagateController {

    @Autowired
    private IBTleService tleService;

    @Autowired
    private IBSatelliteService satelliteService;

    /**
     * 推导轨道周期数
     */
    @Operation(summary = "推导轨道周期数", description = "根据给定的时间和卫星信息，推导对应的轨道周期数")
    @SatPermission(apiDesc = "推导轨道周期数", satellite = true)
    @PostMapping("/propagatePeriodNumber")
    public CommonResponse<Integer> propagatePeriodNumber(@RequestBody @Valid PeriodNumberDTO periodNumberDTO) {
        /* 获取卫星轨道周期计数偏移量 */
        BSatellite satellite = satelliteService.getById(periodNumberDTO.getSatelliteId());
        Integer periodNumOffset = satellite.getPeriodNumOffset();
        if (ObjectUtil.isNull(periodNumOffset)) {
           throw new InvalidParamException(String.format("卫星[%s]未设置与地面站的轨道周期计数偏差", periodNumberDTO.getSatelliteId()));
        }

        LocalDateTime taskStartTime =  periodNumberDTO.getStartTime();
        /* 寻找最近两行 */
        BTle tle = CacheManager.getClosestTle(periodNumberDTO.getSatelliteId(), taskStartTime);
        if (ObjectUtil.isNull(tle)) {
           throw new InvalidParamException(String.format("卫星[%s]找不到最近两行数！", periodNumberDTO.getSatelliteId()));
        }

        /* 寻找两行时间最近的升交点赤经 */
        LocalDateTime tleTime = tle.getTleTime();
        LocalDateTime startTime = tleTime.minusMinutes(100);
        List<LocalDateTime> ascendingNodeTimes = AscendingNodeUtil.propagateAscendingNodeTimes(tle, startTime, tleTime);
        if (CollectionUtil.isEmpty(ascendingNodeTimes)) {
           throw new InvalidParamException(String.format("过升交点时间推导失败！start：[%s]，end：[%s]", startTime, tleTime));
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
     * 获取时间段的平均轨道周期
     */
    @Operation(summary = "获取平均轨道周期", description = "计算指定时间段内卫星的平均轨道周期（单位：分钟）")
    @SatPermission(apiDesc = "获取时间段的平均轨道周期", satellite = true)
    @PostMapping("/getOrbitalPeriod")
    public CommonResponse<Long> getOrbitalPeriod(@RequestBody @Valid OrbitalPeriodDTO orbitalPeriodDTO) {
        List<BTle> tleList = tleService.lambdaQuery().eq(BTle::getSatelliteId, orbitalPeriodDTO.getSatelliteId())
                .between(BTle::getTleTime, orbitalPeriodDTO.getStartTime(), orbitalPeriodDTO.getEndTime()).list();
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
