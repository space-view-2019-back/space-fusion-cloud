package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.TimeInterval;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.*;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.FilePathTypeEnum;
import com.ht.cloud.model.enums.TaskDataTypeEnum;
import com.ht.cloud.model.enums.TaskTypeEnum;
import com.ht.cloud.service.*;
import com.ht.cloud.utils.SatStpUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.HWOBSUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 任务数据管理（遥测帧，数传产出等）
 */
@Slf4j
@Tag(name = "taskDataController", description = "任务数据管理相关的接口，包括遥测帧、数传产出等数据的查询、处理等功能")
@RestController
@RequestMapping("/taskData")
@SatPermission(satellite = true, apiDesc = "任务数据管理（遥测帧，数传产出等）")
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
    @Operation(summary = "查询任务数据列表（分页）", description = "分页查询任务数据列表，支持遥测帧与数传任务数据关联展示")
    @PostMapping("/listPaging")
    @SatPermission(satellite = true, apiDesc = "查询任务数据列表（分页）")
    public CommonResponse<?> listPaging(@RequestBody @Valid TaskDataQueryDTO queryDTO) {
        Long satelliteId = queryDTO.getSatelliteId();
        TaskDataTypeEnum taskDataType = queryDTO.getTaskDataType();
        Page<BTaskData> page = queryDTO.getPage();
        /* 各步骤耗时统计 */
        final String stepTaskData = "①任务数据分页查询";
        final String stepPlan = "②测控圈次查询";
        final String stepTransTask = "③数传任务查询";
        final String stepStation = "④测控站查询";
        final String stepChildren = "⑤子节点查询";
        final TimeInterval timer = new TimeInterval();
        timer.start();

        /* 数据校验 */
        if (ObjectUtil.isNull(satelliteId)) {
            return CommonResponse.error("传入的卫星id为空！");
        }
        /* 查询任务数据 */
        LambdaQueryWrapper<BTaskData> queryWrapper = Wrappers.lambdaQuery(BTaskData.class);
        queryWrapper.eq(ObjectUtil.isNotNull(satelliteId), BTaskData::getSatelliteId, satelliteId)
                .eq(ObjectUtil.isNotNull(queryDTO.getTaskDataType()), BTaskData::getType, queryDTO.getTaskDataType())
                .in(ObjectUtil.isNull(queryDTO.getTaskDataType()),BTaskData::getType, Arrays.asList(TaskDataTypeEnum.TELEMETRY_FRAME_FILE, TaskDataTypeEnum.DATA_TRANSMISSION_TASK_FILE))
                .eq(ObjectUtil.isNotNull(queryDTO.getTaskDataStatus()), BTaskData::getStatus, queryDTO.getTaskDataStatus())
                .between(BTaskData::getInsertTime, queryDTO.getStartTime(), queryDTO.getEndTime())
        ;

        boolean queryChildren = !ObjectUtil.isNotNull(taskDataType)
                || TaskDataTypeEnum.DATA_TRANSMISSION_TASK_FILE.equals(queryDTO.getTaskDataType());
        queryWrapper.orderByDesc(BTaskData::getInsertTime);

        timer.start(stepTaskData);
        IPage<BTaskData> taskDataIPage = this.taskDataService.listPaging(page, queryWrapper);
        List<BTaskData> taskDataList = taskDataIPage.getRecords();
        log.info("{} 耗时={}ms, 总数={}, 本页={}", stepTaskData, timer.interval(stepTaskData), taskDataIPage.getTotal(), taskDataList.size());

        Set<Long> stationIds = new HashSet<>();

        /* 测控圈次圈次查询 */
        Set<Long> telemetryPlanIds = taskDataList.stream()
                .filter(e -> TaskTypeEnum.TELEMETRY_PLAN.equals(e.getTaskType()))
                .map(BTaskData::getTaskId)
                .collect(Collectors.toSet());
        Map<Long, BTelemetryPlan> idPlanMap = new HashMap<>();
        if (CollectionUtil.isNotEmpty(telemetryPlanIds)) {
            timer.start(stepPlan);
            idPlanMap = telemetryPlanService.lambdaQuery()
                    .in(BTelemetryPlan::getId, telemetryPlanIds)
                    .list()
                    .stream()
                    .collect(Collectors.toMap(BTelemetryPlan::getId, e -> e));
            log.info("{} 耗时={}ms", stepPlan, timer.interval(stepPlan));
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
            timer.start(stepTransTask);
            idTaskMap = dataTransmissionTaskService.lambdaQuery()
                    .in(BDataTransmissionTask::getId, dataTransmissionTaskIds)
                    .list()
                    .stream()
                    .collect(Collectors.toMap(BDataTransmissionTask::getId, e -> e));
            log.info("{} 耗时={}ms", stepTransTask, timer.interval(stepTransTask));
            stationIds.addAll(idTaskMap.values().stream().map(BDataTransmissionTask::getStationId).collect(Collectors.toSet()));
        }

        Map<Long, BStation> idStaionMap = new HashMap<>();
        if (CollectionUtil.isNotEmpty(stationIds)) {
            timer.start(stepStation);
            idStaionMap = stationService.lambdaQuery().in(BStation::getId, stationIds).list().stream()
                    .collect(Collectors.toMap(BStation::getId, e -> e));
            log.info("{} 耗时={}ms", stepStation, timer.interval(stepStation));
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
                timer.start(stepChildren);
                List<BTaskData> qeuryList = taskDataService.lambdaQuery().in(BTaskData::getParentId, parentIds)
                        .orderByDesc(BTaskData::getInsertTime).list();
                log.info("{} 耗时={}ms", stepChildren, timer.interval(stepChildren));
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
        log.info("[listPaging] 总耗时={}, 返回记录数={}", timer.intervalPretty(), taskDataList.size());
        return CommonResponse.success(taskDataIPage);
    }

    /**
     * 处理任务数据
     */
    /**
     * 处理任务数据
     */
    @Operation(summary = "处理任务数据", description = "校验并处理任务数据，支持不同类型与虚拟通道配置")
    @PostMapping("/handleTaskData")
    @SatPermission(satellite = true, apiDesc = "处理任务数据")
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
    @Operation(summary = "获取卫星文件处理类型", description = "获取指定卫星的文件处理类型配置")
    @PostMapping("/getHandleConfig")
    @SatPermission(satellite = true, apiDesc = "获取卫星文件处理类型")
    public CommonResponse<?> getHandleConfig(@Valid @RequestBody QuerySatelliteDTO satelliteDTO) {
        BSatellite sat = satelliteService.lambdaQuery().select(BSatellite::getHandleDataConfig).eq(BSatellite::getId, satelliteDTO.getSatelliteId()).one();
        return CommonResponse.success(sat.getHandleDataConfig());
    }



    /**
     * 获取任务文件类型接口
     */
    @Operation(summary = "获取任务文件类型接口", description = "获取任务文件类型下拉选项列表")
    @PostMapping("/getTaskDataType")
    @SatPermission(satellite = true, apiDesc = "获取任务文件类型接口")
    public CommonResponse<?> getTaskDataType() {
        List<VueSelectVO> ret = new ArrayList<>();
        for (TaskDataTypeEnum temp : TaskDataTypeEnum.values()) {
            ret.add(new VueSelectVO(temp.getDesc(), temp.getType().toString()));
        }
        return CommonResponse.success(ret);
    }


    /**
     * 下载任务数据文件（仅支持OBS存储类型的任务数据）
     *
     * @param downloadDTO 任务数据下载DTO
     * @param response    HTTP响应对象
     * @return 返回下载结果
     */
    @Operation(summary = "下载任务数据文件", description = "根据任务数据ID从OBS下载对应的数据文件到前端")
    @PostMapping("/fileDownload")
    @SatPermission(satellite = true, apiDesc = "下载任务数据文件")
    public CommonResponse<?> fileDownload(@RequestBody @Valid TaskDataDownloadDTO downloadDTO, HttpServletResponse response) {
        Long dataId = downloadDTO.getDataId();
        /* 校验数据ID */
        if (ObjectUtil.isNull(dataId)) {
            return CommonResponse.error("传入的任务数据ID为空！");
        }
        /* 根据ID查询任务数据 */
        BTaskData taskData = taskDataService.getById(dataId);
        if (ObjectUtil.isNull(taskData)) {
            return CommonResponse.error("任务数据不存在或已删除！");
        }
        /* 仅支持下载OBS存储类型的数据文件 */
        if (ObjectUtil.isNull(taskData.getPathType()) || !FilePathTypeEnum.OBS.equals(taskData.getPathType())) {
            return CommonResponse.error("仅支持下载OBS存储的任务数据文件！");
        }
        String bucketName = taskData.getPathConfig();
        String objectKey = taskData.getPath();
        if (StrUtil.isBlank(bucketName) || StrUtil.isBlank(objectKey)) {
            return CommonResponse.error("文件的存储路径信息缺失，无法下载！");
        }
        /* 判断OBS对象是否存在 */
        if (!HWOBSUtil.hasObjectMetadata(bucketName, objectKey)) {
            return CommonResponse.error("OBS上不存在该文件，可能已过期或已被清理！");
        }
        /* 下载文件名：优先使用数据库中的文件名称 */
        String fileName = StrUtil.isBlank(taskData.getName())
                ? objectKey.substring(objectKey.lastIndexOf('/') + 1)
                : taskData.getName();
        try {
            outFile(response, fileName, bucketName, objectKey);
        } catch (IOException e) {
            log.error("任务数据文件下载失败！dataId:[{}], bucket:[{}], objectKey:[{}]", dataId, bucketName, objectKey, e);
        }
        return CommonResponse.success();
    }

    /**
     * 输出OBS对象内容到响应流（流式直传，不落盘）
     *
     * @param response   HTTP响应对象
     * @param fileName   下载文件名称
     * @param bucketName OBS bucket名称
     * @param objectKey  OBS对象路径
     * @throws IOException IO异常
     */
    private void outFile(HttpServletResponse response, String fileName, String bucketName, String objectKey) throws IOException {
        String encodedName = URLEncoder.encode(fileName, "UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename=" + encodedName);
        response.setHeader("File-Name", encodedName);
        response.setHeader("Access-Control-Expose-Headers", "Content-Disposition,File-Name");
        ServletOutputStream outputStream = response.getOutputStream();
        try {
            if (!HWOBSUtil.downloadToOutputStream(bucketName, objectKey, outputStream)) {
                throw new IOException("从OBS流式下载对象失败");
            }
        } finally {
            outputStream.close();
        }
    }
}
