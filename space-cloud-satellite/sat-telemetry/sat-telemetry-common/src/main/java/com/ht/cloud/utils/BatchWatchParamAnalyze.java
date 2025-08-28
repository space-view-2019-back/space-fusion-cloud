package com.ht.cloud.utils;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.factory.TelemetryFrameFactory;
import com.ht.cloud.model.bo.TelemetryFrameDataMessage;
import com.ht.cloud.model.bo.watch.PlanParamData;
import com.ht.cloud.model.bo.watch.QueryWatchParamTotal;
import com.ht.cloud.model.bo.watch.QueryWatchTime;
import com.ht.cloud.model.bo.watch.ShowWatchRuleTotal;
import com.ht.cloud.model.entity.BFrameData;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BWatchRule;
import com.ht.cloud.model.vo.FrameUnpackResult;
import com.ht.cloud.model.vo.ParamHealthCheckResult;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import com.ht.cloud.service.IBWatchRuleService;
import com.ht.cloud.service.ITDBFrameDataService;
import com.ht.cloud.telemetry.frame.BaseTelemetryFrame;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.ThreadUtil;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description: 批量遥测参数统计工具类
 * @author: JiachengLai
 * @create: 2023-07-05
 **/
@Data
@Slf4j
@NoArgsConstructor
public class BatchWatchParamAnalyze {

    /**
     * 遥测参数批量分析条件
     */
    private QueryWatchParamTotal queryWatchParamTotal;

    private List<LocalDateTime> groupTimes = new ArrayList<>();


    public BatchWatchParamAnalyze(QueryWatchParamTotal queryWatchParamTotal) {
        this.queryWatchParamTotal = queryWatchParamTotal;
        groupTimes = queryWatchParamTotal.getQueryWatchTimeList().stream().map(item -> item.getStartTime()).collect(Collectors.toList());
    }

    /**
     * 遥测参数批量分析
     */
    public ShowWatchRuleTotal batchAnalyze() {

        List<QueryWatchTime> queryWatchTimeList = queryWatchParamTotal.getQueryWatchTimeList();

        /*  获取查询的最大包络 */
        QueryWatchTime startWatchTime = queryWatchTimeList.get(0);
        QueryWatchTime endWatchTime = queryWatchTimeList.get(queryWatchTimeList.size() - 1);

        Map<Long, Set<Long>> satRuleIdMap = new HashMap<>();
        Map<Long, Set<Long>> satPlanIdMap = new HashMap<>();

        /**
         *  key-    规则ID
         *  value - 时间+ 圈次统计
         */
        Map<Long, Map<String, Set<Long>>> planRuleMap = new HashMap<>();

        /* 确定需要查询的圈次及需要判断的规则ID */
        boolean isQueryDetail = queryWatchParamTotal.isQueryDetail();
        queryWatchTimeList.stream().forEach(watchTime -> {
            watchTime.getWatchParamMap().forEach((satId, watchParamList) -> {
                watchParamList.forEach(queryWatchParam -> {
                    if (isQueryDetail && CollectionUtil.isNotEmpty(queryWatchParam.getPlanIds())) {
                        Set<Long> cachePlanIds = satPlanIdMap.get(satId);
                        if (CollectionUtil.isEmpty(cachePlanIds)) {
                            cachePlanIds = new HashSet<>();
                            satPlanIdMap.put(satId, cachePlanIds);
                        }
                        cachePlanIds.addAll(queryWatchParam.getPlanIds());
                    }
                    /* rule Id 一定会有 */
                    Set<Long> cacheRuleIds = satRuleIdMap.get(satId);
                    if (CollectionUtil.isEmpty(cacheRuleIds)) {
                        cacheRuleIds = new HashSet<>();
                        satRuleIdMap.put(satId, cacheRuleIds);
                    }
                    cacheRuleIds.add(queryWatchParam.getRuleId());

                    if (!isQueryDetail) {
                        Map<String, Set<Long>> planTimeMap = planRuleMap.get(queryWatchParam.getRuleId());
                        if (CollectionUtil.isEmpty(planTimeMap)) {
                            planTimeMap = new HashMap<>();
                            planRuleMap.put(queryWatchParam.getRuleId(), planTimeMap);
                        }
                        String groupTime = LocalDateTimeUtil.formatNormal(watchTime.getStartTime());
                        Set<Long> timePlanSet = planTimeMap.get(groupTime);
                        if (CollectionUtil.isEmpty(timePlanSet)) {
                            timePlanSet = new HashSet<>();
                            planTimeMap.put(groupTime, timePlanSet);
                        }
                    }
                });
            });
        });
        // 开始按星查询
        IBWatchRuleService watchRuleService = SpringUtil.getBean(IBWatchRuleService.class);
        /* 检索钱要清空缓存信息 */
        watchRuleService.clearParamWatchRule(queryWatchParamTotal.getUserId());

        TelemetryParseConfig telemetryParseConfig = TelemetryParseConfig.builder()
                .skipDelayedPackage(Boolean.TRUE)
                .parseParam(Boolean.TRUE)
                .parseCustomizedParam(Boolean.FALSE)
                .sendToHealthCheckQueue(Boolean.FALSE)
                .pushByWebsocket(Boolean.FALSE)
                .canFlag(Boolean.FALSE)
                .dataTypeEnum(TelemetryParseConfig.DataTypeEnum.PLAYBACK)
                .build();

        /**
         *  key-    圈次ID
         *  value - 参数数据 【时间】【参数值】【错误标记】
         */
        Map<Long, List<PlanParamData>> planParamDataMap = new HashMap<>();

        Map<Long, Set<Long>> errorPLanIdSet = new HashMap<>();

        satRuleIdMap.forEach((satelliteId, ruleIds) -> {

            BSatellite satellite = CacheManager.getBSatellite(satelliteId);

            watchRuleService.initParamWatchRule(queryWatchParamTotal.getUserId(), ruleIds.stream().toList());
            log.info("开始检索 {}，规则数{} ", satellite.getCnName(), ruleIds);
            // 查询详情用
            BWatchRule watchRule = watchRuleService.getById(ruleIds.stream().toList().get(0));
            // 查询历史数据
            List<BFrameData> frameDataList = SpringUtil.getBean(ITDBFrameDataService.class)
                    .queryByCost(satelliteId, satPlanIdMap.get(satelliteId), startWatchTime.getStartTime(), endWatchTime.getEndTime());
//            frameDataList.get(frameDataList.size()-1)
            log.info("卫星ID {}，遥测帧数目{} ", satellite.getCnName(), frameDataList.size());
            if (CollectionUtil.isEmpty(frameDataList)) {
                return;
            }
            TelemetryFrameDataMessage telemetryFrameDataMessage = new TelemetryFrameDataMessage(satelliteId, telemetryParseConfig);
            frameDataList.forEach(frameData -> {
                telemetryParseConfig.setTelemetryPlanId(frameData.getTaskId());
                telemetryParseConfig.setFrameInsertTime(frameData.getInsertTime());
                telemetryFrameDataMessage.setData(frameData.getData());
                // 这里用星时
                String groupTime = LocalDateTimeUtil.formatNormal(calcGroupTime(frameData.getSatelliteTime()));
                if (isQueryDetail) {
                    List<PlanParamData> planParamDataList = planParamDataMap.get(frameData.getTaskId());
                    if (CollectionUtil.isEmpty(planParamDataList)) {
                        planParamDataList = new ArrayList<>();
                        planParamDataMap.put(frameData.getTaskId(), planParamDataList);
                    }
                }
                // 如果这一圈已经触发了所有的规则异常，直接跳过
                if (!isQueryDetail) {
                    Set<Long> errorRuleSet = errorPLanIdSet.get(frameData.getTaskId());
                    if (CollectionUtil.isEmpty(errorRuleSet)) {
                        errorRuleSet = new HashSet<>();
                        errorPLanIdSet.put(frameData.getTaskId(), errorRuleSet);
                    } else if (errorRuleSet.size() == ruleIds.size()) {
                        log.info("圈次规则已全部触发，直接跳过 {} ", frameData.getTaskId());
                        return;
                    }
                }

                PlanParamData planParamData = new PlanParamData(DateUtil.formatByDefault(frameData.getSatelliteTime()));
                /* 遥测帧解析 */
                BaseTelemetryFrame frameHandler = TelemetryFrameFactory.makeTelemetryFrame(telemetryFrameDataMessage);
                try {
                    FrameUnpackResult frameUnpackResult = frameHandler.unpack();
                    List<BPackageData> packageDataList = frameUnpackResult.getPackageDataList();
                    CountDownLatch countDownLatch = new CountDownLatch(packageDataList.size());
                    /* 缓存新进值 */
                    packageDataList.forEach(packageData -> CacheManager.cacheCurrentParamData(queryWatchParamTotal.getUserId(), packageData.getParamDataList()));
                    /* 统一判读 */
                    packageDataList.forEach(packageData ->
                            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                                try {
                                    /* 参数判读 */
                                    packageData.getParamDataList().forEach(paramData -> {
                                        ParamHealthCheckResult healthCheckResult = watchRuleService.healthCheck(queryWatchParamTotal.getUserId(), paramData);
                                        if (healthCheckResult.hasError()) {
                                            planParamData.error();
                                            if (!isQueryDetail) {
                                                healthCheckResult.getErrorRuleList().forEach(handleWatchRule -> {
                                                    Set<Long> timePlanSet = planRuleMap.get(handleWatchRule.getId()).get(groupTime);
                                                    timePlanSet.add(frameData.getTaskId());
                                                    errorPLanIdSet.get(frameData.getTaskId()).add(handleWatchRule.getId());
                                                });
                                            }
                                        }
                                        if (isQueryDetail) {
                                            // 统计细节，每次进来只有一个规则，所以可以直接记录时间
                                            if (paramData.getParamId().equals(watchRule.getTypeId())) {
                                                planParamData.setD(paramData.getParamValue());
                                                planParamDataMap.get(frameData.getTaskId()).add(planParamData);
                                            }
                                        }
                                    });
                                } catch (Exception e) {
                                    e.printStackTrace();
                                } finally {
                                    countDownLatch.countDown();
                                }
                            }));
                    ThreadUtil.safeAwait(countDownLatch);
                } catch (Exception e) {
                    log.error(String.format("COST [%s]解析遥测帧异常！", satellite.getCnName()), e);
                }
            });
        });
        /* 清空缓存信息,防止内存占用 */
        watchRuleService.clearParamWatchRule(queryWatchParamTotal.getUserId());
        return new ShowWatchRuleTotal(planRuleMap, planParamDataMap);
    }

    private LocalDateTime calcGroupTime(Timestamp satelliteTime) {
        // 详情只有一个时间，直接返回
        if (queryWatchParamTotal.isQueryDetail()) {
            return groupTimes.get(0);
        }
        // 没有时区问题，直接转
        LocalDateTime targetDateTime = satelliteTime.toLocalDateTime();
        LocalDateTime closestDateTime = groupTimes.get(0); // 初始值为列表中的第一个时间间
        for (LocalDateTime dateTime : groupTimes) {
            Duration diff = Duration.between(dateTime, targetDateTime).abs();
            Duration closestDiff = Duration.between(closestDateTime, targetDateTime).abs();
            if (diff.compareTo(closestDiff) < 0) {
                closestDateTime = dateTime;
            }
        }
        return closestDateTime;
    }

}
