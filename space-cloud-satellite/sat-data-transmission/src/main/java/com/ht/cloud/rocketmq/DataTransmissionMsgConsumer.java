package com.ht.cloud.rocketmq;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.controller.DataTransmissionController;
import com.ht.cloud.dataHandler.DataTransmissionHandler;
import com.ht.cloud.dataHandler.datatransmission.RetransmitCenter;
import com.ht.cloud.model.bo.DataTransmissionMessageBO;
import com.ht.cloud.model.dto.TaskDataHandleTypeDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.FilePathTypeEnum;
import com.ht.cloud.model.enums.TaskDataStatusEnum;
import com.ht.cloud.model.enums.TaskDataTypeEnum;
import com.ht.cloud.model.enums.TaskTypeEnum;
import com.ht.cloud.service.*;
import com.ht.cloud.util.ServiceUtil;
import com.ht.cloud.utils.*;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.utils.*;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeOrderlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerOrderly;
import org.apache.rocketmq.common.message.Message;
import org.apache.rocketmq.spring.autoconfigure.RocketMQProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.*;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description: 数传数据接收
 * @author: JiachengLai
 * @create: 2022-05-30
 **/
@Slf4j
@Component
public class DataTransmissionMsgConsumer {

    @Autowired
    private RocketMQProperties properties;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBStationService stationService;

    @Autowired
    private IBTaskDataService taskDataService;

    @Autowired
    private DataTransmissionController dataTransmissionController;

    @Autowired
    private IBDataTransmissionTaskService dataTransmissionTaskService;

    @Autowired
    private IBDataTransmissionFrameConfigService dataTransmissionFrameConfigService;

    /**
     * key-taskId value-BDataTransmission对象
     */
    private static final Map<Long, BDataTransmissionTask> idTaskMap = new ConcurrentHashMap<>();

    /**
     * key-taskId value-数传处理器
     */
    private static final Map<Long, DataTransmissionHandler> idHandlerMap = new ConcurrentHashMap<>();

    /**
     * key-taskId value-数传输出流
     */
    private static final Map<Long, BufferedOutputStream> idOutputStreamMap = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        /* 获取有数传解析配置的卫星id */
        List<Long> configuredSatIds = this.dataTransmissionFrameConfigService
                .lambdaQuery()
                .select(BDataTransmissionFrameConfig::getSatelliteId)
                .list()
                .stream()
                .map(BDataTransmissionFrameConfig::getSatelliteId)
                .collect(Collectors.toList());
        /* 获取已启用的卫星id与已有数传配置的卫星取交集 */
        List<BSatellite> satellites = this.satelliteService
                .lambdaQuery()
                .eq(BSatellite::getStatus, true)
                .list()
                .stream()
                .filter(e -> configuredSatIds.contains(e.getId()))
                .collect(Collectors.toList());
        /* 创建卫星topic订阅 */
        satellites.forEach(satellite -> {
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                try {
                    makeConsumer(satellite);
                } catch (Exception e) {
                    log.error(satellite.getCnName() + "实时数传Consumer创建失败！", e);
                }
            });
        });
    }

    public void makeConsumer(BSatellite satellite) throws Exception {
        log.info("创建实时数传监听 {}", satellite.getCnName());
        DefaultMQPushConsumer consumer = new DefaultMQPushConsumer(SatRocketMQGlobalConstant.CONSUMER_DATA_TRANSMISSION_MSG_GROUP.concat(String.valueOf(satellite.getId())));
        consumer.setNamesrvAddr(properties.getNameServer());
        consumer.setPullBatchSize(1024);
        consumer.setConsumeMessageBatchMaxSize(1);
        consumer.setConsumeThreadMin(1);
        consumer.setConsumeThreadMax(1);
        consumer.subscribe(SatRocketMQGlobalConstant.TOPIC_DATA_TRANSMISSION_MSG.concat(String.valueOf(satellite.getId())), "*");
        consumer.setMessageListener((MessageListenerOrderly) (msgList, context) -> {
            for (Message msg : msgList) {
                /* 消息体为空直接返账 */
                if (ObjectUtil.isNull(msg)) {
                    return ConsumeOrderlyStatus.SUCCESS;
                }
                String data = new String(msg.getBody());
                /* 处理数传消息 */
                List<DataTransmissionMessageBO> messageBOList = JacksonUtil.jsonToList(data, DataTransmissionMessageBO.class);
                for (DataTransmissionMessageBO messageBO : messageBOList) {
                    try {
                        handleMessage(messageBO);
                    } catch (Exception e) {
                        log.error("处理异常", e);
                    }

                }
            }
            return ConsumeOrderlyStatus.SUCCESS;
        });
        consumer.start();
    }

    /**
     * 处理数传消息
     */
    public void handleMessage(DataTransmissionMessageBO messageBO) {
        Long taskId = messageBO.getTaskId();
        /* 如果数传收到第一帧数传帧数据 */
        if (ObjectUtil.isNull(idTaskMap.get(taskId))) {
            this.onReceiveStart(messageBO);
        }

        /* 如果数传接收结束 */
        if (messageBO.isEndNotification()) {
            this.onReceiveEnd(messageBO);
            return;
        }

        /* 正常帧处理 */
        String frame = messageBO.getFrame();
        byte[] bytes = HexUtil.hexToBytes(frame);
        // 记录数传帧
        try {
            idOutputStreamMap.get(taskId).write(bytes);
        } catch (Exception e) {
            BDataTransmissionTask task = idTaskMap.get(taskId);
            BSatellite satellite = task.getSatellite();
            log.error(satellite.getCnName() + "实时数传记录失败！", e);
        }
        // 处理数传帧
        try {
            idHandlerMap.get(taskId).handleFrame(bytes);
        } catch (Exception e) {
            // 为了性能冗余此代码在catch中，正常数据处理不用此操作
            BDataTransmissionTask task = idTaskMap.get(taskId);
            BSatellite satellite = task.getSatellite();
            log.error(satellite.getCnName() + "实时数传解析失败！", e);
        }
    }

    /**
     * 数传数据接收开始触发
     */
    public void onReceiveStart(DataTransmissionMessageBO messageBO) {
        Long taskId = messageBO.getTaskId();
        /* 创建数传id-对象映射 */
        BDataTransmissionTask task = this.dataTransmissionTaskService.getById(taskId);
        Long satelliteId = task.getSatelliteId();
        BSatellite satellite = this.satelliteService.getById(satelliteId);
        task.setSatellite(satellite);
        idTaskMap.put(taskId, task);

        /* 获取地面站bitMark */
        BStation station = this.stationService.getById(task.getStationId());
        String bitMark = "00000000";
        if (ObjectUtil.isNotNull(station)) {
            bitMark = station.getBitMark();
        }

        /* 生成数传文件名 */
        String satelliteEnName = satellite.getEnName();
        String time = DateUtil.format(task.getActualStartTime(), "yyyyMMdd_HHmmss");
        String fileName = String.format("%s_%s_SC_%s_00000", satelliteEnName, bitMark, time);
        String pathPrefix = String.format("%s/%s", satelliteEnName, fileName);
        int dataSize = HWOBSUtil.listByPrefix("data-transmission-raw-data", pathPrefix, 100).size();
        String fileIndex = StrUtil.padPre(String.valueOf((dataSize + 1)), 4, '0');
        fileName = String.format("%s_%s.dat", fileName, fileIndex);

        log.info("实时数传文件{}正在开始进行处理！", fileName);

        /* 创建数传id-处理器映射 */
        // 设置文件产物路径
        String rootPath = ServiceUtil.getRootPath();
        String outputPath = StrUtil.concat(false, rootPath, satelliteEnName, File.separator, fileName.split("\\.")[0], File.separator);
        // 生成处理器
        DataTransmissionHandler handler = new DataTransmissionHandler(satelliteId, taskId, outputPath);
        idHandlerMap.put(taskId, handler);

        /* 创建实时数传记录流 */
        String tempPath = StrUtil.concat(false, rootPath, "temp", File.separator, fileName);
        File tempPathFile = new File(tempPath);
        FileUtil.mkdir(tempPathFile.getParent());
        BufferedOutputStream outputStream = null;
        try {
            outputStream = new BufferedOutputStream(new FileOutputStream(tempPath, true));
        } catch (FileNotFoundException e) {
            log.error(satellite.getCnName() + "实时数传写入流创建失败！", e);
        }
        idOutputStreamMap.put(taskId, outputStream);

        /* 入库数据到BTaskData */
        LocalDateTime now = LocalDateTime.now();
        long taskDataId = IdUtil.getSnowflake(0, 0).nextId();
        BTaskData taskData = new BTaskData();
        taskData.setId(taskDataId);
        taskData.setType(TaskDataTypeEnum.DATA_TRANSMISSION_TASK_FILE);
        taskData.setName(fileName);
        taskData.setSize(0L); // 此时还不知道文件大小，接收完成后更新
        taskData.setPathType(FilePathTypeEnum.OBS);
        taskData.setPathConfig("data-transmission-raw-data");
        taskData.setPath(String.format("%s/%s/%s", "LIVE_DATA", satelliteEnName, fileName));
        taskData.setInsertTime(now);
        taskData.setUpdateTime(now);
        taskData.setTaskType(TaskTypeEnum.DATA_TRANSMISSION_TASK);
        taskData.setTaskId(taskId);
        taskData.setSatelliteId(satelliteId);
        taskData.setIsDeleted(false);
        taskData.setGroupId(IdUtil.getSnowflake(0, 0).nextId());
        List<TaskDataHandleTypeDTO> dbHandleTypes = JacksonUtil.parseObject(satellite.getHandleDataConfig(),
                new TypeReference<List<TaskDataHandleTypeDTO>>() {
                });
        dbHandleTypes.sort(Comparator.comparing(TaskDataHandleTypeDTO::getHandleType));
        dbHandleTypes.remove(new TaskDataHandleTypeDTO(TaskDataTypeEnum.TELEMETRY_FRAME_FILE.getType()));
        taskData.setHandleConfig(JacksonUtil.toJsonString(dbHandleTypes.get(0)));
        this.taskDataService.save(taskData);
        task.setTaskDataList(Collections.singletonList(taskData));
        this.updateDatFileParseFlag(taskId, TaskDataStatusEnum.WAITING, null);
        this.updateDatFileParseFlag(taskId, TaskDataStatusEnum.HANDLING, null);
    }

    /**
     * 数传数据接收结束触发
     */
    public void onReceiveEnd(DataTransmissionMessageBO messageBO) {
        Long taskId = messageBO.getTaskId();
        BDataTransmissionTask task = idTaskMap.get(taskId);
        BSatellite satellite = task.getSatellite();
        BTaskData taskData = task.getTaskDataList().get(0);
        Long taskDataId = taskData.getId();
        String taskDataName = taskData.getName();
        /* 数传解析完成 */
        // 更新数据处理状态
        try {
            idHandlerMap.get(taskId).finish();
            this.updateDatFileParseFlag(taskId, TaskDataStatusEnum.HANDLE_SUCCESS, null);
        } catch (Exception e) {
            this.updateDatFileParseFlag(taskId, TaskDataStatusEnum.HANDLE_FAIL, e.getMessage());
        }

        // 各渠道数据进一步解析
        String rootPath = ServiceUtil.getRootPath();
        String outputPath = StrUtil.concat(false, rootPath, satellite.getEnName(), File.separator, taskDataName.split("\\.")[0]);
        log.info("各渠道数据进一步解析");
        this.dataTransmissionController.autoHandleChannelDat(outputPath, taskDataId);
        log.info("结束信息{}, ID处理器{}", JacksonUtil.toJsonString(messageBO), idHandlerMap.keySet());

        RetransmitCenter retransmitCenter = idHandlerMap.get(taskId).getRetransmitCenter();
        if (ObjectUtil.isNotNull(retransmitCenter)) {
            AtomicInteger atomicInteger = new AtomicInteger(retransmitCenter.getChannelRetransmitCenterMap().size());
            retransmitCenter.getChannelRetransmitCenterMap().forEach((name, buffer) -> {
                log.info("{} ID {}  getHandling==>>> {}", name, buffer.getRetransmitHandler().getRandId(), buffer.getRetransmitHandler().getHandling());
                if (!buffer.getRetransmitHandler().getHandling()) {
                    atomicInteger.decrementAndGet();
                }
            });
            if (atomicInteger.get() < 1) {
                // 解除关联
                idHandlerMap.remove(taskId);
                log.info("解除关联");
            }
        }
        /* 移除taskId相关关联数据 */
        BufferedOutputStream outputStream = idOutputStreamMap.get(taskId);
        if (ObjectUtil.isNotNull(outputStream)) {
            try {
                outputStream.flush();
                outputStream.close();
            } catch (IOException e) {
                log.error(satellite.getCnName() + "实时数传写入流关闭失败！", e);
            }
        }
        idOutputStreamMap.remove(taskId);
        idTaskMap.remove(taskId);

        /* 更新BTaskData文件大小 */
        String tempPath = StrUtil.concat(false, rootPath, "temp", File.separator, taskDataName);
        File tempPathFile = new File(tempPath);
        long tempPathFileSize = tempPathFile.length();
        this.taskDataService.lambdaUpdate()
                .eq(BTaskData::getId, taskDataId)
                .set(BTaskData::getSize, tempPathFileSize)
                .update();

        /* 更新数传任务表文件路径和文件大小 */
        this.dataTransmissionTaskService.lambdaUpdate()
                .eq(BDataTransmissionTask::getId, taskId)
                .set(BDataTransmissionTask::getDatFilePath, taskData.getPath())
                .set(BDataTransmissionTask::getDatFileSize, tempPathFileSize)
                .update();
        log.info("实时数传文件{}处理完毕！", taskData.getName());
        /* 上传数据到OBS，这里会触发到OBS扫描，进行分包 */
        HWOBSUtil.multipartUpload(taskData.getPathConfig(), taskData.getPath(), tempPathFile);
        /* 删除实时数传dat */
        tempPathFile.delete();
    }

    /**
     * 更新数传文件解析状态
     */
    private void updateDatFileParseFlag(Long taskId, TaskDataStatusEnum statusEnum, String description) {
        BDataTransmissionTask task = idTaskMap.get(taskId);
        Long taskDataId = task.getTaskDataList().get(0).getId();
        /* 更新数传任务表中的数据处理状态 */
        this.dataTransmissionTaskService
                .lambdaUpdate()
                .eq(BDataTransmissionTask::getId, taskId)
                .set(BDataTransmissionTask::getDatFileParseFlag, statusEnum.getType())
                .set(BDataTransmissionTask::getUpdateTime, LocalDateTime.now())
                .update();
        /* 更新b_task_data表中的数据状态 */
        if (StrUtil.isEmpty(description)) {
            this.taskDataService.updateTaskDataStatus(taskDataId, null, statusEnum);
        } else {
            this.taskDataService.updateTaskDataStatus(taskDataId, null, statusEnum, description);
        }
    }
}
