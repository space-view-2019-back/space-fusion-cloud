package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.BlockCategoryTypeEnum;
import com.ht.cloud.model.enums.InsSendTypeEnum;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import com.ht.cloud.model.enums.TaskTypeEnum;
import com.ht.cloud.model.vo.BatchSaveImagingTaskEditVO;
import com.ht.cloud.model.vo.ImagingTaskEditVO;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 成像任务管理
 */
@Tag(name = "imagingTaskController", description = "成像任务管理相关的接口，包括成像任务的创建、更新、删除、查询等功能")
@RestController
@SatPermission(satellite = true, apiDesc = "成像任务管理")
@RequestMapping("/imagingTask")
public class ImagingTaskController {

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    @Autowired
    private SatInstructionFeignService satInstructionFeignService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBImagingTaskService imagingTaskService;

    @Autowired
    private IRTelemetryPlanInstructionService telemetryPlanInstructionService;

    @Autowired
    private IBInstructionTemplateService instructionTemplateService;

    @Autowired
    private SatSpaceDynamicsFeignService satSpaceDynamicsFeignService;


    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    /**
     * 批量保存成像任务
     */
    @Operation(summary = "批量保存成像任务", description = "批量保存多个成像任务，支持一次性创建或更新多个成像任务")
    @PostMapping("/saveBatch")
    @SatPermission(satellite = true, apiDesc = "批量保存成像任务")
    public CommonResponse<?> saveBatch(@RequestBody @Valid BatchSaveImagingTaskEditVO saveImagingTaskEditVO) {
        for (ImagingTaskEditVO taskEditVO : saveImagingTaskEditVO.getImagingTaskList()) {
            CommonResponse<?> response = this.update(taskEditVO);
            if (!response.isStatus()) {
                String errorMsg = response.getMsg();
                LocalDateTime startTime = taskEditVO.getImagingTask().getScheduledStartTime();
                LocalDateTime endTime = taskEditVO.getImagingTask().getScheduledEndTime();
                errorMsg = String.format("时间为%s到%s的成像任务保存出错，原因为%s", startTime, endTime, errorMsg);
                return CommonResponse.error(errorMsg);
            }
        }
        return CommonResponse.success();
    }

    /**
     * 更新成像任务
     */
    @Operation(summary = "更新成像任务", description = "更新单个成像任务的信息，包括任务时间、关联的测控计划、指令模板等")
    @PostMapping("/update")
    @SatPermission(satellite = true, apiDesc = "更新成像任务")
    public CommonResponse<?> update(@RequestBody @Valid ImagingTaskEditVO taskEditVO) {
        BImagingTask task = taskEditVO.getImagingTask();
        LocalDateTime scheduledStartTime = task.getScheduledStartTime();
        LocalDateTime scheduledEndTime = task.getScheduledEndTime();

        if (ObjectUtil.isNull(scheduledStartTime) || ObjectUtil.isNull(scheduledEndTime)) {
            return CommonResponse.error("未传入任务预计开始时间或成像任务预计结束时间！");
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
            Long presetId = taskEditVO.getPresetId();
            if (ObjectUtil.isNotNull(presetId)) {
                task.setId(presetId);
            }
            // 若为创建任务
            task.setCreateTime(now);
            task.setInstructionFlag(0);
        }
        task.setUpdateTime(now);
        task.setTemplateConfig(JacksonUtil.toJsonString(templateOptions));

        /* 设置任务圈号 */
        Integer periodNumOffset = satellite.getPeriodNumOffset();
        if (ObjectUtil.isNotNull(periodNumOffset)) {
            CommonResponse<Integer> response = satSpaceDynamicsFeignService.propagatePeriodNumber(
                    new PeriodNumberDTO(satellite.getId(),scheduledStartTime));
            task.setPeriodNum(response.getInfo());
        }

        // 判断是否有测控圈次，无则清空任务指令数据
        BInstructionTemplate instructionTemplate = taskEditVO.getInstructionTemplate();
        Long instructionTemplateId = ObjectUtil.isNull(instructionTemplate) ? null : instructionTemplate.getId();
        if (ObjectUtil.isNull(telemetryPlanId)) {
            task.setTemplateId(null);
            task.setTemplateConfig(null);
        } else {
            if (ObjectUtil.isNotNull(instructionTemplate)) {
                task.setTemplateId(instructionTemplateId);
            }
        }

        // 若无需生成指令清空指令信息
        if (!taskEditVO.getIsNeedInstruction()) {
            taskEditVO.setInstructionTemplate(null);
            taskEditVO.setTemplateOptions(null);
            task.setTemplateId(null);
            task.setTemplateConfig(null);
            instructionTemplate = null;
            templateOptions = null;
        }

        /* 如果是创建任务 */
        if (ObjectUtil.isNull(taskId)) {
            // 为任务赋予一个id
            task.setId(IdUtil.getSnowflakeNextId());
            // 如果有预设的id使用预设id
            Long presetId = taskEditVO.getPresetId();
            if (ObjectUtil.isNotNull(presetId)) {
                task.setId(presetId);
            }
            //二次确定
            BImagingTask oldImagingTask = this.imagingTaskService.getById(task.getId());
            if(ObjectUtil.isNull(oldImagingTask)) {
                // 判断是否需要生成指令
                if (ObjectUtil.isNotNull(instructionTemplateId)) {
                    this.generateTaskInstructions(task, instructionTemplate, templateOptions);
                }
                this.imagingTaskService.save(task);
                return CommonResponse.success();
            }
        }

        /* 如果是更新任务 */
        BImagingTask oldImagingTask = this.imagingTaskService.getById(task.getId());
        Long originTelemetryId = oldImagingTask.getTelemetryPlanId();
        // 若之前已有测控圈次，且现在无需生成指令
        if (ObjectUtil.isNotNull(originTelemetryId) && ObjectUtil.isNull(instructionTemplate)) {
            // 判断之前的测控圈次是否已经过境了
            BTelemetryPlan oldTelemetryPlan = this.telemetryPlanService.getById(originTelemetryId);
            if (ObjectUtil.isNull(oldTelemetryPlan.getActualStartTime())) {
                // 未过境，删除原有任务指令，直接更新任务
                this.removeTaskInstructions(taskId);
                this.imagingTaskService.updateCompletely(task);
                return CommonResponse.success();
            } else {
                // 已过境
                if (originTelemetryId.equals(telemetryPlanId)) {
                    // 若新旧测控圈次相同，不报错
                    this.imagingTaskService.updateCompletely(task);
                    return CommonResponse.success();
                }
                // 新旧测控圈次不相同，报错
                return CommonResponse.error(String.format("成像任务%s对应的原有测控圈次已过境，无法变更成像任务!", taskId));
            }
        }

        /* 需要将测控圈次置空（将测控圈次置空不会生成指令） */
        if (ObjectUtil.isNull(telemetryPlanId)) {
            if (ObjectUtil.isNull(originTelemetryId) && ObjectUtil.isNull(instructionTemplate)) {
                // 之前无测控圈次，直接更新任务
                this.imagingTaskService.updateCompletely(task);
                return CommonResponse.success();
            }
        }

        /* 需要更新测控圈次，且之前无测控圈次 */
        if (ObjectUtil.isNull(originTelemetryId)) {
            if (ObjectUtil.isNotNull(instructionTemplateId)) {
                this.generateTaskInstructions(task, instructionTemplate, templateOptions);
            }
            this.imagingTaskService.updateCompletely(task);
            return CommonResponse.success();
        }

        /* 需要更新测控圈次，且之前有测控圈次 */
        BTelemetryPlan oldTelemetryPlan = this.telemetryPlanService.getById(originTelemetryId);
        /* 需要生成指令 */
        // 指令模板及配置有变化
        String originInsConfig = StrUtil.isEmpty(oldImagingTask.getTemplateConfig()) ? "{}" : oldImagingTask.getTemplateConfig();
        if (!instructionTemplateId.equals(oldImagingTask.getTemplateId())
                || !JacksonUtil.toJsonString(templateOptions).equals(originInsConfig)) {
            // 判断之前的测控圈次是否已经过境了
            if (ObjectUtil.isNotNull(oldTelemetryPlan.getActualStartTime())) {
                // 旧圈次已过境，报警
                return CommonResponse.error(String.format("成像任务%s对应的原有测控圈次已过境，无法变更成像任务!", taskId));
            }
            // 旧圈次未过境，更新任务圈次信息及原有指令，生成新指令
            this.removeTaskInstructions(taskId);
            this.generateTaskInstructions(task, instructionTemplate, templateOptions);
            this.imagingTaskService.updateCompletely(task);
            return CommonResponse.success();
        }
        // 指令模板及配置无变化
        if (originTelemetryId.equals(telemetryPlanId) &&
                task.getScheduledStartTime().isEqual(oldImagingTask.getScheduledStartTime()) &&
                task.getScheduledEndTime().isEqual(oldImagingTask.getScheduledEndTime())) {
            // 新旧圈次是同一圈且数传任务时间未发生改变，不生成新指令直接返回
            this.imagingTaskService.updateCompletely(task);
            return CommonResponse.success();
        } else {
            // 新旧圈次是不同圈，更新任务圈次信息及原有指令，生成新指令
            // 判断之前的测控圈次是否已经过境了
            if (ObjectUtil.isNotNull(oldTelemetryPlan.getActualStartTime())) {
                // 旧圈次已过境，报警
                return CommonResponse.error(String.format("成像任务%s对应的原有测控圈次已过境，无法变更成像任务!", taskId));
            }
            this.removeTaskInstructions(taskId);
            this.generateTaskInstructions(task, instructionTemplate, templateOptions);
            this.imagingTaskService.updateCompletely(task);
            return CommonResponse.success();
        }
    }


    /**
     * 删除成像任务圈次
     *
     * @param taskId b_imaging_task表id
     */
    @PostMapping("/delete")
    @SatPermission(satellite = true, apiDesc = "删除成像任务圈次")
    public CommonResponse<?> delete(Long taskId) {
        /* 再删除对应的任务指令 */
        boolean isRemoveIns = this.telemetryPlanInstructionService.lambdaUpdate()
                .eq(RTelemetryPlanInstruction::getTaskType, TaskTypeEnum.IMAGING_TASK.getType())
                .eq(RTelemetryPlanInstruction::getTaskId, taskId)
                .remove();

        /* 先删除对应的成像任务 */
        boolean isRemoveTask = this.imagingTaskService.removeById(taskId);

        return CommonResponse.success();
    }

    @PostMapping("/listPaging")
    @SatPermission(satellite = true, apiDesc = "成像任务列表（分页）")
    public CommonResponse<?> listPaging(@RequestBody @Valid ImagingTaskEditVO taskVo) {
        /* 参数校验 */
        BImagingTask imagingTask = taskVo.getImagingTask();
        Page<BImagingTask> page = taskVo.getPage();

        if (ObjectUtil.isEmpty(page)) {
            return CommonResponse.error("未传入分页条件！");
        }

        /* 构建条件构造器 */
        LocalDateTime scheduledStartTime = imagingTask.getScheduledStartTime();
        LocalDateTime scheduledEndTime = imagingTask.getScheduledEndTime();

        LambdaQueryWrapper<BImagingTask> wrapper = Wrappers.lambdaQuery(BImagingTask.class);
        wrapper.eq(BImagingTask::getSatelliteId, taskVo.getSatelliteId())
                .ge(ObjectUtil.isNotEmpty(scheduledStartTime), BImagingTask::getScheduledStartTime, scheduledStartTime)
                .le(ObjectUtil.isNotEmpty(scheduledEndTime), BImagingTask::getScheduledStartTime, scheduledEndTime)
                .orderByDesc(BImagingTask::getScheduledStartTime);

        /* 分页查询 */
        IPage<BImagingTask> taskPage = this.imagingTaskService.listPaging(page, wrapper);
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();

        /* 设置任务其他相关信息 */
        Map<Long, String> idTemplateNameMap = this.instructionTemplateService.list().stream().collect(Collectors.toMap(BInstructionTemplate::getId, BInstructionTemplate::getName));
        List<BImagingTask> records = taskPage.getRecords();

        records.forEach(record -> {
            /* 设置测控圈次值班人员 */
            BTelemetryPlan telemetryPlan = record.getTelemetryPlan();
            if (ObjectUtil.isNotNull(telemetryPlan)) {
                Long caretakerUserId = telemetryPlan.getCaretakerUserId();
                if (ObjectUtil.isNotNull(caretakerUserId)) {
                    telemetryPlan.setCaretakerUserName(userBasicInfoVoMap.get(caretakerUserId).getNickname());
                }
            }

            /* 设置指令模板名称 */
            Long instructionTemplateId = record.getTemplateId();
            if (ObjectUtil.isNotNull(instructionTemplateId)) {
                record.setTemplateName(idTemplateNameMap.get(instructionTemplateId));
            }
        });
        return CommonResponse.success(taskPage);
    }

    @PostMapping("/showDetail")
    @SatPermission(satellite = true, apiDesc = "展示成像任务详情")
    public CommonResponse<?> showDetail(@RequestParam Long id) {
        BImagingTask imagingTask = imagingTaskService.getById(id);
        if (ObjectUtil.isEmpty(imagingTask)) {
            return CommonResponse.error("传入的ID错误！");
        }
        Map<String, Object> retObject = new HashMap<>();
        retObject.put("telemetryPlan", telemetryPlanService.getById(imagingTask.getTelemetryPlanId()));
        retObject.put("insList", telemetryPlanInstructionService.lambdaQuery()
                .eq(RTelemetryPlanInstruction::getTelemetryPlanId, imagingTask.getTelemetryPlanId())
                .eq(RTelemetryPlanInstruction::getTaskId, id)
                .eq(RTelemetryPlanInstruction::getTaskType, 3).orderByAsc(RTelemetryPlanInstruction::getSort).list());
        return CommonResponse.success(retObject);
    }


    /**
     * 生成任务指令
     */
    private void generateTaskInstructions(BImagingTask task, BInstructionTemplate instructionTemplate, Map<Long, String> templateOptions) {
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
            throw new InvalidParamException(String.format("成像任务指令生成失败，原因为：%s", response.getMsg()));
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
            planInstruction.setDescription(String.format("%s成像任务_%s", task.getCode(), blockCategory.getName()));
            planInstruction.setInsertTime(now);
            planInstruction.setTelemetryPlanId(telemetryPlanId);
            planInstruction.setTaskType(TaskTypeEnum.IMAGING_TASK);
            planInstruction.setTaskId(task.getId());
            planInstruction.setInstructionSendType(InsSendTypeEnum.AUTO);
            planInstruction.setSatelliteId(satelliteId);
            telemetryPlanInstructions.add(planInstruction);
        }

        /* 成像任务及成像任务指令入库 */
        this.telemetryPlanInstructionService.saveBatch(telemetryPlanInstructions);
    }

    /**
     * 清空成像任务指令
     */
    private void removeTaskInstructions(Long taskId) {
        this.telemetryPlanInstructionService.lambdaUpdate()
                .eq(RTelemetryPlanInstruction::getTaskType, TaskTypeEnum.IMAGING_TASK.getType())
                .eq(RTelemetryPlanInstruction::getTaskId, taskId)
                .remove();
    }

}
