package com.ht.cloud.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.bo.unitTotal.*;
import com.ht.cloud.model.bo.watch.*;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SatTelemetryProcessingFeignService;
import com.ht.cloud.service.feign.SatTelemetryStatisticsFeignService;
import com.sf.api.feign.SpaceFusionBasicFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Tag(name = "satelliteUnitTotalController", description = "部组统计相关的接口，包括卫星部组数据的统计查询等功能")
@RestController
@RequestMapping("/satelliteUnitTotal")
@SatPermission(satellite = true, apiDesc = "部组统计")
public class SatelliteUnitTotalController {

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    @Autowired
    private IBWatchRuleService watchRuleService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBSatelliteUnitService satelliteUnitService;

    @Autowired
    private SatTelemetryProcessingFeignService satTelemetryProcessingFeignService;

    @Autowired
    private SatTelemetryStatisticsFeignService satTelemetryStatisticsFeignService;

    @Autowired
    private IBStationService stationService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    /**
     * 统计列表
     *
     * @param query
     * @return
     */
    @Operation(summary = "部组统计列表", description = "按条件统计卫星部组及关联监控规则数据")
    @SatPermission(satellite = true, apiDesc = "部组统计列表")
    @PostMapping(value = "/totalInfo")
    public CommonResponse<ShowSatelliteUnitTotal> totalInfo(@Valid @RequestBody QuerySatelliteUnitTotal query) {
        /* 先看是否配置 */
        List<QuerySatelliteUnitGroup> queryGroups = query.transQueryGroup();
        List<BSatelliteUnit> satelliteUnitList = satelliteUnitService.queryTotalGroup(queryGroups);
        if (CollectionUtil.isEmpty(satelliteUnitList)) {
            return CommonResponse.success();
        }

        Map<String, List<QuerySatelliteUnitGroup>> queryUnitGroups = queryGroups.stream().collect(Collectors.groupingBy(QuerySatelliteUnitGroup::providerStyle));
        Map<Long, BSatelliteUnit> unitMaps = satelliteUnitList.stream().collect(Collectors.toMap(BSatelliteUnit::getId, e -> e));

        /* 再看是否关联 */
        List<BWatchRule> queryWatchRuleList = watchRuleService.lambdaQuery().select(BWatchRule::getRuleTitle, BWatchRule::getSatelliteId, BWatchRule::getId, BWatchRule::getUnitId)
                .in(CollectionUtil.isNotEmpty(satelliteUnitList), BWatchRule::getUnitId, satelliteUnitList.stream().map(item -> item.getId()).collect(Collectors.toList()))
                .list().stream().collect(Collectors.toList());
        if (CollectionUtil.isEmpty(queryWatchRuleList)) {
            return CommonResponse.success();
        }

        List<BWatchRule> watchRuleList = queryWatchRuleList.stream().filter(item -> {
            BSatelliteUnit satelliteUnit = unitMaps.get(item.getUnitId());
            List<Long> satIds = queryUnitGroups.get(satelliteUnit.providerStyle()).stream().map(QuerySatelliteUnitGroup::getSatelliteId).collect(Collectors.toList());
            return satIds.contains(item.getSatelliteId());
        }).collect(Collectors.toList());

        Map<Long, String> satelliteMap = satelliteService.lambdaQuery().select(BSatellite::getId, BSatellite::getCnName).list().stream().collect(Collectors.toMap(BSatellite::getId, BSatellite::getCnName));

        Map<Long, BWatchRule> watchRuleMap = watchRuleList.stream().collect(Collectors.toMap(BWatchRule::getId, e -> e));
        Map<Long, BSatelliteUnit> satelliteUnitMap = satelliteUnitList.stream().collect(Collectors.toMap(BSatelliteUnit::getId, e -> e));

        ShowSatelliteUnitTotal showSatelliteUnitTotal = new ShowSatelliteUnitTotal();
        List<String> titleList = showSatelliteUnitTotal.getTitleList();

        if (query.isGroupByUnit()) {
            titleList.addAll(Arrays.asList("部件统称,部件型号,卫星星座,所属设备,判断规则".split(",")));
        } else {
            titleList.addAll(Arrays.asList("卫星星座,部件统称,部件型号,所属设备,判断规则".split(",")));
        }

        List<String> dyaList = new ArrayList<>();
        QueryWatchParamTotal queryWatchParamTotal = new QueryWatchParamTotal(Boolean.FALSE, StpUtil.getLoginIdAsLong());
        Map<Long, List<BWatchRule>> watchRuleGroup = watchRuleList.stream().collect(Collectors.groupingBy(BWatchRule::getSatelliteId));
        String timeFmt = query.getCycleType().getTimeFmt();
        List<QueryWatchTime> queryWatchTimeList = query.splitQueryTime();
        queryWatchTimeList.forEach(queryWatchTime -> {
            watchRuleGroup.forEach((satelliteId, curWatchRuleList) -> {
                queryWatchTime.getWatchParamMap().put(satelliteId, curWatchRuleList.stream().map(item -> QueryWatchParam.makeQueryTotal(item.getId())).collect(Collectors.toList()));
            });
            queryWatchParamTotal.getQueryWatchTimeList().add(queryWatchTime);
            dyaList.add(LocalDateTimeUtil.format(queryWatchTime.getStartTime(), timeFmt));
        });
        titleList.addAll(dyaList);
        List<List<Object>> totalDataList = showSatelliteUnitTotal.getDataList();
        try {
            CommonResponse<ShowWatchRuleTotal> response = satTelemetryStatisticsFeignService.analyze(queryWatchParamTotal);
            log.info("微服务返回结果 {} ", response.isStatus());
            if (response.isStatus()) {
                ShowWatchRuleTotal showWatchRuleTotal = response.getInfo();
                showWatchRuleTotal.getPlanRuleMap().forEach((ruleId, watchRulePlanData) -> {
                    List<Object> dataList = new ArrayList<>();
                    BWatchRule watchRule = watchRuleMap.get(ruleId);
                    BSatelliteUnit unit = satelliteUnitMap.get(watchRule.getUnitId());
                    if (query.isGroupByUnit()) {
                        dataList.addAll(Arrays.asList(unit.getUnitGroup(), unit.getUnitStyle(), satelliteMap.get(watchRule.getSatelliteId()), unit.getDevice(), watchRule.totalDesc()));
                    } else {
                        dataList.addAll(Arrays.asList(satelliteMap.get(watchRule.getSatelliteId()), unit.getUnitGroup(), unit.getUnitStyle(), unit.getDevice(), watchRule.totalDesc()));
                    }
                    watchRulePlanData.keySet().stream().sorted().forEach(time -> {
                        dataList.add(watchRulePlanData.get(time));
                    });
                    totalDataList.add(dataList);
                });
                // 按第二列进行排序
                Collections.sort(totalDataList, new ColumnComparator(0).thenComparing(new ColumnComparator(1)).thenComparing(new ColumnComparator(2)));
            }
        } catch (Exception e) {
            log.error("analyze Total  服务调用失败", e);
            return CommonResponse.error("analyze Total  服务调用失败");
        }
        return CommonResponse.success(showSatelliteUnitTotal);
    }

    /**
     * 统计详情
     *
     * @param totalDetail
     * @return
     */
    @Operation(summary = "部组统计详情", description = "查询指定规则与时间范围的部组统计详情及计划数据")
    @SatPermission(satellite = true, apiDesc = "部组件统计详情")
    @PostMapping(value = "/totalDetail")
    public CommonResponse<ShowSatUnitTotalDetail> totalDetail(@RequestBody @Valid QuerySatUnitTotalDetail totalDetail) {
        // 确定时间选取范围
        LocalDate startTime = LocalDateTimeUtil.parse(totalDetail.getCurTime(), DatePattern.NORM_DATE_PATTERN).toLocalDate();

        DayOfWeek dayOfWeek = startTime.getDayOfWeek();
        LocalDate endTime = startTime.plusDays(DayOfWeek.SUNDAY.getValue() - dayOfWeek.getValue() + 1);
        if (endTime.isAfter(totalDetail.getEndTime())) {
            totalDetail.setEndTime(totalDetail.getEndTime());
        }
        ShowSatUnitTotalDetail satUnitTotalDetail = new ShowSatUnitTotalDetail(startTime, endTime);

        satUnitTotalDetail.setStartTime(totalDetail.getStartTime());
        satUnitTotalDetail.setEndTime(totalDetail.getEndTime());

        BWatchRule watchRule = watchRuleService.getById(totalDetail.getRuleId());
        if (ObjectUtil.isNull(watchRule)) {
            return CommonResponse.error("规则ID不存在");
        }

        QueryWatchParamTotal queryWatchParamTotal = new QueryWatchParamTotal(Boolean.TRUE, StpUtil.getLoginIdAsLong());
        QueryWatchTime queryWatchTime = totalDetail.queryEty(watchRule.getSatelliteId());
        queryWatchParamTotal.getQueryWatchTimeList().add(queryWatchTime);
        BSatellite satellite = satelliteService.getById(watchRule.getSatelliteId());

        Map<Long, String> stationMap = stationService.lambdaQuery().select(BStation::getId, BStation::getName).list().stream().collect(Collectors.toMap(BStation::getId, BStation::getName));


        Map<Long, UserBasicInfoVo> basicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();

        String caretakerUser = basicInfoVoMap.get(satellite.getOperationsManager()).getNickname();
        try {
            CommonResponse<ShowWatchRuleTotal> response = satTelemetryStatisticsFeignService.analyze(queryWatchParamTotal);
            log.info("微服务返回结果 {} ", response.isStatus());
            if (response.isStatus()) {
                ShowWatchRuleTotal showWatchRuleTotal = response.getInfo();
                List<BTelemetryPlan> planList = telemetryPlanService.lambdaQuery().in(BTelemetryPlan::getId, totalDetail.getPlanIds())
                        .orderByDesc(BTelemetryPlan::getActualStartTime).list();
                List<UnitPlanDetailVo> planDetailVoList = planList.stream().map(plan -> {
                    UnitPlanDetailVo detailVo = UnitPlanDetailVo.newEty(plan, stationMap.get(plan.getReceiveStationId()), ObjectUtil.isNull(plan.getCaretakerUserId()) ?
                            caretakerUser : basicInfoVoMap.get(plan.getCaretakerUserId()).getNickname());
                    UnitPlanRangeDetailVo rangeDetailVo = new UnitPlanRangeDetailVo();
                    List<List<Object>> dataList = new ArrayList<>();
                    List<UnitPlanRangeDetailVo> rangeDetailVoList = new ArrayList<>();
                    List<PlanParamData> planParamDataList = showWatchRuleTotal.getPlanParamDataMap().get(plan.getId());
                    for (int timeIdx = 0; timeIdx < planParamDataList.size(); timeIdx++) {
                        PlanParamData planParamData = planParamDataList.get(timeIdx);
                        dataList.add(planParamData.transCurveData());
                        if (planParamData.getF() == 0 && rangeDetailVo.getGt() < 0) {
                            rangeDetailVo.setGt(timeIdx);
                            rangeDetailVoList.add(rangeDetailVo);
                        } else if (planParamData.getF() == 1
                                && rangeDetailVo.getGt() > 0) {
                            rangeDetailVo.setLt(timeIdx);
                            rangeDetailVo = new UnitPlanRangeDetailVo();
                        }
                    }
                    if (CollectionUtil.isNotEmpty(rangeDetailVoList)) {
                        UnitPlanRangeDetailVo lastRangeVo = rangeDetailVoList.get(rangeDetailVoList.size() - 1);
                        if (lastRangeVo.getGt() > -1 && lastRangeVo.getLt() < 0) {
                            lastRangeVo.setLt(planParamDataList.size() - 1);
                        }
                    }
                    detailVo.setDataList(dataList);
                    detailVo.setRangeDetailVoList(rangeDetailVoList);
                    return detailVo;
                }).collect(Collectors.toList());
                satUnitTotalDetail.setPlanDetailVoList(planDetailVoList);
            }
        } catch (Exception e) {
            log.error("analyze totalDetail  服务调用失败", e);
            return CommonResponse.error("analyze totalDetail 服务调用失败");
        }
        return CommonResponse.success(satUnitTotalDetail);
    }

    static class ColumnComparator implements Comparator<List<Object>> {
        private int column;

        public ColumnComparator(int column) {
            this.column = column;
        }

        @Override
        public int compare(List<Object> o1, List<Object> o2) {
            return o1.get(column).toString().compareTo(o2.get(column).toString());
        }
    }
}
