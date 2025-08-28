package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.TaskDataHandleDTO;
import com.ht.cloud.model.dto.TaskDataHandleTypeDTO;
import com.ht.cloud.model.dto.TaskDataQueryDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.TaskDataTypeEnum;
import com.ht.cloud.model.enums.TaskTypeEnum;
import com.ht.cloud.service.*;
import com.ht.cloud.utils.SatStpUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.ArrayUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2022-03-16
 **/
@Slf4j
@RestController
@RequestMapping("/taskData")
@SatPermission(apiDesc = "任务数据管理（遥测帧，数传产出等）")
public class TaskDataController {

    @Autowired
    private IBTaskDataService taskDataService;
    @Autowired
    private IBSatelliteService satelliteService;
    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    @Autowired
    private IBDataTransmissionTaskService dataTransmissionTaskService;
    @Autowired
    private IBStationService stationService;


    /**
     * 查询任务数据列表（分页）
     */
    @PostMapping("/listPaging")
    @SatPermission(apiDesc = "查询任务数据列表（分页）")
    public CommonResponse<?> listPaging(@RequestBody @Valid TaskDataQueryDTO queryDTO) {
        Long satelliteId = queryDTO.getSatelliteId();
        TaskDataTypeEnum taskDataType = queryDTO.getTaskDataType();
        LocalDateTime[] timeRange = queryDTO.getTimeRange();
        Page<BTaskData> page = queryDTO.getPage();

        /* 数据校验 */
        if (ObjectUtil.isNull(satelliteId)) {
            return CommonResponse.error("传入的卫星id为空！");
        }
        /* 查询任务数据 */
        LambdaQueryWrapper<BTaskData> queryWrapper = Wrappers.lambdaQuery(BTaskData.class);
        queryWrapper.eq(ObjectUtil.isNotNull(satelliteId), BTaskData::getSatelliteId, satelliteId)
                .eq(ObjectUtil.isNotNull(queryDTO.getTaskDataStatus()), BTaskData::getStatus, queryDTO.getTaskDataStatus())
                .orderByDesc(BTaskData::getInsertTime);

        boolean queryChildren = false;
        if (ObjectUtil.isNotNull(taskDataType)) {
            queryWrapper.eq(BTaskData::getType, taskDataType);
            if (TaskDataTypeEnum.TELEMETRY_FRAME_FILE.equals(queryDTO.getTaskDataType()) || TaskDataTypeEnum.DATA_TRANSMISSION_TASK_FILE.equals(queryDTO.getTaskDataType())) {
                queryWrapper.isNull(BTaskData::getParentId);
                queryChildren = true;
            }
        } else {
            queryChildren = true;
            queryWrapper.in(BTaskData::getType, Arrays.asList(TaskDataTypeEnum.TELEMETRY_FRAME_FILE, TaskDataTypeEnum.DATA_TRANSMISSION_TASK_FILE));
        }
        if (ArrayUtil.isNotEmpty(timeRange)) {
            queryWrapper.between(BTaskData::getInsertTime, timeRange[0], timeRange[1]);
        }

        IPage<BTaskData> taskDataIPage = this.taskDataService.listPaging(page, queryWrapper);
        List<BTaskData> taskDataList = taskDataIPage.getRecords();

        Set<Long> stationIds = new HashSet<>();

        /* 测控圈次圈次查询 */
        Set<Long> telemetryPlanIds = taskDataList.stream()
                .filter(e -> TaskTypeEnum.TELEMETRY_PLAN.equals(e.getTaskType()))
                .map(BTaskData::getTaskId)
                .collect(Collectors.toSet());
        Map<Long, BTelemetryPlan> idPlanMap = new HashMap<>();
        if (CollectionUtil.isNotEmpty(telemetryPlanIds)) {
            idPlanMap = telemetryPlanService.lambdaQuery()
                    .in(BTelemetryPlan::getId, telemetryPlanIds)
                    .list()
                    .stream()
                    .collect(Collectors.toMap(BTelemetryPlan::getId, e -> e));
            stationIds.addAll(idPlanMap.values().stream().map(BTelemetryPlan::getSendStationId).collect(Collectors.toSet()));
            stationIds.addAll(idPlanMap.values().stream().map(BTelemetryPlan::getReceiveStationId).collect(Collectors.toSet()));
        }

        /* 数传圈次圈次查询 */
        Set<Long> dataTransmissionTaskIds = taskDataList.stream()
                .filter(e -> TaskTypeEnum.DATA_TRANSMISSION_TASK.equals(e.getTaskType()))
                .map(BTaskData::getTaskId)
                .collect(Collectors.toSet());
        Map<Long, BDataTransmissionTask> idTaskMap = new HashMap<>();
        if (CollectionUtil.isNotEmpty(dataTransmissionTaskIds)) {
            idTaskMap = dataTransmissionTaskService.lambdaQuery()
                    .in(BDataTransmissionTask::getId, dataTransmissionTaskIds)
                    .list()
                    .stream()
                    .collect(Collectors.toMap(BDataTransmissionTask::getId, e -> e));
            stationIds.addAll(idTaskMap.values().stream().map(BDataTransmissionTask::getStationId).collect(Collectors.toSet()));
        }

        Map<Long, BStation> idStaionMap = new HashMap<>();
        if (CollectionUtil.isNotEmpty(stationIds)) {
            idStaionMap = stationService.lambdaQuery().in(BStation::getId, stationIds).list().stream()
                    .collect(Collectors.toMap(BStation::getId, e -> e));
        }

        /* 任务与任务数据关联 */
        for (BTaskData data : taskDataList) {
            TaskTypeEnum taskType = data.getTaskType();
            Long taskId = data.getTaskId();
            if (taskType.equals(TaskTypeEnum.TELEMETRY_PLAN)) {
                BTelemetryPlan planData = idPlanMap.get(taskId);
                if (ObjectUtil.isNotEmpty(planData)) {
                    planData.setSendStation(idStaionMap.get(planData.getSendStationId()));
                    planData.setReceiveStation(idStaionMap.get(planData.getReceiveStationId()));
                    data.setTelemetryPlan(planData);
                }
            } else if (taskType.equals(TaskTypeEnum.DATA_TRANSMISSION_TASK)) {
                BDataTransmissionTask dataTrasn = idTaskMap.get(taskId);
                if (ObjectUtil.isNotEmpty(dataTrasn)) {
                    dataTrasn.setStation(idStaionMap.get(dataTrasn.getStationId()));
                    data.setDataTransmissionTask(idTaskMap.get(taskId));
                }
            }
        }

        if (queryChildren) {
            /* 子节点*/
            Set<Long> parentIds =
                    taskDataList.stream().filter(e -> TaskTypeEnum.DATA_TRANSMISSION_TASK.equals(e.getTaskType()))
                            .map(BTaskData::getId).collect(Collectors.toSet());
            if (CollectionUtil.isNotEmpty(parentIds)) {
                List<BTaskData> qeuryList = taskDataService.lambdaQuery().in(BTaskData::getParentId, parentIds)
                        .orderByDesc(BTaskData::getInsertTime).list();
                if (CollectionUtil.isNotEmpty(qeuryList)) {
                    Map<Long, List<BTaskData>> childrenTaskMap = qeuryList.stream()
                            .collect(Collectors.groupingBy(BTaskData::getParentId));
                    for (BTaskData data : taskDataList) {
                        List<BTaskData> childrenList = childrenTaskMap.get(data.getId());
                        if (CollectionUtil.isNotEmpty(childrenList)) {
                            data.setChildrenData(childrenList);
                        }
                    }
                    taskDataList.addAll(qeuryList);
                }
            }
        }
        taskDataIPage.setRecords(taskDataList);
        return CommonResponse.success(taskDataIPage);
    }

    /**
     * 处理任务数据
     */
    @PostMapping("/handleTaskData")
    @SatPermission(apiDesc = "查询任务数据列表（分页）")
    public CommonResponse<?> handleTaskData(@Validated @RequestBody TaskDataHandleTypeDTO handleInfo) {
        List<Object> parentSelect = handleInfo.getSelected();
        if (ObjectUtil.isEmpty(parentSelect)) {
            return CommonResponse.error("请选择参数ID");
        }
        TaskDataTypeEnum parentEnum = TaskDataTypeEnum.getEnumByType(handleInfo.getHandleType());
        if (ObjectUtil.isEmpty(parentEnum)) {
            return CommonResponse.error("请选择操作类型");
        }
        BTaskData taskData = taskDataService.getById(Long.valueOf(parentSelect.get(0).toString()));
        if (ObjectUtil.isEmpty(taskData)) {
            return CommonResponse.error("参数ID错误");
        }
        // 不是数传类型的源数据，操作类型必须和文件类型一致
        if (!TaskDataTypeEnum.DATA_TRANSMISSION_TASK_FILE.equals(taskData.getType())
                && !taskData.getType().equals(parentEnum)) {
            return CommonResponse.error("当前文件只支持@" + taskData.getType().getDesc());
        }
        BSatellite satellite = satelliteService.lambdaQuery().select(BSatellite::getHandleDataConfig).eq(BSatellite::getId, taskData.getSatelliteId()).one();
        List<TaskDataHandleTypeDTO> dbHandleTypes = JacksonUtil.jsonToList(satellite.getHandleDataConfig(), TaskDataHandleTypeDTO.class);
        TaskDataHandleTypeDTO dbHandleInfo = null;
        for (TaskDataHandleTypeDTO dbHandleType : dbHandleTypes) {
            if (dbHandleType.equals(new TaskDataHandleTypeDTO(handleInfo.getHandleType()))) {
                dbHandleInfo = dbHandleType;
                break;
            }
        }
        if (ObjectUtil.isEmpty(dbHandleInfo)) {
            return CommonResponse.error("该星不支持@ " + handleInfo.getHandleType());
        }
        // 主配置，含有虚拟通道
        if (StrUtil.isNotBlank(dbHandleInfo.getChannel())
                && !dbHandleInfo.getChannel().equals(handleInfo.getChannel())) {
            return CommonResponse.error("类型【" + parentEnum.getDesc() + "】不支持虚拟通道 " + handleInfo.getChannel());
        }
        // 子类型校验
        List<TaskDataHandleTypeDTO> dbOptions = dbHandleInfo.getOptions();
        if (CollectionUtil.isNotEmpty(dbOptions)) {
            List<TaskDataHandleTypeDTO> options = handleInfo.getOptions();
            // 双向遍历，
            // 1.多参情况
            for (TaskDataHandleTypeDTO subHandel : options) {
                if (!dbOptions.contains(subHandel)) {
                    return CommonResponse.error("类型【" + parentEnum.getDesc() + "】不支持选项@" + subHandel.getHandleType());
                }
            }
            // 2.少参情况
            for (TaskDataHandleTypeDTO subHandel : dbOptions) {
                if (!options.contains(subHandel)) {
                    return CommonResponse.error("类型【" + parentEnum.getDesc() + "】缺失选项@" + subHandel.getHandleType());
                }
            }
            // 图像处理..虚拟通道校验
            if (TaskDataTypeEnum.IMAGING_TASK_FILE.getType().equals(handleInfo.getHandleType())) {
                List<String> channels = handleInfo.getOptions().get(0).getSelected().stream().map(item -> item.toString()).collect(Collectors.toList());
                List<String> dbChannels = dbHandleInfo.getOptions().get(0).getOptions().stream().map(item -> item.getValue()).collect(Collectors.toList());
                if (!dbChannels.containsAll(channels)) {
                    return CommonResponse.error("类型【" + parentEnum.getDesc() + "】存在不支持的虚拟通道");
                }
            }
        } else {
            handleInfo.setOptions(null);
        }
        return taskDataService.handleTaskData(taskData,
                new TaskDataHandleDTO(SatStpUtil.getLoginId(), IdUtil.getSnowflakeNextId(),
                        taskData.getId(), taskData.getSatelliteId(), Arrays.asList(handleInfo)),
                parentEnum);
    }

    /**
     * 获取卫星文件处理类型
     */
    @PostMapping("/getHandleConfig")
    @SatPermission(apiDesc = "获取卫星文件处理类型")
    public CommonResponse<?> getHandleConfig(@Valid @RequestBody QuerySatelliteDTO satelliteDTO) {
        BSatellite sat = satelliteService.lambdaQuery().select(BSatellite::getHandleDataConfig).eq(BSatellite::getId, satelliteDTO.getSatelliteId()).one();
        return CommonResponse.success(sat.getHandleDataConfig());
    }


    // @PostMapping("/getHistoryLog")
    // @SaCheckPermission(value = "dataManagement:display")
    // @SatPermission(apiDesc = "获取文件处理日志")
    // public CommonResponse<?> getHistoryLog(@RequestParam Long id) {
    //     BTaskData taskData = taskDataService.getById(id);
    //     if (ObjectUtil.isNotEmpty(taskData)) {
    //         Set<Long> queryIds = new HashSet<>();
    //         queryIds = taskDataService.lambdaQuery()
    //                 .eq(ObjectUtil.isNotEmpty(taskData.getParentId()), BTaskData::getId, taskData.getId())
    //                 .eq(ObjectUtil.isEmpty(taskData.getParentId()), BTaskData::getParentId, taskData.getId()).list()
    //                 .stream().map(item -> item.getId()).collect(Collectors.toSet());
    //         queryIds.add(id);
    //         ServiceLogTypeEnum typeEnum = ServiceLogTypeEnum.DATA_TRANSMISSION_PARSE;
    //         List<SServiceLog> serviceLogs = serviceLogService.lambdaQuery()
    //                 .eq(SServiceLog::getService, typeEnum.getService()).eq(SServiceLog::getType, typeEnum.getType())
    //                 .in(SServiceLog::getTypeInfo, queryIds).orderByDesc(SServiceLog::getInsertTime).list();
    //         if (CollectionUtil.isNotEmpty(serviceLogs)) {
    //             List<TaskDataLogVO> taskDataList = new ArrayList<>();
    //             final Map<Long, SUser> userGroupList = new HashMap<>();
    //             Set<Long> userIds = serviceLogs.stream().filter(item -> null != item.getOperateUserId()).map(SServiceLog::getOperateUserId).collect(Collectors.toSet());
    //             if (CollectionUtil.isNotEmpty(userIds)) {
    //                 userGroupList.putAll(userService.lambdaQuery().in(SUser::getId, userIds).list().stream().collect(Collectors.toMap(SUser::getId, item -> item)));
    //             }
    //             serviceLogs.forEach(item -> {
    //                 TaskDataLogVO logVo = JacksonUtil.parseObject(item.getContent(), TaskDataLogVO.class);
    //                 if (TaskDataTypeEnum.DATA_TRANSMISSION_TASK_FILE.equals(logVo.getType())) {
    //                     logVo.setFileName(TaskDataTypeEnum.DATA_TRANSMISSION_TASK_FILE.getDesc());
    //                 } else {
    //                     logVo.setFileName(logVo.getName().substring(0, logVo.getName().length() - 4));
    //                 }
    //                 logVo.setKey(logVo.getGroupId() + logVo.getFileName() + logVo.getStatus().getDesc());
    //                 taskDataList.add(logVo);
    //                 SUser operUser = userGroupList.get(item.getOperateUserId());
    //                 if (ObjectUtil.isNotEmpty(operUser)) {
    //                     logVo.setOperateUser(operUser.getNickname());
    //                 }
    //             });
    //             Map<String, TaskDataLogVO> taskKeyMap = taskDataList.stream().collect(Collectors.toMap(TaskDataLogVO::getKey, item -> item, (k1, k2) -> k1));
    //             Map<Long, List<TaskDataLogVO>> taskDataGroupList = taskDataList.stream().sorted(Comparator.comparing(TaskDataLogVO::getUpdateTime))
    //                     .collect(Collectors.groupingBy(TaskDataLogVO::getGroupId));
    //             TaskDataStatusEnum[] logEnums = {TaskDataStatusEnum.WAITING, TaskDataStatusEnum.HANDLING, TaskDataStatusEnum.HANDLE_SUCCESS};
    //             List<TaskDataMainVO> retDataList = new ArrayList<>();
    //             taskDataGroupList.values().stream().forEach(item -> {
    //                 if (CollectionUtil.isNotEmpty(item)) {
    //                     TaskDataLogVO curData = item.get(0);
    //                     TaskDataMainVO mainVo = new TaskDataMainVO(curData.getHandleConfig(), curData.getOperateUser());
    //                     List<String> fileNames = taskDataGroupList.get(curData.getGroupId()).stream().map(TaskDataLogVO::getFileName).distinct().collect(Collectors.toList());
    //                     List<TaskDataDtlVO> retDtls = new ArrayList<>();
    //                     fileNames.stream().forEach(fileItem -> {
    //                         for (TaskDataStatusEnum curEnum : logEnums) {
    //                             TaskDataDtlVO dtlVo = new TaskDataDtlVO(fileItem + "" + curEnum.getDesc(), TaskDataStatusEnum.WAITING.getStepType());
    //                             TaskDataLogVO taskLog = taskKeyMap.get(curData.getGroupId() + dtlVo.getTitle());
    //                             if (ObjectUtil.isNotEmpty(taskLog)) {
    //                                 if (!taskLog.getStatusDesc().equals(taskLog.getStatus().getDesc())) {
    //                                     dtlVo.setDescription(taskLog.getStatusDesc());
    //                                 }
    //                                 dtlVo.setUpdateTime(taskLog.getUpdateTime());
    //                                 mainVo.setUpdateTime(dtlVo.getUpdateTime());
    //                                 if (TaskDataStatusEnum.WAITING.equals(taskLog.getStatus())) {
    //                                     dtlVo.setStatus(TaskDataStatusEnum.HANDLING.getStepType());
    //                                 } else {
    //                                     dtlVo.setStatus(taskLog.getStatus().getStepType());
    //                                 }
    //                             }
    //                             retDtls.add(dtlVo);
    //                         }
    //                     });
    //                     mainVo.setChildrenData(retDtls);
    //                     retDataList.add(mainVo);
    //                 }
    //             });
    //             retDataList.sort((a, b) -> a.getUpdateTime().compareTo(b.getUpdateTime()));
    //             return CommonResponse.success(retDataList);
    //         }
    //         return CommonResponse.success();
    //     }
    //     return CommonResponse.success();
    // }

    /**
     * 获取任务文件类型接口
     */
    @PostMapping("/getTaskDataType")
    @SatPermission(apiDesc = "获取任务文件类型接口", satellite = false)
    public CommonResponse<?> getTaskDataType() {
        List<VueSelectVO> ret = new ArrayList<>();
        for (TaskDataTypeEnum temp : TaskDataTypeEnum.values()) {
            ret.add(new VueSelectVO(temp.getDesc(), temp.getType().toString()));
        }
        return CommonResponse.success(ret);
    }
}
