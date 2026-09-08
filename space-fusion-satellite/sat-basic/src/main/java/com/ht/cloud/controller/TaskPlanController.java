package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.date.TimeInterval;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.model.dto.telemetry.BatchCheckConflictPlanBO;
import com.ht.cloud.model.dto.telemetry.CheckConflictPlanBO;
import com.ht.cloud.model.bo.PlanConflictResultBO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.TaskTypeEnum;
import com.ht.cloud.model.vo.QueryTelemetryPlanVO;
import com.ht.cloud.service.*;
import com.sf.api.feign.SpaceFusionBasicFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;


/**
 * 任务数据管理接口（测控、数传合并）
 */
@Slf4j
@Tag(name = "taskPlanController", description = "任务管理接口（测控、数传合并）相关的功能，包括任务的查询、保存、冲突检查等功能")
@RestController
@SatPermission(satellite = true, apiDesc = " 任务管理接口（测控、数传合并")
@RequestMapping("/taskPlan")
public class TaskPlanController {
    @Autowired
    private IBStationService stationService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    @Autowired
    private IRTelemetryPlanInstructionService telemetryPlanInstructionService;

    @Autowired
    private IBDataTransmissionTaskService dataTransmissionTaskService;

    @Autowired
    private IBImagingTaskService imagingTaskService;

    @Resource
    private IRedisService redisService;

    @Resource
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    /**
     * 查询数传、测控、成像等任务列表
     */
    @Operation(summary = "查询任务列表", description = "查询数传、测控、成像等任务列表，支持按时间、卫星、地面站等条件筛选")
    @PostMapping("/list")
    @SatPermission(satellite = true, apiDesc = " 查询数传、测控、成像列表合集")
    public CommonResponse<?> list(@RequestBody @Valid QueryTelemetryPlanVO condition) {
        List<Object> result = new ArrayList<>();

        /* 获取查询条件 */
        TaskTypeEnum missionType = condition.getMissionType();
        List<Long> satelliteIds = condition.getSatelliteIds();
        LocalDateTime startTime = condition.getStartTime();
        LocalDateTime endTime = condition.getEndTime();
        Long stationId = condition.getStationId();
        Boolean isPass = condition.getIsPass();

        /* 入参校验 */
        List<Integer> resultMissionType;
        if (ObjectUtil.isNull(missionType)) {
            resultMissionType = Arrays.asList(1, 2);
        } else {
            resultMissionType = Collections.singletonList(missionType.getType());
        }
        Map<Long, String> satelliteMap =    satelliteService.getSatelliteMap();
        /* 获取测控圈次 */
        if (resultMissionType.contains(TaskTypeEnum.TELEMETRY_PLAN.getType())) {
            LambdaQueryWrapper<BTelemetryPlan> queryWrapper = Wrappers.lambdaQuery();
            queryWrapper.ge(ObjectUtil.isNotNull(startTime), BTelemetryPlan::getScheduledStartTime, startTime)
                    .le(ObjectUtil.isNotNull(endTime), BTelemetryPlan::getScheduledEndTime, endTime)
                    .eq(ObjectUtil.isNotNull(stationId), BTelemetryPlan::getSendStationId, stationId)
                    .in(BTelemetryPlan::getSatelliteId, satelliteIds)
                    .orderByDesc(BTelemetryPlan::getScheduledStartTime);

            /* 筛选是否已过境圈次 */
            if (ObjectUtil.isNotNull(isPass)) {
                if (isPass) {
                    queryWrapper.isNotNull(BTelemetryPlan::getActualEndTime);
                } else {
                    queryWrapper.isNull(BTelemetryPlan::getActualStartTime);
                }
            }
            // 获取所有用户的基本信息映射
            Map<Long, UserBasicInfoVo> userMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            /* 将计划加入返回结果中 */
            telemetryPlanService.queryTelemetryPlan(queryWrapper).forEach(item -> {
                item.setReceiveStation(stationService.getStation(item.getReceiveStationId()));
                item.setBetweenMinutes(String.format("%.02f",LocalDateTimeUtil.between(item.getScheduledStartTime(), item.getScheduledEndTime(), ChronoUnit.SECONDS) / 60.0));
                item.setSendStation(stationService.getStation(item.getSendStationId()));
                item.setCaretakerUser(userMap.get(item.getCaretakerUserId()));
                item.setSatelliteName(satelliteMap.get(item.getSatelliteId()));
                /* 有地面站的同时设置地面站运营商信息 */
                if (null != item.getReceiveStationId()) {
                    Object providerJson = redisService.hGet(SatRedisGlobalConstant.HASH_SMC_TASK_STATION_PROVIDER, item.getReceiveStationId().toString());
                    try {
                        item.setProvider(JacksonUtil.parseObject(providerJson.toString(), BProvider.class));
                    } catch (Exception e) {
                        log.error(e.getMessage(), e);
                    }
                }
                result.add(item);
            });
        }

        if (resultMissionType.contains(TaskTypeEnum.DATA_TRANSMISSION_TASK.getType())) {
            LambdaQueryWrapper<BDataTransmissionTask> queryWrapper = Wrappers.lambdaQuery();
            queryWrapper.ge(ObjectUtil.isNotNull(startTime), BDataTransmissionTask::getScheduledStartTime, startTime)
                    .le(ObjectUtil.isNotNull(endTime), BDataTransmissionTask::getScheduledEndTime, endTime)
                    .eq(ObjectUtil.isNotNull(stationId), BDataTransmissionTask::getStationId, stationId)
                    .in(BDataTransmissionTask::getSatelliteId, satelliteIds)
                    .orderByDesc(BDataTransmissionTask::getScheduledStartTime);

            /* 筛选是否已过境圈次 */
            if (ObjectUtil.isNotNull(isPass)) {
                if (isPass) {
                    queryWrapper.isNotNull(BDataTransmissionTask::getActualEndTime);
                } else {
                    queryWrapper.isNull(BDataTransmissionTask::getActualStartTime);
                }
            }
            /* 将计划加入返回结果中 */
            dataTransmissionTaskService.queryTelemetryPlan(queryWrapper).forEach(item -> {
                /* 有地面站的同时设置地面站运营商信息 */
                if (null != item.getStationId()) {
                    item.setStation(stationService.getStation(item.getStationId()));
                    Object providerJson = redisService.hGet(SatRedisGlobalConstant.HASH_SMC_TASK_STATION_PROVIDER, item.getStationId().toString());
                    try {
                        item.setProvider(JacksonUtil.parseObject(providerJson.toString(), BProvider.class));
                    } catch (Exception e) {
                        log.error(e.getMessage(), e);
                    }
                }
                result.add(item);
            });
        }
        return CommonResponse.success(result);
    }


    /**
     * 查询数传和测控任务列表接口
     *
     * @param query 查询条件对象，包含卫星ID、测站ID、任务类型、时间范围等参数
     * @return CommonResponse<Object> 返回分页后的任务列表数据
     */
    @Operation(summary = "任务列表（分页）", description = "分页查询数传、测控、成像等任务列表")
    @PostMapping(value = "/listPage")
    @SatPermission(satellite = true, apiDesc = "/listPage")
    public CommonResponse<Object> listPage(@RequestBody @Valid QueryTelemetryPlanVO query) {
        // 分页对象初始化
        Page<Object> page = query.getPage();
        List<Object> dataList = new ArrayList<>();

        // 获取所有用户的基本信息映射
        Map<Long, UserBasicInfoVo> userMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        Map<Long, BStation> stationMap =  stationService.list().stream().collect(Collectors.toMap(BStation::getId, Function.identity()));
        Map<Long, String> satelliteMap =  satelliteService.getSatelliteMap();

        // 如果任务类型是遥测任务或任意任务类型
        if (TaskTypeEnum.TELEMETRY_PLAN.equals(query.getMissionType()) || TaskTypeEnum.ANY.equals(query.getMissionType())) {
            // 查询遥测任务
            List<BTelemetryPlan> retList = telemetryPlanService.lambdaQuery()
                    .in(BTelemetryPlan::getSatelliteId, query.getSatelliteIds()) // 根据卫星ID查询
                    .eq(null != query.getStationId(), BTelemetryPlan::getReceiveStationId, query.getStationId()) // 根据接收站点ID查询
                    .between(BTelemetryPlan::getScheduledStartTime, query.getStartTime(), query.getEndTime()) // 查询时间范围内的任务
                    .orderByDesc(BTelemetryPlan::getScheduledStartTime) // 按开始时间降序排序
                    .list();


            if (CollectionUtil.isNotEmpty(retList)) {
//                TimeInterval timer = DateUtil.timer();
                Map<Long,Integer>  insCountGroup = telemetryPlanInstructionService.planInsGroup(retList.stream().map(BTelemetryPlan::getId).toList());
//                log.info("planInsGroup==>> {} ",timer.intervalMs());
                // 补充任务的详细信息
                retList.forEach(item -> {
                    item.setReceiveStation(stationMap.get(item.getReceiveStationId())); // 设置接收站信息
                    item.setSendStation(stationMap.get(item.getSendStationId())); // 设置发送站信息
                    item.setSatelliteName(satelliteMap.get(item.getSatelliteId())); // 设置卫星信息
                    item.setCaretakerUser(userMap.get(item.getCaretakerUserId())); // 设置任务负责人信息
                    item.setInsCount(insCountGroup.getOrDefault(item.getId(),0)); // 设置任务负责人信息
                });
                dataList.addAll(retList);
            }
        }

        // 如果任务类型是数传任务或任意任务类型
        if (TaskTypeEnum.DATA_TRANSMISSION_TASK.equals(query.getMissionType()) || TaskTypeEnum.ANY.equals(query.getMissionType())) {
            // 查询数传任务
            List<BDataTransmissionTask> retList = dataTransmissionTaskService.lambdaQuery()
                    .in(BDataTransmissionTask::getSatelliteId, query.getSatelliteIds()) // 根据卫星ID查询
                    .eq(null != query.getStationId(), BDataTransmissionTask::getStationId, query.getStationId()) // 根据测站ID查询
                    .between(BDataTransmissionTask::getScheduledStartTime, query.getStartTime(), query.getEndTime()) // 查询时间范围内的任务
                    .orderByDesc(BDataTransmissionTask::getScheduledStartTime) // 按开始时间降序排序
                    .list();
            if (CollectionUtil.isNotEmpty(retList)) {
                // 补充任务的详细信息
                retList.forEach(item -> {
                    item.setStation(stationMap.get(item.getStationId())); // 设置测站信息
                    item.setSatelliteName(satelliteMap.get(item.getSatelliteId())); // 设置卫星信息
                });
                dataList.addAll(retList);
            }
        }

        // 对任务列表进行时间降序排序
        dataList.sort((src, tar) -> getSortTime(tar).compareTo(getSortTime(src)));

        // 设置分页对象的总条数和总页数
        page.setTotal(dataList.size());
        page.setPages(dataList.size() % page.getSize() == 0 ? dataList.size() / page.getSize() : dataList.size() / page.getSize() + 1);

        // 计算当前页的起始索引
        Long startIndex = (query.getPage().getCurrent() - 1) * query.getPage().getSize();
        if (startIndex > dataList.size()) {
            // 如果起始索引超出数据总条数范围，返回空结果
            return CommonResponse.success();
        }

        // 提取当前页的记录
        int count = 0;
        List<Object> retList = new ArrayList<>();
        for (int index = startIndex.intValue(); index < dataList.size(); index++) {
            if (count >= page.getSize()) {
                break;
            }
            count++;
            retList.add(dataList.get(index));
        }
        page.setRecords(retList);

        // 返回分页结果
        return CommonResponse.success(page);
    }


    private LocalDateTime getSortTime(Object obj) {
        if (obj instanceof BDataTransmissionTask) {
            return ((BDataTransmissionTask) obj).getScheduledStartTime();
        } else {
            return ((BTelemetryPlan) obj).getScheduledStartTime();
        }
    }

    /**
     * 任务冲突检测
     *
     * @param batchCheckConflictPlanBO 待冲突检测圈次
     */
    @Operation(summary = "批量任务冲突检测", description = "对多个任务进行冲突检测")
    @PostMapping("/checkConflictBatch")
    @SatPermission(satellite = true, apiDesc = "批量任务冲突检测")
    public CommonResponse<?> checkConflictBatch(@RequestBody @Valid BatchCheckConflictPlanBO batchCheckConflictPlanBO) {
        EntityValidateUtil.valid(batchCheckConflictPlanBO.getConflictPlanBOList());
        Map<String, PlanConflictResultBO> idResultMap = new HashMap<>();
        batchCheckConflictPlanBO.getConflictPlanBOList().forEach(plan -> {
            idResultMap.put(plan.getKey(), (PlanConflictResultBO) this.checkConflict(plan).getInfo());
        });
        return CommonResponse.success(idResultMap);
    }

    /**
     * 任务冲突检测
     *
     * @param plan 待冲突检测圈次
     */
    @Operation(summary = "任务冲突检测", description = "对单个任务进行站点与时间冲突检测")
    @PostMapping("/checkConflict")
    @SatPermission(satellite = true, apiDesc = "任务冲突检测")
    public CommonResponse<?> checkConflict(@RequestBody @Valid CheckConflictPlanBO plan) {
        final int tolerantMin = 5; // 前后拓展时间
        String planKey = plan.getKey();
        LocalDateTime planedStartTime = plan.getStartTime().minusMinutes(tolerantMin);
        LocalDateTime planedEndTime = plan.getEndTime().plusMinutes(tolerantMin);
        Long stationId = plan.getStationId();

        PlanConflictResultBO conflictResult = new PlanConflictResultBO();
        conflictResult.setKey(planKey);

        /* 若任务类型为成像任务 */
        if (TaskTypeEnum.IMAGING_TASK.equals(plan.getType())) {
            // 检测是否存在冲突的成像任务
            List<BImagingTask> conflictingPlans = this.imagingTaskService.lambdaQuery()
                    .eq(BImagingTask::getSatelliteId, plan.getSatelliteId())
                    .and(i -> i.between(BImagingTask::getScheduledEndTime, planedStartTime, planedEndTime)
                            .or(i1 -> i1.between(BImagingTask::getScheduledStartTime, planedStartTime, planedEndTime))
                            .or(i2 -> i2.le(BImagingTask::getScheduledStartTime, planedStartTime).ge(BImagingTask::getScheduledEndTime, planedEndTime)))
                    .list();
            if (CollectionUtil.isNotEmpty(conflictingPlans)) {
                conflictResult.setIsConflicting(true);
                conflictResult.setImagingTasks(conflictingPlans);
                conflictResult.setConflictDescription("当前任务与其他任务存在冲突！");
            }
            return CommonResponse.success(conflictResult);
        }


        /* 同站点是否与测控圈次存在时间冲突 */
        List<BTelemetryPlan> conflictingPlans = new ArrayList<>();
        List<BTelemetryPlan> adjacentPlans = this.telemetryPlanService.lambdaQuery()
                .and(i -> i.between(BTelemetryPlan::getScheduledEndTime, planedStartTime, planedEndTime)
                        .or(i1 -> i1.between(BTelemetryPlan::getScheduledStartTime, planedStartTime, planedEndTime))
                        .or(i2 -> i2.le(BTelemetryPlan::getScheduledStartTime, planedStartTime).ge(BTelemetryPlan::getScheduledEndTime, planedEndTime)))
                .list();
        adjacentPlans.forEach(telemetryPlan -> {
            String mergeDetail = telemetryPlan.getMergeDetail();
            if (ObjectUtil.isNull(mergeDetail)) {
                // 普通任务
                if (stationId.equals(telemetryPlan.getSendStationId()) ||
                        stationId.equals(telemetryPlan.getReceiveStationId())) {
                    conflictingPlans.add(telemetryPlan);
                }
            } else {
                // 合并圈次任务
                List<BTelemetryPlan> mergePlans = JacksonUtil.jsonToList(mergeDetail, BTelemetryPlan.class);
                mergePlans.forEach(mergePlan -> {
                    if (stationId.equals(mergePlan.getSendStationId()) ||
                            stationId.equals(mergePlan.getReceiveStationId())) {
                        conflictingPlans.add(telemetryPlan);
                    }
                });
            }
        });

        if (CollectionUtil.isNotEmpty(conflictingPlans)) {
            conflictResult.setIsConflicting(true);
            conflictResult.setTelemetryPlans(conflictingPlans);
            conflictResult.setConflictDescription("当前任务与其他任务存在冲突！");
        }
        /* 同站点与其他数传任务是否存在冲突 */
        List<BDataTransmissionTask> conflictingTasks = this.dataTransmissionTaskService.lambdaQuery()
                .eq(BDataTransmissionTask::getStationId, stationId)
                .and(i -> i.between(BDataTransmissionTask::getScheduledEndTime, planedStartTime, planedEndTime)
                        .or(i1 -> i1.between(BDataTransmissionTask::getScheduledStartTime, planedStartTime, planedEndTime))
                        .or(i2 -> i2.le(BDataTransmissionTask::getScheduledStartTime, planedStartTime).ge(BDataTransmissionTask::getScheduledEndTime, planedEndTime)))
                .list();
        if (CollectionUtil.isNotEmpty(conflictingTasks)) {
            conflictResult.setIsConflicting(true);
            conflictResult.setDataTransmissionTasks(conflictingTasks);
            conflictResult.setConflictDescription("当前任务与其他任务存在冲突！");
        }

        /* 如果任务类型为测控任务或已经存在任务冲突了，直接返回任务冲突，不再继续往后判断了 */
        if (TaskTypeEnum.TELEMETRY_PLAN.equals(plan.getType()) ||
                conflictResult.getIsConflicting()) {
            return CommonResponse.success(conflictResult);
        }

        /* 能到这的是数传任务 */
        Long satelliteId = plan.getSatelliteId();
        BSatellite satellite = this.satelliteService.getById(satelliteId);
        if (TaskTypeEnum.DATA_TRANSMISSION_TASK.equals(plan.getType())) {
            /* 对数传任务进行使用限制判断 */
            Long bootTimeLimit = satellite.getDataTransmitBootTimeLimit();
            // 判断数传开机时间
            if (ObjectUtil.isNotNull(bootTimeLimit)) {
                long seconds = Duration.between(planedStartTime, planedEndTime).getSeconds();
                if (seconds > bootTimeLimit) {
                    conflictResult.setIsConflicting(true);
                    conflictResult.setConflictDescription(String.format("当前数传任务超出数传最大开始时间%s秒", bootTimeLimit));
                    return CommonResponse.success(conflictResult);
                }
            }
        }

        return CommonResponse.success(conflictResult);
    }
}
