package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.nacos.client.naming.utils.CollectionUtils;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.dto.*;
import com.ht.cloud.model.dto.task.BatchSaveTelemetryInsDTO;
import com.ht.cloud.model.dto.task.UpdateTaskDescDTO;
import com.ht.cloud.model.dto.telemetry.*;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.InsSendTypeEnum;
import com.ht.cloud.model.enums.InstructionStatusEnum;
import com.ht.cloud.model.enums.InstructionTypeEnum;
import com.ht.cloud.model.enums.TaskTypeEnum;
import com.ht.cloud.model.vo.TaskPlanCustomBlockVO;
import com.ht.cloud.model.vo.TaskPlanDetailVO;
import com.ht.cloud.model.vo.screen.TelemetryInfoVo;
import com.ht.cloud.model.vo.screen.TelemetryTotalVo;
import com.ht.cloud.model.vo.telemetry.LastTelemetryPlanVO;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SatInstructionFeignService;
import com.sf.api.dto.space.PeriodNumberDTO;
import com.sf.api.feign.SatSpaceDynamicsFeignService;
import com.sf.api.feign.SpaceFusionBasicFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 测控计划Controller
 */
@Tag(name = "telemetryPlanController", description = "测控计划相关的接口，包括测控计划查询、保存、删除、状态管理等功能")
@RestController
@SatPermission(satellite = true, apiDesc = "测控计划")
@RequestMapping("/telemetryPlan")
@Slf4j
public class TelemetryPlanController {

    @Autowired
    private IBStationService stationService;

    @Autowired
    private IBProviderService providerService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBInstructionService instructionService;

    @Autowired
    private ISScheduleJobService scheduleJobService;

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    @Autowired
    private SatInstructionFeignService satInstructionFeignService;

    @Autowired
    private IBProviderServiceNotifyService providerServiceNotifyService;

    @Autowired
    private IRTelemetryPlanInstructionService planInstructionService;

    @Autowired
    private ISTelemetryPlanInstructionLogService planInstructionLogService;

    @Autowired
    private IRTelemetryPlanInstructionService telemetryPlanInstructionService;

    @Autowired
    private IBImagingTaskService imagingTaskService;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private SatSpaceDynamicsFeignService satSpaceDynamicsFeignService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;


    /**
     * 批量保存测控任务。
     * <p>
     * 该接口用于批量保存多个测控任务，接收来自前端的任务计划数据列表，并进行数据校验、排序和手动合并处理后保存。
     *
     * @param saveTelemetryPlanDto 包含卫星ID和任务计划列表的请求对象，经过校验，任务计划列表会按照任务开始时间进行排序。
     * @return CommonResponse<Object> 操作成功时返回一个通用的成功响应。
     */
    @Operation(summary = "批量保存测控任务", description = "批量保存多个测控任务，接收来自前端的任务计划数据列表，并进行数据校验、排序和手动合并处理后保存")
    @PostMapping(value = "/saveBatch")
    @SatPermission(satellite = true, apiDesc = "批量保存测控任务")
    public CommonResponse<Object> saveBatch(@RequestBody @Valid BatchSaveTelemetryPlanDto saveTelemetryPlanDto) {
        List<SaveTelemetryPlanDto> telemetryPlanDtoList = saveTelemetryPlanDto.getTelemetryPlanDtoList();
        EntityValidateUtil.valid(telemetryPlanDtoList);
        telemetryPlanDtoList.sort(Comparator.comparing(SaveTelemetryPlanDto::getScheduledStartTime));
        Long mergeId = IdUtil.getSnowflakeNextId();
        Map<Long, Long> mergeIdMap = new HashMap<>();
        for (int index = 0; index < telemetryPlanDtoList.size(); index++) {
            SaveTelemetryPlanDto item = telemetryPlanDtoList.get(index);
            // 手动合并，直接替换ID
            if (ObjectUtil.isNotNull(item.getMergeId())) {
                if (null == mergeIdMap.get(item.getMergeId())) {
                    mergeIdMap.put(item.getMergeId(), mergeId);
                    mergeId = IdUtil.getSnowflakeNextId();
                }
                item.setMergeId(mergeIdMap.get(item.getMergeId()));
            }
        }
        batchSaveTelemetryPlan(Boolean.FALSE,saveTelemetryPlanDto.getSatelliteId(), telemetryPlanDtoList);
        return CommonResponse.success();
    }

    /**
     * 添加或修改测控任务。
     * <p>
     * 该接口用于添加或修改测控任务，接收来自前端的任务计划信息，并批量保存测控任务数据。
     *
     * @param taskPlan 包含任务计划信息的请求对象，经过校验，包括卫星ID和任务详细信息。
     * @return CommonResponse<Object> 操作成功时返回一个通用的成功响应。
     */
    @Operation(summary = "添加或修改测控任务", description = "添加或修改测控任务，接收来自前端的任务计划信息，并批量保存测控任务数据")
    @SatPermission(satellite = true, apiDesc = "添加或修改测控任务")
    @PostMapping("/update")
    public CommonResponse<Object> update(@RequestBody @Valid SaveTelemetryPlanDto taskPlan) {
        batchSaveTelemetryPlan(Boolean.TRUE, taskPlan.getSatelliteId(), Arrays.asList(taskPlan));
        return CommonResponse.success();
    }

    private void batchSaveTelemetryPlan(Boolean update, Long satelliteId, List<SaveTelemetryPlanDto> telemetryPlanDtoList) {
        Long loginId = SpaceFusionStpUtil.getLoginId();
        // 从缓存中拿取所有的卫星缓存
        StringBuilder info = new StringBuilder();
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();

        BSatellite satellite = satelliteService.getById(satelliteId);
        /*校验参数准确性*/
        for (int index = 0; index < telemetryPlanDtoList.size(); index++) {
            SaveTelemetryPlanDto taskPlan = telemetryPlanDtoList.get(index);
            final int fIndex = index + 1;
            taskPlan.setSatelliteId(satelliteId);
            if (ObjectUtil.isNotNull(taskPlan.getCaretakerUserId()) &&
                    !userBasicInfoVoMap.containsKey(taskPlan.getCaretakerUserId())) {
                info.append(String.format("序号：%s , 运管人员id错误【%s】\r\n", fIndex, taskPlan.getCaretakerUserId()));
                continue;
            }
            saveTelemetryPlan(update, taskPlan.transEty(), taskPlan.getDetailList(), satellite, loginId);
        }
        if (!info.isEmpty()) {
            throw new InvalidParamException(info.toString());
        }
    }

    private BTelemetryPlan saveTelemetryPlan(Boolean update, BTelemetryPlan taskPlan, List<TaskPlanDetailVO> detailList, BSatellite satellite, Long curUserId) {
        BTelemetryPlan ety = new BTelemetryPlan();
        /* 设置圈次信息 */
        ety.setSendStationId(taskPlan.getReceiveStationId());
        ety.setUpdateTime(DateUtil.nowWithoutMillisecond());
        if (null == taskPlan.getId()) {
            BeanUtils.copyProperties(taskPlan, ety, "actualStartTime", "actualEndTime");
            ety.setIsAutoAdd(false);
            // 设置圈次名称
            ety.setCode(getCode(satellite.getEnName(), taskPlan.getScheduledStartTime()));
        } else {
            BeanUtils.copyProperties(taskPlan, ety);
        }
        /* 设置任务圈号 */
        Integer periodNumOffset = satellite.getPeriodNumOffset();
        if (ObjectUtil.isNotNull(periodNumOffset)) {
            Integer  periodNum = satSpaceDynamicsFeignService.propagatePeriodNumber(new PeriodNumberDTO(satellite.getId(),taskPlan.getScheduledStartTime())).getInfo();
            log.info("【{}】圈号 {}",ety.getCode(),periodNum);
            ety.setPeriodNum(periodNum);
        }

        taskPlan.setSatelliteId(satellite.getId());
        telemetryPlanService.saveOrUpdate(ety);
        providerServiceNotifyService.pushPlanServiceNotify(ety);
        removeScheduleJobByPlanId(ety.getId());
        saveScheduleJob(satellite, curUserId, ety);

        if (!CollectionUtils.isEmpty(detailList)) {
            List<Long> unRemoveInsId = new ArrayList<>();
            RTelemetryPlanInstruction lastIns = telemetryPlanInstructionService.lambdaQuery()
                    .eq(RTelemetryPlanInstruction::getTaskType, TaskTypeEnum.TELEMETRY_PLAN.getType())
                    .eq(RTelemetryPlanInstruction::getTelemetryPlanId, ety.getId()).orderByDesc(RTelemetryPlanInstruction::getSort).last("limit 1 offset 0").one();
            int sortIndex = null == lastIns ? 1 : lastIns.getSort();
            List<RTelemetryPlanInstruction> telInsList = new ArrayList<>();
            for (TaskPlanDetailVO detail : detailList) {
                if (null != detail.getTelemetryPlanInsId()) {
                    unRemoveInsId.add(detail.getTelemetryPlanInsId());
                    continue;
                }
                if (null == detail.getInsId()) {
                    saveCustomRTelemetryPlanInfo(telInsList, detail, ety, curUserId, taskPlan.getSatelliteId(),
                            sortIndex);
                } else {
                    saveInsFormatRTelemetryPlanInfo(telInsList, detail, ety, curUserId, taskPlan.getSatelliteId(),
                            sortIndex);
                }
                sortIndex += 1;
            }
            telemetryPlanInstructionService.lambdaUpdate()
                    .eq(RTelemetryPlanInstruction::getTaskType, TaskTypeEnum.TELEMETRY_PLAN.getType())
                    .eq(RTelemetryPlanInstruction::getTelemetryPlanId, ety.getId())
                    .notIn(!unRemoveInsId.isEmpty(), RTelemetryPlanInstruction::getId, unRemoveInsId).remove();
            telemetryPlanInstructionService.saveBatch(telInsList);
        } else if(!update) {
            telemetryPlanInstructionService.lambdaUpdate()
                    .eq(RTelemetryPlanInstruction::getTaskType, TaskTypeEnum.TELEMETRY_PLAN.getType())
                    .eq(RTelemetryPlanInstruction::getTelemetryPlanId, ety.getId()).remove();
        }
        return ety;
    }
    /**
     * 获取圈次名称
     *
     * @param enName 卫星英文名
     * @param time   时间
     * @return
     */
    private String getCode(String enName, LocalDateTime time) {
        return enName.toUpperCase() + "_" + DateUtil.format(time, "yyMMddHHmm");
    }

    private void saveCustomRTelemetryPlanInfo(List<RTelemetryPlanInstruction> telInsList, TaskPlanDetailVO detail,
                                              BTelemetryPlan ety, Long curUserId, Long satelliteId, Integer sortIndex) {
        // 如果包含指令
        if (null != detail.getDataBlock()) {
            TaskPlanCustomBlockVO customBlock = detail.getDataBlock();
            telInsList.add(generateTelemetryPlanInstruction(detail.getInstructionSendType(), customBlock.getContent(), customBlock.getDescription(),
                    detail.getInsType(), TaskTypeEnum.TELEMETRY_PLAN, sortIndex + 1, null, ety.getId(), ety.getId(), curUserId, satelliteId));
        }
    }

    private CommonResponse<?> saveScheduleJob(@RequestBody SaveAutoJobDto saveAutoJobDto) {
        if (!saveAutoJobDto.isRemove()) {
            List<Long> removeJobIdList = new ArrayList<>();
            saveAutoJobDto.getPlanDataMap().values().stream().forEach(bTelemetryPlans -> {
                removeJobIdList.addAll(bTelemetryPlans.stream().map(item -> item.getId()).collect(Collectors.toList()));
            });
            Long[] removeJobId = removeJobIdList.toArray(new Long[]{});
            removeScheduleJobByPlanId(removeJobId);
        }
        Map<Long, BSatellite> satelliteMap = satelliteService.lambdaQuery().in(BSatellite::getId, saveAutoJobDto.getPlanDataMap().keySet()).list().stream().collect(Collectors.toMap(BSatellite::getId, e -> e));
        satelliteMap.forEach((satKey, satellite) -> {
            saveAutoJobDto.getPlanDataMap().values().stream().forEach(bTelemetryPlans -> {
                saveScheduleJob(satellite, saveAutoJobDto.getCurUserId(), saveAutoJobDto.getPlanDataMap().get(satKey).toArray(new BTelemetryPlan[]{}));
            });
        });
        return CommonResponse.success();
    }

    private void saveScheduleJob(BSatellite satellite, Long curUserId, BTelemetryPlan... planList) {
        for (BTelemetryPlan ety : planList) {
            // 新建对应圈次quartz任务
            SScheduleJob tempScheduleJob = new SScheduleJob();
            LocalDateTime startTime = ety.getScheduledStartTime();
            startTime = startTime.minusMinutes(SatSystemGlobalConstant.MIN_AHEAD_OF_SCHEDULE);
            tempScheduleJob.setJobName(satellite.getCnName() + "入境提示消息" + startTime + "tid:" + ety.getId());
            tempScheduleJob.setCronExpression(DateUtil.toCorn(startTime));
            tempScheduleJob.setBeanName("quartzJob");
            tempScheduleJob.setMethodName("sendTelemetryPlanToDingTalk");
            tempScheduleJob.setStatus(1);
            tempScheduleJob.setDeleteFlag(0);
            tempScheduleJob.setCreatedTime(LocalDateTime.now());
            tempScheduleJob.setCreatorId(curUserId);
            tempScheduleJob.setInvokeParam("{\"id\":" + ety.getId() + "}");
            scheduleJobService.add(tempScheduleJob);
        }

    }

    private RTelemetryPlanInstruction generateTelemetryPlanInstruction(InsSendTypeEnum instructionSendType, String content, String description, InstructionTypeEnum insType,
                                                                       TaskTypeEnum taskTypeEnum, Integer sort, Long insId, Long taskId, Long telemetryPlanId, Long curUserId, Long satelliteId) {
        RTelemetryPlanInstruction addTelPlanIns = new RTelemetryPlanInstruction();
        addTelPlanIns.setDescription(description);
        addTelPlanIns.setInstructionType(insType);
        addTelPlanIns.setInstructionId(insId);
        addTelPlanIns.setInstructionSendType(instructionSendType);
        addTelPlanIns.setSendStatus(InstructionStatusEnum.HANDLE_WAITING);
        addTelPlanIns.setTaskType(taskTypeEnum);
        addTelPlanIns.setSort(sort);
        addTelPlanIns.setTaskId(taskId);
        addTelPlanIns.setTelemetryPlanId(telemetryPlanId);
        addTelPlanIns.setInsertUserId(curUserId);
        addTelPlanIns.setInsertTime(LocalDateTime.now());
        addTelPlanIns.setContent(content);
        // 指令包装
        CommonResponse<String> generateRet = satInstructionFeignService.generateInstruction(satelliteId, content, addTelPlanIns.getInstructionType().getType());
        if (generateRet.isStatus()) {
            addTelPlanIns.setContentBlock(generateRet.getInfo());
        }
        return addTelPlanIns;
    }

    private void saveInsFormatRTelemetryPlanInfo(List<RTelemetryPlanInstruction> telInsList, TaskPlanDetailVO detail,
                                                 BTelemetryPlan ety, Long curUserId, Long satelliteId, Integer sortIndex) {
        // 如果包含指令
        if (null != detail.getInsId()) {
            BInstruction ins = instructionService.lambdaQuery()
                    .eq(BInstruction::getSatelliteId, satelliteId)
                    .eq(BInstruction::getIsDisable, false)
                    .eq(BInstruction::getId, detail.getInsId()).one();
            telInsList.add(generateTelemetryPlanInstruction(detail.getInstructionSendType(), ins.getContent(), ins.getName(),
                    ins.getType(), TaskTypeEnum.TELEMETRY_PLAN, sortIndex + 1, ins.getId(), ety.getId(), ety.getId(), curUserId, satelliteId));
        }
    }


    //    /**
//     * 通过telemetryPlanId获取对应的ScheduleJob
//     */
    public void removeScheduleJobByPlanId(Long... telemetryPlanId) {
        List<SScheduleJob> scheduleJob = this.getScheduleJobByPlanId(telemetryPlanId);
        if (CollectionUtil.isNotEmpty(scheduleJob)) {
            for (SScheduleJob jbo : scheduleJob) {
                scheduleJobService.delete(jbo.getId());
            }
        }
    }

    /**
     * 通过telemetryPlanId获取对应的ScheduleJob
     */
    private List<SScheduleJob> getScheduleJobByPlanId(Long... telemetryPlanId) {
        List<String> paramList = new ArrayList<>();
        String paramFmt = "{\"id\":%s}";
        for (Long id : telemetryPlanId) {
            paramList.add(String.format(paramFmt, id));
        }
        return scheduleJobService.lambdaQuery()
                .eq(SScheduleJob::getMethodName, "sendTelemetryPlanToDingTalk")
                .in(SScheduleJob::getInvokeParam, paramList).list();
    }

    /**
     * 添加或修改圈次描述。
     * <p>
     * 该接口用于添加或修改遥测计划的圈次描述信息，接收来自前端的描述信息并进行更新操作。
     *
     * @param taskDescDTO 包含更新描述信息的请求对象，包含圈次ID和描述内容，经过校验。
     * @return CommonResponse<Object> 操作成功时返回一个通用的成功响应。
     */
    @Operation(summary = "添加或修改圈次描述", description = "添加或修改圈次描述")
    @PostMapping("/updateDesc")
    @SatPermission(satellite = true, apiDesc = "添加或修改圈次描述")
    public CommonResponse<Object> updateDesc(@RequestBody @Valid UpdateTaskDescDTO taskDescDTO) {
        telemetryPlanService.lambdaUpdate()
                .set(BTelemetryPlan::getDescription, taskDescDTO.getDesc())
                .eq(BTelemetryPlan::getId, taskDescDTO.getId())
                .eq(BTelemetryPlan::getSatelliteId, taskDescDTO.getSatelliteId()).update();
        return CommonResponse.success();
    }

    @Operation(summary = "批量删除测控任务", description = "批量删除测控任务")
    @PostMapping("/batchRemove")
    @SatPermission(satellite = true, apiDesc = "批量删除测控任务")
    public CommonResponse<?> batchRemove(@RequestBody @Valid BatchRemoveDTO batchRemoveDTO) {
        /* 先找到对应指令 */
        List<RTelemetryPlanInstruction> insList = planInstructionService.lambdaQuery()
                .select(RTelemetryPlanInstruction::getId)
                .in(RTelemetryPlanInstruction::getTelemetryPlanId, batchRemoveDTO.getDataIds())
                .list();

        if (CollectionUtil.isNotEmpty(insList)) {
            List<Long> insIdList = insList.stream().map(RTelemetryPlanInstruction::getId).collect(Collectors.toList());
            /* 删除数传任务指令日志，否则关联查询会报错 */
            planInstructionLogService.lambdaUpdate()
                    .in(STelemetryPlanInstructionLog::getInstructionId, insIdList)
                    .remove();
            /* 删除对应遥测圈次中数传任务指令 */
            planInstructionService.lambdaUpdate()
                    .in(RTelemetryPlanInstruction::getId, insIdList)
                    .remove();
        }
        removeScheduleJobByPlanId(batchRemoveDTO.getDataIds().toArray(new Long[]{}));
        telemetryPlanService.removeByIds(batchRemoveDTO.getDataIds());
        return CommonResponse.success();
    }


    @Operation(summary = "获取测控计划指令", description = "获取测控计划指令列表")
    @PostMapping(value = "/getTelemetryPlanIns")
    @SatPermission(satellite = true, apiDesc = "批量删除测控任务")
    public CommonResponse<List<RTelemetryPlanInstruction>> getTelemetryPlanIns(@RequestBody @Valid QueryDataDTO queryDataDTO) {
        List<RTelemetryPlanInstruction> dataList = telemetryPlanInstructionService.lambdaQuery()
                .eq(RTelemetryPlanInstruction::getTelemetryPlanId, queryDataDTO.getDataId())
//                .eq(RTelemetryPlanInstruction::getSatelliteId, queryDataDTO.getSatelliteId())
                .orderByAsc(RTelemetryPlanInstruction::getSort).list();
        dataList.forEach(item->item.setSatelliteId(queryDataDTO.getSatelliteId()));
        return CommonResponse.success(dataList);
    }


    @Operation(summary = "获取软件上注指令", description = "获取软件上注指令列表")
    @PostMapping(value = "/getUploadInstructions")
    @SatPermission(satellite = true, apiDesc = "获取软件上注指令")
    public CommonResponse<Object> getUploadInstructions(@RequestBody @Valid QuerySatelliteDTO satelliteDTO) {
        List<RTelemetryPlanInstruction> dataList = telemetryPlanInstructionService.lambdaQuery()
                .select(RTelemetryPlanInstruction::getId,
                        RTelemetryPlanInstruction::getDescription,
                        RTelemetryPlanInstruction::getContent,
                        RTelemetryPlanInstruction::getSendStatus,
                        RTelemetryPlanInstruction::getSendDesc)
                .eq(RTelemetryPlanInstruction::getSatelliteId, satelliteDTO.getSatelliteId())
                .eq(RTelemetryPlanInstruction::getInstructionSendType, InsSendTypeEnum.UPLOAD_SEND)
                .orderByAsc(RTelemetryPlanInstruction::getSort).list();
        return CommonResponse.success(dataList);
    }


    /**
     * 获取卫星最近的圈次信息。
     * <p>
     * 根据提供的卫星ID，查询并返回该卫星的最近一次已开始的遥测圈次信息。
     * 只返回具有实际开始时间的圈次，按照实际开始时间降序排序，并限制返回最新的一条记录。
     * 如果没有找到相关的遥测圈次信息，返回空值。
     * </p>
     *
     * @param satelliteDTO 包含卫星ID的查询参数对象
     * @return 包含最近一次遥测圈次信息的响应对象，若无相关数据则返回空
     */
    @Operation(summary = "获取卫星最近的圈次信息", description = "根据提供的卫星ID，查询并返回该卫星的最近一次已开始的遥测圈次信息")
    @PostMapping(value = "/getLastTelemetryPlan")
    @SatPermission(satellite = true, apiDesc = "获取卫星最近的圈次信息")
    public CommonResponse<LastTelemetryPlanVO> getLastTelemetryPlan(@RequestBody @Valid QuerySatelliteDTO satelliteDTO) {
        return CommonResponse.success(telemetryPlanService.getLastTelemetryPlan(satelliteDTO));
    }


    /**
     * 添加/编辑圈次指令
     */
    @Operation(summary = "添加/编辑圈次指令", description = "添加或编辑圈次指令")
    @PostMapping("/saveOrUpdatePlanIns")
    @SatPermission(satellite = true, apiDesc = "添加/编辑圈次指令")
    public CommonResponse<?> saveOrUpdatePlanIns(@RequestBody @Valid SaveTelemetryPlanInstructionDto telemetryPlanInstructionDto) {
        Long telemetryPlanId = telemetryPlanInstructionDto.getTelemetryPlanId();
        BTelemetryPlan telemetryPlan = this.telemetryPlanService.getById(telemetryPlanId);
        if (ObjectUtil.isNull(telemetryPlan)) {
            return CommonResponse.error("测控圈次不存在！");
        }

        if (ObjectUtil.isNotNull(telemetryPlan.getActualEndTime())
                || ObjectUtil.isNotNull(telemetryPlan.getActualStartTime())) {
            return CommonResponse.error("指令队列已启动，请前往指令发送界面添加指令！");
        }

        Long planInsId = telemetryPlanInstructionDto.getId();
        /* 是否为创建圈次指令 */
        boolean isCreate = ObjectUtil.isNull(planInsId);

        /* 设置指令操作人 */
        Long userId = SpaceFusionStpUtil.getLoginId();
        RTelemetryPlanInstruction planInstruction = telemetryPlanInstructionDto.tranTelEty();

        if (isCreate) {
            /* 创建圈次指令case */
            // 自动添加指令到末尾
            List<RTelemetryPlanInstruction> planInstructions = this.planInstructionService.lambdaQuery()
                    .select(RTelemetryPlanInstruction::getSort)
                    .eq(RTelemetryPlanInstruction::getTelemetryPlanId, telemetryPlanId)
                    .orderByDesc(RTelemetryPlanInstruction::getSort)
                    .list();
            int lastSort = 0;
            if (CollectionUtil.isNotEmpty(planInstructions)) {
                lastSort = planInstructions.get(0).getSort();
            }
            planInstruction.setSort(++lastSort);
            planInstruction.setInsertUserId(userId);
            planInstruction.setInsertTime(LocalDateTime.now());
            planInstructionService.save(planInstruction);
        } else {
            this.planInstructionService.lambdaUpdate().eq(RTelemetryPlanInstruction::getId, planInstruction.getId())
                    .set(RTelemetryPlanInstruction::getInstructionType, planInstruction.getInstructionType())
                    .set(RTelemetryPlanInstruction::getContent, planInstruction.getContent())
                    .set(RTelemetryPlanInstruction::getInstructionId, planInstruction.getInstructionId())
                    .set(RTelemetryPlanInstruction::getDescription, planInstruction.getDescription())
                    .set(RTelemetryPlanInstruction::getUpdateTime, LocalDateTime.now())
                    .update();
        }
        return CommonResponse.success();
    }

    /**
     * 批量添加/编辑圈次指令
     */
    @Operation(summary = "批量添加圈次指令", description = "批量添加或编辑圈次指令")
    @PostMapping("/batchSavePlanIns")
    @SatPermission(satellite = true, apiDesc = "批量添加圈次指令")
    public CommonResponse<?> batchSavePlanIns(@Valid @RequestBody BatchSaveTelemetryInsDTO savePlanInsDTO) {
        Long telemetryPlanId = savePlanInsDTO.getTelemetryPlanId();
        BTelemetryPlan telemetryPlan = this.telemetryPlanService.getById(telemetryPlanId);
        if (ObjectUtil.isNull(telemetryPlan)) {
            return CommonResponse.error("测控圈次不存在！");
        }
        LocalDateTime actualEndTime = telemetryPlan.getActualEndTime();
        if (ObjectUtil.isNotNull(actualEndTime)) {
            return CommonResponse.error("测控圈次已过境！");
        }
        AtomicBoolean isError = new AtomicBoolean(false);
        savePlanInsDTO.getInstructionList().forEach(item -> {
            if (StrUtil.isEmpty(item.getContent())
                    || StrUtil.isEmpty(item.getDescription())) {
                isError.set(true);
            }
        });
        if (isError.get()) {
            return CommonResponse.error("存在描述或者内容为空的指令，请检查！");
        }
        // 自动添加指令到末尾
        RTelemetryPlanInstruction lastIns = this.planInstructionService.lambdaQuery()
                .select(RTelemetryPlanInstruction::getSort)
                .eq(RTelemetryPlanInstruction::getTelemetryPlanId, telemetryPlanId)
                .orderByDesc(RTelemetryPlanInstruction::getSort)
                .last(SfCoreSystemGlobalConstant.LAST_ONE).one();

        AtomicInteger lastSort = new AtomicInteger(0);
        if (ObjectUtil.isNotEmpty(lastIns)) {
            lastSort.set(lastIns.getSort());
        }
        /* 设置指令操作人 */
        Long userId = SpaceFusionStpUtil.getLoginId();
        List<RTelemetryPlanInstruction> saveInsList = new ArrayList<>();
        savePlanInsDTO.getInstructionList().forEach(planInstruction -> {
            planInstruction.setSatelliteId(telemetryPlan.getSatelliteId());
            planInstruction.setInsertTime(LocalDateTime.now());
            planInstruction.setInsertUserId(userId);
            planInstruction.setTelemetryPlanId(telemetryPlanId);
            planInstruction.setSort(lastSort.incrementAndGet());
            planInstruction.setTaskId(telemetryPlanId);
            saveInsList.add(planInstruction);
        });
        this.planInstructionService.saveBatch(saveInsList);
        List<RTelemetryPlanInstruction> appList = saveInsList.stream().filter(item -> ObjectUtil.isNotNull(item.getApplicationId())).collect(Collectors.toList());
        if (CollectionUtil.isNotEmpty(appList)) {
            Long applicationId = appList.getFirst().getApplicationId();
            planInstructionService.updateApplicationInfo(applicationId, String.format("上注圈次：[%s],计划时间：%s", telemetryPlan.getCode(), LocalDateTimeUtil.formatNormal(telemetryPlan.getScheduledStartTime())));

            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                satInstructionFeignService.sendAcceptResult(applicationId);
            });
        }
        return CommonResponse.success();
    }


    /**
     * @param removeTelemetryInsDto 圈次指令id
     */
    @Operation(summary = "删除圈次指令", description = "删除指定的圈次指令")
    @PostMapping("/removePlanIns")
    @SatPermission(satellite = true, apiDesc = "圈次指令id")
    public CommonResponse<?> removePlanIns(@Valid @RequestBody RemoveTelemetryInsDto removeTelemetryInsDto) {
        RTelemetryPlanInstruction telemetryPlanInstruction =   planInstructionService.getById(removeTelemetryInsDto.getInsId());
        boolean removeSuccess = planInstructionService.lambdaUpdate()
                .eq(RTelemetryPlanInstruction::getId, removeTelemetryInsDto.getInsId())
                .eq(RTelemetryPlanInstruction::getSendStatus, InstructionStatusEnum.HANDLE_WAITING)
                .eq(RTelemetryPlanInstruction::getSatelliteId, removeTelemetryInsDto.getSatelliteId())
                .remove();
        if (!removeSuccess) {
            return CommonResponse.error("圈次指令异常");
        }
        planInstructionService.resetSort(telemetryPlanInstruction.getTelemetryPlanId());
        return CommonResponse.success();
    }


    /**
     * 获取过境圈次统计信息。
     * <p>
     * 根据传入的卫星信息筛选出相关的圈次数据，并根据圈次的实际开始时间、结束时间和接收站等信息，统计各个状态下的圈次数量。
     * 统计结果包括未开始、即将开始、已开始和已结束的圈次数量。
     * </p>
     *
     * @param satelliteListDTO 包含卫星筛选条件的请求参数
     * @return 返回包含圈次统计数据的响应对象
     */
    @Operation(summary = "获取过境圈次统计信息", description = "根据传入的卫星信息筛选出相关的圈次数据，统计各个状态下的圈次数量")
    @PostMapping("/getTelemetryPlanTotal")
    @SatPermission(satellite = true, apiDesc = "获取过境圈次统计信息")
    public CommonResponse<TelemetryTotalVo> getTelemetryPlanTotal(@RequestBody @Valid QuerySatellitesDTO satelliteListDTO) {
        List<TelemetryInfoVo> planList = telemetryPlanService.getScreenPlanList(satelliteListDTO);
        if (CollectionUtil.isEmpty(planList)) {
            return CommonResponse.success(TelemetryTotalVo.builder().build());
        }

        Map<Long, String> satelliteMap = satelliteService.getSatelliteMap();
        Map<Long, String> stationMap = new HashMap<>();

        Set<Long> stationIdSet = planList.stream().map(TelemetryInfoVo::getReceiveStationId).collect(Collectors.toSet());
        if (CollectionUtil.isNotEmpty(stationIdSet)) {
            List<BStation> stationList = stationService.lambdaQuery().in(BStation::getId, stationIdSet).list();
            Map<Long, String> providerMap = providerService.lambdaQuery().in(BProvider::getId, stationList.stream().map(item -> item.getProviderId()).collect(Collectors.toSet())).list().stream().collect(Collectors.toMap(e -> e.getId(), e -> e.getName()));
            stationList.forEach(bStation -> {
                stationMap.put(bStation.getId(), bStation.getName() + "-" + providerMap.getOrDefault(bStation.getProviderId(), "未知"));
            });
        }

        AtomicInteger endCount = new AtomicInteger(0),
                startCount = new AtomicInteger(0),
                soonStartCount = new AtomicInteger(0),
                unStartCount = new AtomicInteger(0);
        int threshold = 10;

        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();

        LocalDateTime now = LocalDateTime.now();
        for (TelemetryInfoVo item : planList) {
            item.setStationInfo(stationMap.getOrDefault(item.getReceiveStationId(), "未知-未知"));
            item.setHasError(redisService.hasKey(String.format(SatRedisGlobalConstant.HASH_SMC_HEALTHMONITOR_TELEMETRY_PLAN_ERROR, item.getId())));
            item.setSatelliteName(satelliteMap.get(item.getSatelliteId()));

            if (ObjectUtil.isNotNull(item.getCaretakerUserId())) {
                item.setCaretakerUser(userBasicInfoVoMap.get(item.getCaretakerUserId()));
            }
            long betweenMinutes = LocalDateTimeUtil.between(now, item.getScheduledStartTime(), ChronoUnit.MINUTES);
            item.setBetweenMinutes(betweenMinutes);
            if (ObjectUtil.isNotNull(item.getActualStartTime())) {
                if (ObjectUtil.isNotNull(item.getActualEndTime())) {
                    item.setBetweenMinutes(LocalDateTimeUtil.between(item.getActualEndTime(), now, ChronoUnit.MINUTES));
                    endCount.getAndIncrement();
                } else {
                    startCount.getAndIncrement();
                    item.setBetweenMinutes(-betweenMinutes);
                }
            } else {
                if (betweenMinutes > 0 && betweenMinutes <= threshold) {
                    soonStartCount.getAndIncrement();
                } else {
                    unStartCount.getAndIncrement();
                }
            }
        }

        planList.sort(Comparator.comparing(TelemetryInfoVo::getActualEndTime, Comparator.nullsLast(LocalDateTime::compareTo))
                .thenComparing(TelemetryInfoVo::getBetweenMinutes));

        return CommonResponse.success(TelemetryTotalVo.builder()
                .planList(planList)
                .unStartCount(unStartCount.getAndIncrement())
                .startCount(startCount.getAndIncrement())
                .soonStartCount(soonStartCount.getAndIncrement())
                .endCount(endCount.getAndIncrement())
                .build());
    }

    /**
     * 获取测控圈次对应的上注指令
     */
    @Operation(summary = "获取测控圈次对应的上注指令", description = "根据测控圈次ID获取对应的上注指令")
    @PostMapping("/getInstructionsByPlanId")
    @SatPermission(satellite = true, apiDesc = "获取测控圈次对应的上注指令")
    public CommonResponse<List<RTelemetryPlanInstruction>> getInstructionsByPlanId(@RequestBody @Valid QueryTelemetryInsDto queryTelemetryInsDto) {
        List<RTelemetryPlanInstruction> list = planInstructionService.lambdaQuery()
                .eq(RTelemetryPlanInstruction::getTelemetryPlanId, queryTelemetryInsDto.getPlanId())
                .eq(RTelemetryPlanInstruction::getSatelliteId, queryTelemetryInsDto.getSatelliteId())
                .orderByAsc(RTelemetryPlanInstruction::getSort).list();
        return CommonResponse.success(list);
    }


    @Operation(summary = "更新测控值班日志", description = "更新指定圈次的值班日志")
    @SatPermission(satellite = true, apiDesc = "更新测控值班日志")
    @PostMapping("/updateDutyLog")
    public CommonResponse<Boolean> updateDutyLog(@RequestBody @Valid UpdateTelemetryDutyLogDto updateTelemetryDutyLogDto) {
        return CommonResponse.success(telemetryPlanService.lambdaUpdate().eq(BTelemetryPlan::getId, updateTelemetryDutyLogDto.getId())
                .eq(BTelemetryPlan::getSatelliteId,updateTelemetryDutyLogDto.getSatelliteId())
                .set(BTelemetryPlan::getDutyLog,updateTelemetryDutyLogDto.getDutyLog())
                .set(BTelemetryPlan::getErrorLog,updateTelemetryDutyLogDto.getErrorLog())
                .update());
    }

}
