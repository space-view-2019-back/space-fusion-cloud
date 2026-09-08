package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.task.QueryDataTransDto;
import com.ht.cloud.model.dto.telemetry.UpdateTelemetryDutyLogDto;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.BlockCategoryTypeEnum;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import com.ht.cloud.model.enums.TaskTypeEnum;
import com.ht.cloud.model.vo.BatchDataTransmissionTaskEditVO;
import com.ht.cloud.model.vo.DataTransmissionTaskEditVO;
import com.ht.cloud.model.vo.InstructionTemplateParamVO;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SatInstructionFeignService;
import com.sf.api.dto.space.PeriodNumberDTO;
import com.sf.api.feign.SatSpaceDynamicsFeignService;
import com.sf.api.feign.SpaceFusionBasicFeignService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.annotation.SatPermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * 数传任务管理
 */
@Slf4j
@Tag(name = "dataTransmissionTaskController", description = "数传任务管理相关的接口，包括数传任务的创建、更新、删除、查询等功能")
@RestController
@SatPermission(satellite = true, apiDesc = "数传任务管理")
@RequestMapping("/dataTransmissionTask")
public class DataTransmissionTaskController {

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    @Autowired
    private IBDataTransmissionTaskService dataTransmissionTaskService;

    @Autowired
    private IBStationService stationService;

    @Autowired
    private SatInstructionFeignService satInstructionFeignService;

    @Autowired
    private IRTelemetryPlanInstructionService telemetryPlanInstructionService;

    @Autowired
    private IBProviderService providerService;

    @Autowired
    private IBInstructionTemplateService instructionTemplateService;

    @Autowired
    private IBDataTransmissionFrameLogService dataTransmissionFrameLogService;

    @Autowired
    private IBProviderServiceNotifyService providerServiceNotifyService;

    @Autowired
    private SatSpaceDynamicsFeignService satSpaceDynamicsFeignService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    /**
     * 批量保存数传任务
     */
    @Operation(summary = "批量保存数传任务", description = "批量保存多个数传任务，支持一次性创建或更新多个数传任务")
    @PostMapping("/saveBatch")
    @SatPermission(satellite = true, apiDesc = "批量保存数传任务")
    public CommonResponse<?> saveBatch(@RequestBody @Valid BatchDataTransmissionTaskEditVO batchDataTransmissionTaskEditVO) {
        batchDataTransmissionTaskEditVO.getDataTransmissionTasks().forEach(taskEditVO -> {
            CommonResponse<?> response = this.update(taskEditVO);
            if (!response.isStatus()) {
                CommonResponse.error("数传任务保存出错！");
            }
        });
        return CommonResponse.success();
    }

    /**
     * 更新数传任务
     */
    @Operation(summary = "更新数传任务", description = "更新单个数传任务的信息，包括任务时间、关联的测控计划、指令模板等")
    @PostMapping("/update")
    @SatPermission(satellite = true, apiDesc = "更新数传任务")
    public CommonResponse<String> update(@RequestBody  @Valid DataTransmissionTaskEditVO taskEditVO) {
        BDataTransmissionTask task = taskEditVO.getDataTransmissionTask();
        LocalDateTime scheduledStartTime = task.getScheduledStartTime();
        LocalDateTime scheduledEndTime = task.getScheduledEndTime();

        if (ObjectUtil.isNull(scheduledStartTime) || ObjectUtil.isNull(scheduledEndTime)) {
            return CommonResponse.error("未传入任务预计开始时间或数传任务预计结束时间！");
        }

        /* 更新任务对象 */
        Long taskId = task.getId();
        Long satelliteId = task.getSatelliteId();
        LocalDateTime now = LocalDateTime.now();
        BSatellite satellite = satelliteService.getById(satelliteId);
        Map<Long, String> templateOptions = taskEditVO.getTemplateOptions();
        Long telemetryPlanId = task.getTelemetryPlanId();

        task.setCode(String.format("%s_%s", satellite.getEnName(), DateUtil.format(scheduledStartTime, "yyMMddHHmm")));
        if (ObjectUtil.isNull(taskId)) {
            // 若为创建任务
            task.setCreateTime(now);
            task.setInstructionSendFlag(0);
            task.setDatFileParseFlag(0);
        }
        task.setScheduledDuration((int) Duration.between(scheduledStartTime, scheduledEndTime).getSeconds());
        task.setUpdateTime(now);
        task.setInstructionConfig(JacksonUtil.toJsonString(templateOptions));

        /* 设置任务圈号 */
        Integer periodNumOffset = satellite.getPeriodNumOffset();
        if (ObjectUtil.isNotNull(periodNumOffset)) {
            CommonResponse<Integer> response = satSpaceDynamicsFeignService.propagatePeriodNumber(
                    new PeriodNumberDTO( satellite.getId(),scheduledStartTime));
            task.setPeriodNum(response.getInfo());
        }

        // 判断是否有测控圈次，无则清空任务指令数据
        BInstructionTemplate instructionTemplate = taskEditVO.getInstructionTemplate();
        Long instructionTemplateId = ObjectUtil.isNull(instructionTemplate) ? null : instructionTemplate.getId();
        if (ObjectUtil.isNull(telemetryPlanId)) {
            task.setInstructionTemplateId(null);
            task.setInstructionConfig(null);
        } else {
            if (ObjectUtil.isNotNull(instructionTemplate)) {
                task.setInstructionTemplateId(instructionTemplateId);
            }
        }

        // 若无需生成指令清空指令信息
        if (!taskEditVO.getIsNeedInstruction()) {
            taskEditVO.setInstructionTemplate(null);
            taskEditVO.setTemplateOptions(null);
            task.setInstructionTemplateId(null);
            task.setInstructionConfig(null);
            instructionTemplate = null;
            templateOptions = null;
        }

        /* 如果是创建任务 */
        if (ObjectUtil.isNull(taskId)) {
            // 为任务赋予一个id
            task.setId(IdUtil.getSnowflake(0, 0).nextId());
            // 如果有预设的id使用预设id
            Long presetId = taskEditVO.getPresetId();
            if (ObjectUtil.isNotNull(presetId)) {
                task.setId(presetId);
            }
            // 判断是否需要生成指令
            if (ObjectUtil.isNotNull(instructionTemplateId)) {
                this.generateTaskInstructions(task, instructionTemplate, templateOptions);
            }
            this.dataTransmissionTaskService.save(task);
            providerServiceNotifyService.pushPlanServiceNotify(task);
            return CommonResponse.success();
        }

        /* 如果是更新任务 */
        BDataTransmissionTask oldDataTransmissionTask = this.dataTransmissionTaskService.getById(taskId);
        Long originTelemetryId = oldDataTransmissionTask.getTelemetryPlanId();

        // 若之前已有测控圈次，且现在无需生成指令
        if (ObjectUtil.isNotNull(originTelemetryId) && ObjectUtil.isNull(instructionTemplate)) {
            // 判断之前的测控圈次是否已经过境了
            BTelemetryPlan oldTelemetryPlan = this.telemetryPlanService.getById(originTelemetryId);
            if (ObjectUtil.isNull(oldTelemetryPlan.getActualStartTime())) {
                // 未过境，删除原有任务指令，直接更新任务
                this.removeTaskInstructions(taskId);
                this.dataTransmissionTaskService.updateCompletely(task);
                return CommonResponse.success();
            } else {
                // 已过境
                if (originTelemetryId.equals(telemetryPlanId)) {
                    // 若新旧测控圈次相同，不报错
                    this.dataTransmissionTaskService.updateCompletely(task);
                    return CommonResponse.success();
                }
                // 新旧测控圈次不相同，报错
                return CommonResponse.error(String.format("数传任务%s对应的原有测控圈次已过境，无法变更数传任务!", taskId));
            }
        }

        /* 需要将测控圈次置空（将测控圈次置空不会生成指令） */
        if (ObjectUtil.isNull(telemetryPlanId)) {
            if (ObjectUtil.isNull(originTelemetryId) && ObjectUtil.isNull(instructionTemplate)) {
                // 之前无测控圈次，直接更新任务
                this.dataTransmissionTaskService.updateCompletely(task);
                return CommonResponse.success();
            }
        }

        /* 需要更新测控圈次，且之前无测控圈次 */
        if (ObjectUtil.isNull(originTelemetryId)) {
            if (ObjectUtil.isNotNull(instructionTemplateId)) {
                this.generateTaskInstructions(task, instructionTemplate, templateOptions);
            }
            this.dataTransmissionTaskService.updateCompletely(task);
            return CommonResponse.success();
        }

        /* 需要更新测控圈次，且之前有测控圈次 */
        BTelemetryPlan oldPlan = this.telemetryPlanService.getById(originTelemetryId);
        /* 需要生成指令 */
        // 指令模板及配置有变化
        String originInsConfig = StrUtil.isEmpty(oldDataTransmissionTask.getInstructionConfig()) ? "{}" : oldDataTransmissionTask.getInstructionConfig();
        if (!instructionTemplateId.equals(oldDataTransmissionTask.getInstructionTemplateId())
                || !JacksonUtil.toJsonString(templateOptions).equals(originInsConfig)) {
            // 判断之前的测控圈次是否已经过境了
            if (ObjectUtil.isNotNull(oldPlan.getActualStartTime())) {
                // 旧圈次已过境，报警
                return CommonResponse.error(String.format("数传任务%s对应的原有测控圈次已过境，无法变更数传任务!", taskId));
            }
            // 旧圈次未过境，更新任务圈次信息及原有指令，生成新指令
            this.removeTaskInstructions(taskId);
            this.generateTaskInstructions(task, instructionTemplate, templateOptions);
            this.dataTransmissionTaskService.updateCompletely(task);
            return CommonResponse.success();
        }
        // 指令模板及配置无变化
        if (originTelemetryId.equals(telemetryPlanId) &&
                task.getScheduledStartTime().isEqual(oldDataTransmissionTask.getScheduledStartTime()) &&
                task.getScheduledEndTime().isEqual(oldDataTransmissionTask.getScheduledEndTime())) {
            // 新旧圈次是同一圈且数传任务时间未发生改变，不生成新指令直接返回
            this.dataTransmissionTaskService.updateCompletely(task);
            return CommonResponse.success();
        } else {
            // 新旧圈次是不同圈，更新任务圈次信息及原有指令，生成新指令
            // 判断之前的测控圈次是否已经过境了
            if (ObjectUtil.isNotNull(oldPlan.getActualStartTime())) {
                // 旧圈次已过境，报警
                return CommonResponse.error(String.format("数传任务%s对应的原有测控圈次已过境，无法变更数传任务!", taskId));
            }
            this.removeTaskInstructions(taskId);
            this.generateTaskInstructions(task, instructionTemplate, templateOptions);
            this.dataTransmissionTaskService.updateCompletely(task);
            return CommonResponse.success();
        }
    }

    /**
     * 删除数传任务圈次
     *
     * @param taskId b_data_transmission_task表id
     */
    @Operation(summary = "删除数传任务", description = "删除数传任务及其关联指令")
    @PostMapping("/delete")
    @SatPermission(satellite = true, apiDesc = "删除数传任务")
    public CommonResponse<?> delete(Long taskId) {
        /* 再删除对应的任务指令 */
        boolean isRemoveIns = this.telemetryPlanInstructionService.lambdaUpdate()
                .eq(RTelemetryPlanInstruction::getTaskType, TaskTypeEnum.DATA_TRANSMISSION_TASK.getType())
                .eq(RTelemetryPlanInstruction::getTaskId, taskId)
                .remove();

        /* 先删除对应的数传任务 */
        boolean isRemoveTask = this.dataTransmissionTaskService.removeById(taskId);

        return CommonResponse.success();
    }

    /**
     * 展示数传任务圈次（分页）
     */
    @Operation(summary = "展示数传任务圈次（分页）", description = "分页展示数传任务圈次并补充地面站、指令等信息")
    @PostMapping("/listPaging")
    @SatPermission(satellite = true, apiDesc = "展示数传任务圈次（分页）")
    public CommonResponse<?> listPaging(@RequestBody @Valid DataTransmissionTaskEditVO taskVo) {
        /* 参数校验 */
        BDataTransmissionTask task = taskVo.getDataTransmissionTask();
        Page<BDataTransmissionTask> page = taskVo.getPage();
        if (ObjectUtil.isEmpty(page)) {
            return CommonResponse.error("未传入分页条件！");
        }

        /* 构建条件构造器 */
        LocalDateTime scheduledStartTime = task.getScheduledStartTime();
        LocalDateTime scheduledEndTime = task.getScheduledEndTime();

        LambdaQueryWrapper<BDataTransmissionTask> wrapper = Wrappers.lambdaQuery(BDataTransmissionTask.class);
        wrapper.eq(BDataTransmissionTask::getSatelliteId, taskVo.getSatelliteId())
                .eq(ObjectUtil.isNotEmpty(task.getDatFileParseFlag()), BDataTransmissionTask::getDatFileParseFlag, task.getDatFileParseFlag())
                .ge(ObjectUtil.isNotEmpty(scheduledStartTime), BDataTransmissionTask::getScheduledStartTime, scheduledStartTime)
                .le(ObjectUtil.isNotEmpty(scheduledEndTime), BDataTransmissionTask::getScheduledEndTime, scheduledEndTime)
                .orderByDesc(BDataTransmissionTask::getScheduledStartTime);

        /* 分页查询 */
        IPage<BDataTransmissionTask> taskPage = this.dataTransmissionTaskService.listPaging(page, wrapper);

        /* 设置地面站运营商 */
        List<BDataTransmissionTask> records = taskPage.getRecords();
        if (CollectionUtil.isNotEmpty(records)) {
            Map<Long, BProvider> IdBProviderMap = this.providerService.list().stream().collect(Collectors.toMap(BProvider::getId, e -> e));

            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            Map<Long, String>  satelliteMap = satelliteService.getSatelliteMap();
            Map<Long, String> idTemplateNameMap = this.instructionTemplateService.list().stream().collect(Collectors.toMap(BInstructionTemplate::getId, BInstructionTemplate::getName));

            List<Long> taskIds = records.stream().map(BDataTransmissionTask::getId).collect(Collectors.toList());
            Map<Long, List<RTelemetryPlanInstruction>> idPlanInsListMap = this.telemetryPlanInstructionService.lambdaQuery()
                    .eq(RTelemetryPlanInstruction::getTaskType, TaskTypeEnum.DATA_TRANSMISSION_TASK.getType())
                    .in(RTelemetryPlanInstruction::getTaskId, taskIds)
                    .list()
                    .stream().collect(Collectors.groupingBy(RTelemetryPlanInstruction::getTaskId));
            records.forEach(record -> {
                record.setSatelliteName(satelliteMap.get(record.getSatelliteId()));

                /* 设置数传任务指令 */
                List<RTelemetryPlanInstruction> planInstructions = idPlanInsListMap.get(record.getId());
                record.setPlanInstructions(planInstructions);
                /* 设置地面站运营商 */
                BStation station = record.getStation();
                if (ObjectUtil.isNotNull(station)) {
                    Long providerId = station.getProviderId();
                    record.setProvider(IdBProviderMap.get(providerId));
                }
                /* 设置测控圈次值班人员 */
                BTelemetryPlan telemetryPlan = record.getTelemetryPlan();
                if (ObjectUtil.isNotNull(telemetryPlan)) {
                    Long caretakerUserId = telemetryPlan.getCaretakerUserId();
                    if (ObjectUtil.isNotNull(caretakerUserId)) {
                        telemetryPlan.setCaretakerUserName(userBasicInfoVoMap.get(caretakerUserId).getNickname());
                    }
                }

                /* 设置指令模板名称 */
                Long instructionTemplateId = record.getInstructionTemplateId();
                if (ObjectUtil.isNotNull(instructionTemplateId)) {
                    record.setInstructionTemplateName(idTemplateNameMap.get(instructionTemplateId));
                }
            });
        }

        return CommonResponse.success(taskPage);
    }

    /**
     * 清空数传任务指令
     */
    private void removeTaskInstructions(Long taskId) {
        this.telemetryPlanInstructionService.lambdaUpdate()
                .eq(RTelemetryPlanInstruction::getTaskType, TaskTypeEnum.DATA_TRANSMISSION_TASK)
                .eq(RTelemetryPlanInstruction::getTaskId, taskId)
                .remove();
    }

    /**
     * 根据条件查询数传任务列表（分页）
     */
    @Operation(summary = "数传任务列表（分页）", description = "按条件分页查询数传任务列表")
    @PostMapping("listPageByYjz")
    @SatPermission(satellite = true, apiDesc = "数传任务列表（分页）")
    public CommonResponse<Page<BDataTransmissionTask>> listPageByYjz(@Valid @RequestBody QueryDataTransDto queryDto) {
        //     SUser user = SatStpUtil.getUserInfo(cn.dev33.satoken.stp.StpUtil.getLoginIdAsLong());
        //     Set<Long> satelliteIdSet = StrUtil.split(user.getSatellites(), ",").stream().map(item -> Long.valueOf(item)).collect(Collectors.toSet());
        //     for (Long satId : queryDto.getSatelliteIdList()) {
        //         if (!satelliteIdSet.contains(satId)) {
        //             return CommonResponse.validateError(satId + "未授权");
        //         }
        //     }
        //     long betweenDay = Math.abs(LocalDateTimeUtil.between(queryDto.getStartTime(), queryDto.getEndTime(), ChronoUnit.DAYS)), maxBetweenDay = 7;
        //     // 目前只让查QX
        //     if (betweenDay > maxBetweenDay) {
        //         return CommonResponse.validateError("查询跨度不能超过七天");
        //     }
        //     Page<BDataTransmissionTask> pageList = dataTransmissionTaskService.listPageByYjz(queryDto);
        //     if (pageList.getTotal() > 0) {
        //         Set<Long> staIdSet = pageList.getRecords().stream().filter(item -> ObjectUtil.isNotNull(item.getStationId())).map(item -> item.getStationId()).collect(Collectors.toSet());
        //         Map<Long, String> stationMap = stationService.lambdaQuery().select(BStation::getId, BStation::getName).in(BStation::getId, staIdSet).list().stream().collect(Collectors.toMap(item -> item.getId(), item -> item.getName()));
        //         pageList.getRecords().stream().filter(item -> ObjectUtil.isNotNull(item.getStationId())).forEach(item -> {
        //             item.setReceiveStation(stationMap.get(item.getStationId()));
        //         });
        //     }
        //     return CommonResponse.success(pageList);
        return CommonResponse.success();
    }

    /**
     * 生成任务指令
     */
    private void generateTaskInstructions(BDataTransmissionTask task, BInstructionTemplate instructionTemplate, Map<Long, String> templateOptions) {
        Long satelliteId = task.getSatelliteId();

        Long templateId = instructionTemplate.getId();
        InstructionTemplateParamVO templateParam = new InstructionTemplateParamVO();
        templateParam.setSatelliteId(satelliteId);
        templateParam.setTemplateId(templateId);
        templateParam.setInstructionTemplate(instructionTemplate);
        templateParam.setStartTime(DateUtil.formatByDefault(task.getScheduledStartTime()));
        templateParam.setEndTime(DateUtil.formatByDefault(task.getScheduledEndTime()));
        templateParam.setIdSelectedOptionMap(templateOptions);
        CommonResponse<List<String>> response = this.satInstructionFeignService.generateCustomTemplateInstruction(templateParam);
        if (!response.isStatus()) {
           throw new InvalidParamException(String.format("数传任务指令生成失败，原因为：%s", response.getMsg()));
        }

        /* 添加指令到测控圈次指令表中 */
        Long telemetryPlanId = task.getTelemetryPlanId();
        ArrayList<RTelemetryPlanInstruction> telemetryPlanInstructions = new ArrayList<>();
        List<String> instructionList = response.getInfo();
        List<BBlockCategory> blockCategoryList = instructionTemplate.getBlockCategoryList();

        List<RTelemetryPlanInstruction> planInstructions = telemetryPlanInstructionService.lambdaQuery()
                .eq(RTelemetryPlanInstruction::getTelemetryPlanId, telemetryPlanId)
                .orderByDesc(RTelemetryPlanInstruction::getSort)
                .list();
        int insSort = CollectionUtil.isEmpty(planInstructions) ? 0 : planInstructions.get(0).getSort();

        for (int i = 0, size = instructionList.size(); i < size; i++) {
            BBlockCategory blockCategory = blockCategoryList.get(i);
            /* 获取指令类型 */
            BlockCategoryTypeEnum type = blockCategory.getType();
            InstructionTypeEnum insType = null;
            if (type.equals(BlockCategoryTypeEnum.INSTRUCTION_BLOCK)) {
                insType = InstructionTypeEnum.PROGRAM_CONTROL_INSTRUCTION_BLOCK;
            } else if (type.equals(BlockCategoryTypeEnum.DATA_BLOCK)) {
                insType = InstructionTypeEnum.PROGRAM_CONTROL_DATA_BLOCK;
            }
            /* 构建圈次指令对象 */
            LocalDateTime now = LocalDateTime.now();
            RTelemetryPlanInstruction planInstruction = new RTelemetryPlanInstruction();
            planInstruction.setInstructionType(insType);
            planInstruction.setContent(instructionList.get(i));
            planInstruction.setSort(++insSort);
            planInstruction.setDescription(String.format("%s数传任务_%s", task.getCode(), blockCategory.getName()));
//            planInstruction.setSendStatus(0);
            planInstruction.setInsertTime(now);
            planInstruction.setTelemetryPlanId(telemetryPlanId);
            planInstruction.setTaskType(TaskTypeEnum.DATA_TRANSMISSION_TASK);
            planInstruction.setTaskId(task.getId());
//            planInstruction.setSendType(1);
//            planInstruction.setInstructionSendType(1);
            planInstruction.setSatelliteId(satelliteId);
            telemetryPlanInstructions.add(planInstruction);
        }

        /* 数传任务及数传任务指令入库 */
        this.telemetryPlanInstructionService.saveBatch(telemetryPlanInstructions);
    }

    @Operation(summary = "更新数传值班日志", description = "更新指定传值的值班日志")
    @SatPermission(satellite = true, apiDesc = "更新传值值班日志")
    @PostMapping("/updateDutyLog")
    public CommonResponse<Boolean> updateDutyLog(@RequestBody @Valid UpdateTelemetryDutyLogDto updateTelemetryDutyLogDto) {
        return CommonResponse.success(dataTransmissionTaskService.lambdaUpdate().eq(BDataTransmissionTask::getId, updateTelemetryDutyLogDto.getId())
                .eq(BDataTransmissionTask::getSatelliteId,updateTelemetryDutyLogDto.getSatelliteId())
                .set(BDataTransmissionTask::getDutyLog,updateTelemetryDutyLogDto.getDutyLog())
                .update());
    }


    /**
     * 获取虚拟信道连续性质量
     */
    @Operation(summary = "获取虚拟信道连续性质量", description = "获取数传任务虚拟信道帧连续性质量图表数据")
    @PostMapping("/getVirtualChannelQuality")
    @SatPermission(satellite = true, apiDesc = "获取虚拟信道连续性质量")
    public CommonResponse<?> getVirtualChannelQuality(Long taskId) {
        List<BDataTransmissionFrameLog> logList = this.dataTransmissionFrameLogService.lambdaQuery()
                .eq(BDataTransmissionFrameLog::getDataTransmissionTaskId, taskId)
                .ne(BDataTransmissionFrameLog::getType, 3)
                .orderByAsc(BDataTransmissionFrameLog::getSort)
                .list();

        /* 分文件名聚合帧日志 */
        Map<String, List<BDataTransmissionFrameLog>> fileNameFrameLogs = logList.stream()
                .collect(Collectors.groupingBy(BDataTransmissionFrameLog::getDatFilePath));

        /* 遍历各数传文件数据 */
        Map<String, Map<String, List<FrameContinuousChartDetail>>> fileChannelDetailMap = new HashMap<>();
        fileNameFrameLogs.forEach((fileName, frameLogs) -> {
            /* 分虚拟信道聚合帧日志 */
            Map<String, List<BDataTransmissionFrameLog>> channelNameLogs = frameLogs.stream()
                    .collect(Collectors.groupingBy(BDataTransmissionFrameLog::getVirtualChannelName));
            /* 遍历各虚拟信道数据 */
            Map<String, List<FrameContinuousChartDetail>> channelNameChannelDetailMap = new HashMap<>();
            channelNameLogs.forEach((channelName, logs) -> {
                AtomicLong systemCount = new AtomicLong(0);
                List<FrameContinuousChartDetail> chartDetails = new ArrayList<>();
                logs.forEach(log -> {
                    Long dValue = log.getFrameCountDifferentValue();
                    String preFrameAddress = log.getPreFrameAddress();
                    String nextFrameAddress = log.getNextFrameAddress();
                    String frameAdressRange = preFrameAddress + "~" + nextFrameAddress;

                    FrameContinuousChartDetail chartDetail = new FrameContinuousChartDetail();
                    chartDetail.setSystemCountStart(systemCount.get());
                    chartDetail.setSystemCountEnd(systemCount.addAndGet(dValue));
                    chartDetail.setFrameCountStart(log.getPreFrameCount());
                    chartDetail.setFrameCountEnd(log.getNextFrameCount());
                    chartDetail.setFrameAddressRange(frameAdressRange);
                    chartDetail.setType(log.getType());
                    chartDetails.add(chartDetail);
                });
                channelNameChannelDetailMap.put(channelName, chartDetails);
            });
            fileChannelDetailMap.put(fileName, channelNameChannelDetailMap);
        });

        return CommonResponse.success(fileChannelDetailMap);
    }

    @Data
    static class FrameContinuousChartDetail {
        /**
         * 系统自定义计数开始
         */
        private Long systemCountStart;

        /**
         * 系统自定义计数结束
         */
        private Long systemCountEnd;

        /**
         * 数传帧计数开始
         */
        private Long frameCountStart;

        /**
         * 数传帧计数结束
         */
        private Long frameCountEnd;

        /**
         * 当前帧地址区间
         */
        private String frameAddressRange;

        /**
         * 1-正常 2-缺失
         */
        private Integer type;
    }
}
