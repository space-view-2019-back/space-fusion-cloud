package com.ht.cloud.service.impl;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BTaskDataMapper;
import com.ht.cloud.model.bo.FramePlaybackConfig;
import com.ht.cloud.model.dto.TaskDataHandleDTO;
import com.ht.cloud.model.dto.TaskDataHandleTypeDTO;
import com.ht.cloud.model.entity.BTaskData;
import com.ht.cloud.model.enums.TaskDataStatusEnum;
import com.ht.cloud.model.enums.TaskDataSubTypeEnum;
import com.ht.cloud.model.enums.TaskDataTypeEnum;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import com.ht.cloud.service.IBTaskDataService;
import com.ht.cloud.service.feign.SatDataTransFeignService;
import com.ht.cloud.service.feign.SatTelemetryProcessingFeignService;
import com.ht.cloud.utils.CommonUtil;
import com.sf.mq.service.IRocketMQService;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.DateUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2022-03-22
 */
@Slf4j
@Service
public class BTaskDataServiceImpl extends ServiceImpl<BTaskDataMapper, BTaskData> implements IBTaskDataService {

    @Autowired
    private SatDataTransFeignService dataTransFeignService;

    @Autowired
    private SatTelemetryProcessingFeignService satTelemetryProcessingFeignService;

    @Autowired
    private BTaskDataMapper taskDataMapper;

    @Autowired
    public IRocketMQService rocketMQService;

    @Override
    public IPage<BTaskData> listPaging(Page<BTaskData> page, LambdaQueryWrapper<BTaskData> wrapper) {
        return this.taskDataMapper.listPaging(page, wrapper);
    }

    @Override
    public CommonResponse<?> handleTaskData(BTaskData taskData, TaskDataHandleDTO handleInfo, TaskDataTypeEnum parentEnum) {
        switch (parentEnum) {
            case TELEMETRY_FRAME_FILE:
            case CAN_TELEMETRY_FRAME_FILE:
                return handleTelemetryFile(taskData, handleInfo);
            default:
                lambdaUpdate().set(BTaskData::getGroupId, handleInfo.getGroupId()).eq(BTaskData::getId, taskData.getId()).update();
                updateTaskDataStatus(taskData.getId(), handleInfo.getInsertUserId(), TaskDataStatusEnum.WAITING);
                return dataTransFeignService.manualHandle(handleInfo);
        }
    }

    public void updateTaskDataStatus(Long id, Long userId, TaskDataStatusEnum statusEnum, String desc) {
        lambdaUpdate().set(BTaskData::getUpdateTime, LocalDateTime.now())
                .set(BTaskData::getStatus, statusEnum)
                .set(BTaskData::getStatusDesc, desc)
                .eq(BTaskData::getId, id)
                .update();
        sendOrderlyLog(id, userId);
    }

    public void updateTaskDataStatus(Long id, Long userId, TaskDataStatusEnum statusEnum) {
        updateTaskDataStatus(id, userId, statusEnum, statusEnum.getDesc());
    }

    private void sendOrderlyLog(Long id, Long userId) {
        BTaskData data = getById(id);
        if (ObjectUtil.isNotEmpty(data)) {
            // SServiceLog log = ServiceLogUtil.getLogInfo(ServiceLogTypeEnum.DATA_TRANSMISSION_PARSE, data, id, data.getSatelliteId());
            // if (ObjectUtil.isNotNull(userId)) {
            //     log.setOperateUserId(userId);
            // }
            // rocketMQService.asyncSendOrderly(RocketMQGlobalConstant.TOPIC_SERVICE_LOG_MSG, log);
        }
    }

    private CommonResponse<?> handleTelemetryFile(BTaskData taskData, TaskDataHandleDTO handleInfo) {
        LocalDateTime frameInsertTime = taskDataMapper.getFrameInsertTime(taskData.getTaskType().getType(), taskData.getTaskId());
        List<TaskDataHandleTypeDTO> options = handleInfo.getHandleDetail().get(0).getOptions();
        if (ObjectUtil.isNull(frameInsertTime)) {
            frameInsertTime = LocalDateTimeUtil.parse((CommonUtil.getOptionVal(options, TaskDataSubTypeEnum.TELEMETRY_INSERT_TIME)), "yyyy-MM-dd HH:mm:ss");
        }
        TelemetryParseConfig parseConfig = TelemetryParseConfig.builder()
                .telemetryPlanId(taskData.getTaskId())
                .frameInsertTime(DateUtil.toTimestamp(frameInsertTime))
                .skipDelayedPackage(false)
                .parseParam(true)
                .parseCustomizedParam(true)
                .canFlag(TaskDataTypeEnum.CAN_TELEMETRY_FRAME_FILE.equals(taskData.getType()))
                .sendToHealthCheckQueue(Boolean.valueOf(CommonUtil.getOptionVal(options, TaskDataSubTypeEnum.TELEMETRY_HEALTH_CHECK)))
                .pushByWebsocket(Boolean.valueOf(CommonUtil.getOptionVal(options, TaskDataSubTypeEnum.TELEMETRY_PUSH_WEBSOCKET)))
                .dataTypeEnum(TelemetryParseConfig.DataTypeEnum.PLAYBACK)
                .build();

        // 区分文件来源进行按需回放
        switch (taskData.getPathType()) {
            case OBS -> {
                VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                    FramePlaybackConfig config = FramePlaybackConfig.makeOBSDatConfig(taskData.getSatelliteId(),
                            taskData.getPathConfig(), taskData.getPath(),
                            Integer.valueOf(CommonUtil.getOptionVal(options, TaskDataSubTypeEnum.TELEMETRY_BACK_INTERVAL)),
                            parseConfig);
                    satTelemetryProcessingFeignService.playBackObsDat(config);
                });
            }
            case LOCAL_ABSOLUTE -> {
                VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                    FramePlaybackConfig config = FramePlaybackConfig.makeDatConfig(taskData.getSatelliteId(),
                            taskData.getPath(), Boolean.FALSE,
                            Integer.valueOf(CommonUtil.getOptionVal(options, TaskDataSubTypeEnum.TELEMETRY_BACK_INTERVAL)),
                            parseConfig);
                    satTelemetryProcessingFeignService.playBackByDat(config);
                });
            }
            default -> {
                return CommonResponse.error("暂不支持的文件存储类型## " + taskData.getPathType().getDesc());
            }
        }


        lambdaUpdate().set(BTaskData::getUpdateTime, LocalDateTime.now())
                .set(BTaskData::getStatus, TaskDataStatusEnum.HANDLE_SUCCESS)
                .set(BTaskData::getStatusDesc, TaskDataStatusEnum.HANDLE_SUCCESS.getDesc())
                .eq(BTaskData::getId, taskData.getId())
                .update();
        sendOrderlyLog(taskData.getId(), handleInfo.getInsertUserId());
        return CommonResponse.success();
    }

}
