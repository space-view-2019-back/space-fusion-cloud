package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.model.bo.formation.ManualSatelliteDTO;
import com.ht.cloud.model.bo.formation.OrbitControlPlanConfig;
import com.ht.cloud.model.bo.formation.OrbitalFormationParamCfg;
import com.ht.cloud.model.bo.tle.TleParse;
import com.ht.cloud.model.dto.QuerySateFormationDto;
import com.ht.cloud.model.dto.QuerySatellitesDTO;
import com.ht.cloud.model.dto.formation.SatelliteCtlDeployDTO;
import com.ht.cloud.model.dto.orbit.QueryMeanOrbitDTO;
import com.ht.cloud.model.dto.orbit.QueryMeanOrbitElementDTO;
import com.ht.cloud.model.dto.orbit.QuerySignSatMeanOrbitDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.SatelliteFormationParamTypeEnum;
import com.ht.cloud.model.vo.SateFormationVo;
import com.ht.cloud.model.vo.orbit.MeanOrbitElementVO;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.ISatTelemetryStatisticsFeignService;
import com.ht.cloud.thread.AlneMeanOrbitThread;
import com.ht.cloud.utils.SatelliteFormationUtil;
import com.ht.cloud.utils.orbit.OrbitUtil;
import com.sf.api.feign.SatBasicFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.utils.JacksonUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;


/**
 * 轨道接口
 */
@Tag(name = "orbitController", description = "轨道相关的接口，包括卫星编队、平根轨道查询等功能")
@SatPermission(apiDesc = "轨道接口", satellite = true)
@Slf4j
@RestController
@RequestMapping("/orbit")
public class OrbitController {

    @Autowired
    private IBTleService tleService;


    @Autowired
    private IBProviderServiceNotifyService notifyService;

    @Autowired
    private IBTleParseResultService tleParseResultService;


    /**
     * 卫星编队
     */
    @Operation(summary = "卫星编队", description = "查询指定时间的卫星编队信息")
    @SatPermission(apiDesc = "卫星编队")
    @PostMapping("/sateFormation")
    public CommonResponse<SateFormationVo> sateFormation(@RequestBody @Valid QuerySateFormationDto sateFormationDto) {
        return CommonResponse.success(tleService.sateFormation(sateFormationDto));
    }


    /**
     * 卫星编队测试
     */
    @Operation(summary = "卫星编队测试", description = "测试卫星编队功能并推送结果")
    @SatPermission(apiDesc = "卫星编队测试")
    @PostMapping("/sateFormationTest")
    public CommonResponse<SateFormationVo> sateFormationTest(@RequestBody @Valid QuerySateFormationDto sateFormationDto) {
        notifyService.pushSatelliteFormation(tleService.sateFormation(sateFormationDto));
        return CommonResponse.success(null);
    }

    /**
     * 获取某时刻的平根轨道列表
     */
    @Operation(summary = "获取平根轨道列表", description = "查询指定时间范围内多个卫星的平根轨道数据列表")
    @SatPermission(apiDesc = "获取某时刻的平根轨道列表")
    @PostMapping("/meanOrbitList")
    public CommonResponse<?> meanOrbitList(@RequestBody @Valid QueryMeanOrbitDTO queryMeanOrbitDTO) {

        List<BTleParseResult> tleParseResultList = tleParseResultService.lambdaQuery()
                .between(BTleParseResult::getEpochTime,queryMeanOrbitDTO.getStartTime(),queryMeanOrbitDTO.getEndTime())
                .in(BTleParseResult::getSatelliteId,queryMeanOrbitDTO.getSatelliteIds()).orderByDesc(BTleParseResult::getSatelliteId)
                .eq(BTleParseResult::getTleParse,Boolean.FALSE)
                .orderByDesc(BTleParseResult::getEpochTime).list();
        tleParseResultList.forEach(item->{
            item.setSatelliteName(CacheManager.satelliteIdToBSatelliteCache.get(item.getSatelliteId()).getCnName());
        });
        return CommonResponse.success(tleParseResultList);
    }

    /**
     * 获取某时刻的平根轨道图表
     */
    @Operation(summary = "获取平根轨道图表", description = "查询指定卫星在时间范围内的平根轨道图表数据，包括RAAN、倾角、近地点幅角、半长轴、偏心率等参数")
    @SatPermission(apiDesc = "获取某时刻的平根轨道图表")
    @PostMapping("/meanOrbitChart")
    public CommonResponse<?> meanOrbitChart(@RequestBody @Valid QuerySignSatMeanOrbitDTO queryMeanOrbitDTO) {

        List<BTleParseResult> tleParseResultList = tleParseResultService.lambdaQuery()
                .eq(BTleParseResult::getSatelliteId,queryMeanOrbitDTO.getSatelliteId())
                .between(BTleParseResult::getEpochTime,queryMeanOrbitDTO.getStartTime(),queryMeanOrbitDTO.getEndTime())
                .eq(BTleParseResult::getTleParse,Boolean.FALSE)
                .orderByAsc(BTleParseResult::getEpochTime).list();

        Map<String, List<List<Object>>> chartData = new HashMap<>();

        if (tleParseResultList != null && !tleParseResultList.isEmpty()) {
            // Collections.reverse(tleParseResultList);
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            List<List<Object>> raanDataPoints = new ArrayList<>();
            List<List<Object>> inclinationDataPoints = new ArrayList<>();
            List<List<Object>> argOfPerigeeDataPoints = new ArrayList<>();
            List<List<Object>> smaDataPoints = new ArrayList<>();
            List<List<Object>> eccentricityDataPoints = new ArrayList<>();
            List<List<Object>> localTimeDnDataPoints = new ArrayList<>();
            /**
             * 平均轨道高度
             */
            List<List<Object>> orbitAvgHeightDataPoints = new ArrayList<>();

            /**
             * 近地点高度
             */
            List<List<Object>> perigeeHeightDataPoints = new ArrayList<>();

            for (BTleParseResult result : tleParseResultList) {
                String formattedTime = result.getEpochTime().format(formatter);
                raanDataPoints.add(List.of(formattedTime, result.getRaan()));
                inclinationDataPoints.add(List.of(formattedTime, result.getInclination()));
                argOfPerigeeDataPoints.add(List.of(formattedTime, result.getArgOfPerigee()));
                smaDataPoints.add(List.of(formattedTime, result.getSemiMajorAxis()));
                eccentricityDataPoints.add(List.of(formattedTime, result.getEccentricity()));
                localTimeDnDataPoints.add(List.of(formattedTime,result.getLocalTimeDn()));
                orbitAvgHeightDataPoints.add(List.of(formattedTime,result.getSemiMajorAxis()- OrbitUtil.RE));
                perigeeHeightDataPoints.add(List.of(formattedTime,result.getPerigeeHeight()));
            }

            chartData.put("raan", raanDataPoints);
            chartData.put("inclination", inclinationDataPoints);
            chartData.put("argOfPerigee", argOfPerigeeDataPoints);
            chartData.put("sma", smaDataPoints);
            chartData.put("eccentricity", eccentricityDataPoints);
            chartData.put("localTimeDn", localTimeDnDataPoints);
            chartData.put("orbitAvgHeight", orbitAvgHeightDataPoints);
            chartData.put("perigeeHeight", perigeeHeightDataPoints);
        }
        return CommonResponse.success(chartData);
    }

    /**
     * 获取某时刻的相对相位图
     */
    @Operation(summary = "获取相对相位图", description = "查询指定时刻多个卫星的相对相位图数据")
    @SatPermission(apiDesc = "获取某时刻的相对相位图")
    @PostMapping("/meanOrbitElementChart")
    public CommonResponse<?> meanOrbitElementChart(@RequestBody @Valid QueryMeanOrbitElementDTO queryMeanOrbitElementDTO) {
        List<BTleParseResult> tleParseResultList = tleParseResultService.findLatestParseResult(queryMeanOrbitElementDTO);
        Map<Integer, List<MeanOrbitElementVO>> chartData = new HashMap<>();
        //对应A-C E-G
        for (int idx = 1; idx <7; idx++) {
            chartData.put(idx,new ArrayList<>());
        }
        if (CollectionUtil.isNotEmpty(tleParseResultList)) {
            tleParseResultList.forEach(item->{
                String sat = CacheManager.satelliteIdToBSatelliteCache.get(item.getSatelliteId()).getCnName();
                chartData.get(1).add(new MeanOrbitElementVO(sat,item.getSemiMajorAxis(),item.getArgOfLatitude()));
                chartData.get(2).add(new MeanOrbitElementVO(sat,item.getSemiMajorAxis()- OrbitUtil.RE));
                chartData.get(3).add(new MeanOrbitElementVO(sat,item.getArgOfPerigee()));
                chartData.get(4).add(new MeanOrbitElementVO(sat,item.getRelativeRaan(),item.getRelativeRaanRate()));
                chartData.get(5).add(new MeanOrbitElementVO(sat,item.getRelativeArgLat(),item.getRelativeArgLatRate()));
                chartData.get(6).add(new MeanOrbitElementVO(sat,item.getLocalTimeDn(),item.getLocalTimeDn()));
            });
        }
        chartData.forEach((key,val)->{
            val.sort(Comparator.comparing(MeanOrbitElementVO::getSat));
        });
        return CommonResponse.success(chartData);
    }
    /**
     * 测试内部
     */
    @Operation(summary = "测试内部接口", description = "内部测试接口，用于解析TLE数据")
    @SatPermission(apiDesc = "测试内部", satellite = true, type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/test2")
    public CommonResponse<?> test() {
        // 1. 获取所有唯一的卫星ID
        List<Long> satelliteIds = tleService.lambdaQuery()
                .select(BTle::getSatelliteId) // 只选择satelliteId字段
                .groupBy(BTle::getSatelliteId) // 按satelliteId分组
                .list() // 获取BTle对象列表（每个对象只包含satelliteId）
                .stream()
                .map(BTle::getSatelliteId) // 提取satelliteId
                .distinct() // 再次确保唯一性，尽管groupBy通常已处理
                .toList();
        if (CollectionUtil.isEmpty(satelliteIds)) {
            log.info("No satellite IDs found in b_tle table.");
            return CommonResponse.success(Collections.emptyList());
        }
        log.info("Found {} unique satellite IDs: {}", satelliteIds.size(), satelliteIds);

        // 2. 为每个卫星ID查询其最新的TLE记录
        for (Long satId : satelliteIds) {
            BTle tle = tleService.lambdaQuery()
                    .eq(BTle::getSatelliteId, satId)
                    .orderByDesc(BTle::getInsertTime) // 假设 epochTime 是TLE的时间戳字段, 如果不是请修改为正确的字段名
                    .last(SfCoreSystemGlobalConstant.LAST_ONE) // 获取排序后的第一条，即最新的
                    .one();
            new TleParse(tle,CacheManager.getSatellite(tle.getSatelliteId())).parse();
        }
        return CommonResponse.success();
    }


    /**
     * 轨道状态参数计算
     */
    @Operation(summary = "获取某时刻的相对相位图", description = "利用当前卫星进行轨道状态参数计算")
    @SatPermission(apiDesc = "获取某时刻的相对相位图")
    @PostMapping("/evolutionAnalysis")
    public CommonResponse<?> evolutionAnalysis(@RequestBody @Valid QuerySatellitesDTO querySatellitesDTO) {
        log.info("evolutionAnalysissatellite IDs: {}", querySatellitesDTO.getSatelliteIds());
        // 2. 为每个卫星ID查询其最新的TLE记录
        for (Long satId : querySatellitesDTO.getSatelliteIds()) {
            BTle tle = tleService.lambdaQuery()
                    .eq(BTle::getSatelliteId, satId)
                    .orderByDesc(BTle::getInsertTime) // 假设 epochTime 是TLE的时间戳字段, 如果不是请修改为正确的字段名
                    .last(SfCoreSystemGlobalConstant.LAST_ONE) // 获取排序后的第一条，即最新的
                    .one();


            new TleParse(tle,CacheManager.getSatellite(tle.getSatelliteId())).parse();
        }
        return CommonResponse.success();
    }


}
