package com.ht.cloud.service.impl;

import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.model.entity.BDataTransmissionTask;
import com.ht.cloud.model.entity.BImagingTask;
import com.ht.cloud.model.entity.BInstructionTemplate;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.model.vo.SatelliteDataAnalysisVO;
import com.ht.cloud.service.IBDataTransmissionTaskService;
import com.ht.cloud.service.IBImagingTaskService;
import com.ht.cloud.service.IBInstructionTemplateService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBTelemetryPlanService;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.service.ISatelliteDataAnalysisService;
import com.sf.core.utils.StrUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * 卫星数据分析服务实现
 */
@Service
public class SatelliteDataAnalysisServiceImpl implements ISatelliteDataAnalysisService {

    /**
     * 数传码速率，单位 MB/s，用于按持续时间估算数传量
     */
    private static final double DATA_RATE_MB_PER_SECOND = 2.1;

    /**
     * 卫星服务商映射字典名称
     */
    private static final String PROVIDER_MAP_DICT_NAME = "卫星数据分析-卫星服务商映射";

    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    @Autowired
    private IBSatelliteService satelliteService;
    @Autowired
    private IBTelemetryPlanService telemetryPlanService;
    @Autowired
    private IBImagingTaskService imagingTaskService;
    @Autowired
    private IBDataTransmissionTaskService dataTransmissionTaskService;
    @Autowired
    private IBInstructionTemplateService instructionTemplateService;
    @Autowired
    private IDCustomDictService customDictService;

    @Override
    public Map<String, String> getSatelliteProviderMapping() {
        return customDictService.getDictMapping(SatCustomDictGlobalConstant.SATELLITE_PROVIDER_MAP);
    }

    @Override
    public void updateSatelliteProviderMapping(Map<String, String> mapping) {
        customDictService.updateDictMapping(SatCustomDictGlobalConstant.SATELLITE_PROVIDER_MAP, PROVIDER_MAP_DICT_NAME, mapping);
    }

    @Override
    public List<SatelliteDataAnalysisVO.SatelliteVolume> getDataVolume(LocalDateTime startTime, LocalDateTime endTime,
                                                                       String timeGrouping, List<Long> satelliteIds) {
        List<BDataTransmissionTask> tasks = listTransmissionTasks(startTime, endTime, satelliteIds);
        Map<Long, String> satelliteNames = getSatelliteNames(tasks.stream()
                .map(BDataTransmissionTask::getSatelliteId).collect(Collectors.toSet()));

        List<SatelliteDataAnalysisVO.SatelliteVolume> result = new ArrayList<>();
        // 卫星id -> (时间标签 -> 数传量GB)，TreeMap保证时间序列有序
        Map<Long, Map<String, Double>> volumeMap = new LinkedHashMap<>();
        for (BDataTransmissionTask task : tasks) {
            if (task.getSatelliteId() == null || task.getScheduledStartTime() == null || task.getScheduledDuration() == null) {
                continue;
            }
            String timeKey = getTimeKey(task.getScheduledStartTime(), timeGrouping);
            double volumeGb = task.getScheduledDuration() * DATA_RATE_MB_PER_SECOND / 1024;
            volumeMap.computeIfAbsent(task.getSatelliteId(), k -> new TreeMap<>())
                    .merge(timeKey, volumeGb, Double::sum);
        }

        // 按卫星名称排序输出
        volumeMap.entrySet().stream()
                .filter(entry -> satelliteNames.containsKey(entry.getKey()))
                .sorted(Map.Entry.comparingByValue(Comparator.comparing(satelliteNames::get)))
                .forEach(entry -> {
                    List<SatelliteDataAnalysisVO.VolumePoint> points = entry.getValue().entrySet().stream()
                            .map(e -> new SatelliteDataAnalysisVO.VolumePoint(e.getKey(),
                                    Math.round(e.getValue() * 1000.0) / 1000.0))
                            .collect(Collectors.toList());
                    result.add(new SatelliteDataAnalysisVO.SatelliteVolume(satelliteNames.get(entry.getKey()), points));
                });
        return result;
    }

    @Override
    public SatelliteDataAnalysisVO.TaskStatisticsResult getTaskStatistics(LocalDateTime startTime, LocalDateTime endTime) {
        List<BTelemetryPlan> telemetryPlans = telemetryPlanService.lambdaQuery()
                .ge(BTelemetryPlan::getScheduledStartTime, startTime)
                .le(BTelemetryPlan::getScheduledStartTime, endTime)
                .list();
        List<BImagingTask> imagingTasks = imagingTaskService.lambdaQuery()
                .ge(BImagingTask::getScheduledStartTime, startTime)
                .le(BImagingTask::getScheduledStartTime, endTime)
                .list();
        List<BDataTransmissionTask> transmissionTasks = listTransmissionTasks(startTime, endTime, null);

        Set<Long> satelliteIdSet = new HashSet<>();
        telemetryPlans.forEach(p -> satelliteIdSet.add(p.getSatelliteId()));
        imagingTasks.forEach(t -> satelliteIdSet.add(t.getSatelliteId()));
        transmissionTasks.forEach(t -> satelliteIdSet.add(t.getSatelliteId()));
        satelliteIdSet.remove(null);
        Map<Long, String> satelliteNames = getSatelliteNames(satelliteIdSet);
        Map<String, String> providerMap = getSatelliteProviderMapping();

        SatelliteDataAnalysisVO.TaskStatisticsResult result = new SatelliteDataAnalysisVO.TaskStatisticsResult();
        List<SatelliteDataAnalysisVO.SatelliteTaskStat> stats = new ArrayList<>();
        int totalPlannedTelemetry = 0;
        int totalSuccessTelemetry = 0;
        int totalPlannedTransmission = 0;
        int totalSuccessTransmission = 0;
        int totalPayload = 0;

        // 按卫星名称排序统计
        satelliteNames.entrySet().stream()
                .sorted(Map.Entry.comparingByValue())
                .forEach(entry -> {
                    long satelliteId = entry.getKey();
                    String satelliteName = entry.getValue();

                    long plannedTelemetry = telemetryPlans.stream()
                            .filter(p -> Objects.equals(p.getSatelliteId(), satelliteId)).count();
                    long successTelemetry = telemetryPlans.stream()
                            .filter(p -> Objects.equals(p.getSatelliteId(), satelliteId) && p.getActualStartTime() != null).count();
                    long plannedTransmission = transmissionTasks.stream()
                            .filter(t -> Objects.equals(t.getSatelliteId(), satelliteId)).count();
                    long successTransmission = transmissionTasks.stream()
                            .filter(t -> Objects.equals(t.getSatelliteId(), satelliteId)
                                    && (t.getDescription() == null || !t.getDescription().contains("失败"))).count();
                    long payloadTasks = imagingTasks.stream()
                            .filter(t -> Objects.equals(t.getSatelliteId(), satelliteId)).count();

                    stats.add(new SatelliteDataAnalysisVO.SatelliteTaskStat(satelliteName,
                            (int) plannedTelemetry, (int) successTelemetry,
                            (int) plannedTransmission, (int) successTransmission,
                            (int) payloadTasks, providerMap.getOrDefault(satelliteName, "-")));
                });

        // 合计行
        for (SatelliteDataAnalysisVO.SatelliteTaskStat stat : stats) {
            totalPlannedTelemetry += stat.getPlannedTelemetryCount();
            totalSuccessTelemetry += stat.getSuccessTelemetryCount();
            totalPlannedTransmission += stat.getPlannedTransmissionCount();
            totalSuccessTransmission += stat.getSuccessTransmissionCount();
            totalPayload += stat.getPayloadTaskCount();
        }
        result.setSatelliteStats(stats);
        result.setTotal(new SatelliteDataAnalysisVO.SatelliteTaskStat("合计",
                totalPlannedTelemetry, totalSuccessTelemetry,
                totalPlannedTransmission, totalSuccessTransmission, totalPayload, "-"));
        return result;
    }

    /**
     * 查询时间范围内的数传任务，排除指令模板名称包含"加断电"的任务
     */
    private List<BDataTransmissionTask> listTransmissionTasks(LocalDateTime startTime, LocalDateTime endTime,
                                                              List<Long> satelliteIds) {
        Set<Long> excludedTemplateIds = instructionTemplateService.lambdaQuery()
                .like(BInstructionTemplate::getName, "加断电")
                .select(BInstructionTemplate::getId)
                .list().stream().map(BInstructionTemplate::getId).collect(Collectors.toSet());

        var query = dataTransmissionTaskService.lambdaQuery()
                .ge(BDataTransmissionTask::getScheduledStartTime, startTime)
                .le(BDataTransmissionTask::getScheduledStartTime, endTime);
        if (!excludedTemplateIds.isEmpty()) {
            query.notIn(BDataTransmissionTask::getInstructionTemplateId, excludedTemplateIds);
        }
        if (satelliteIds != null && !satelliteIds.isEmpty()) {
            query.in(BDataTransmissionTask::getSatelliteId, satelliteIds);
        }
        return query.list();
    }

    /**
     * 查询卫星id -> 中文名称映射
     */
    private Map<Long, String> getSatelliteNames(Set<Long> satelliteIds) {
        if (satelliteIds == null || satelliteIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return satelliteService.lambdaQuery().in(BSatellite::getId, satelliteIds).list().stream()
                .filter(satellite -> StrUtil.isNotBlank(satellite.getCnName()))
                .collect(Collectors.toMap(BSatellite::getId, BSatellite::getCnName, (a, b) -> a));
    }

    /**
     * 按时间粒度获取分组标签：D-按天 W-按周（周一为一周起点） M-按月
     */
    private String getTimeKey(LocalDateTime time, String timeGrouping) {
        if ("W".equalsIgnoreCase(timeGrouping)) {
            return time.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).format(DAY_FORMATTER);
        }
        if ("M".equalsIgnoreCase(timeGrouping)) {
            return YearMonth.from(time).format(MONTH_FORMATTER);
        }
        return time.toLocalDate().format(DAY_FORMATTER);
    }
}
