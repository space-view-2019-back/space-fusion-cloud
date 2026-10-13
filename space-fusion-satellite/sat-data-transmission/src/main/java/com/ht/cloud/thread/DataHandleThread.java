package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.TimeInterval;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.CharsetUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.pinyin.PinyinUtil;
import cn.hutool.extra.ssh.Sftp;
import com.fasterxml.jackson.core.type.TypeReference;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.dataHandler.process.DFHY01Process;
import com.ht.cloud.model.bo.DataTransFileInfo;
import com.ht.cloud.model.bo.FramePlaybackConfig;
import com.ht.cloud.model.dto.TaskDataHandleDTO;
import com.ht.cloud.model.dto.TaskDataHandleTypeDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.*;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import com.ht.cloud.service.IBPackageService;
import com.ht.cloud.util.ServiceUtil;
import com.ht.cloud.utils.ByteUtil;
import com.ht.cloud.utils.CommonUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.*;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

@Slf4j
@NoArgsConstructor
public class DataHandleThread extends Thread {

    private DataHandleInfo handleInfo;

    private String threadId;

    private List<TaskDataHandleTypeDTO> handleInfos;

    public DataHandleThread(DataHandleInfo handleInfo) {
        super();
        this.handleInfo = handleInfo;
        this.threadId = handleInfo.getTaskData().getId().toString();
        this.handleInfos = handleInfo.getHandleConfig().getHandleDetail();
        String handleJson = JacksonUtil.toJsonString(handleInfo);
        log.info("@@{}添加至队列，等待分包，待处理", JacksonUtil.toJsonString(handleInfo));
        ServiceUtil.serviceUtil.redisService.hSet(SatRedisGlobalConstant.HASH_SMC_DATATRANSMISSION_QUEUE, threadId, handleJson);
    }

    @Override
    public void run() {
        try {
            startHandle();
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
        endHandle();
    }

    private void startHandle() {
        log.info("Thread{}开始处理", threadId);
//        ServiceUtil.serviceUtil.taskDataService.lambdaUpdate().set(BTaskData::getHandleConfig, JacksonUtil.toJsonString(handleInfo.getHandleConfig().getHandleDetail().get(0))).eq(BTaskData::getId, handleInfo.getHandleConfig().getDataId()).update();
//        BSatellite satellite = ServiceUtil.serviceUtil.satelliteService.getById(handleInfo.getTaskData().getSatelliteId());
//        Long stationId;
//        String channelDatPath;
//        String datPath = ServiceUtil.getRootPath() + satellite.getEnName() + File.separator;
//        if (StrUtil.isEmpty(handleInfo.getChannelDatPath())) {
//            ServiceUtil.serviceUtil.taskDataService.updateTaskDataStatus(handleInfo.getTaskData().getId(), handleInfo.getHandleConfig().getInsertUserId(), TaskDataStatusEnum.HANDLING);
//            String downloadPath;
//            if (FilePathTypeEnum.LOCAL_ABSOLUTE.equals(handleInfo.getTaskData().getPathType())) {
//                downloadPath = handleInfo.getTaskData().getPath();
//            } else if (FilePathTypeEnum.OBS.equals(handleInfo.getTaskData().getPathType())) {
//                downloadPath = datPath + handleInfo.getTaskData().getName();
//                log.info("开始从OBS下载文件 {}==》》{}", handleInfo.getTaskData().getPath(), downloadPath);
//                // 统一从OBS上下载
//                HWOBSUtil.multipartDownload("data-transmission-raw-data", handleInfo.getTaskData().getPath(), downloadPath);
//            } else {
//                ServiceUtil.serviceUtil.taskDataService.updateTaskDataStatus(handleInfo.getTaskData().getId(), handleInfo.getHandleConfig().getInsertUserId(), TaskDataStatusEnum.HANDLE_FAIL, "不支持 " + handleInfo.getTaskData().getPathType());
//                log.error("暂不支持{}", handleInfo.getTaskData().getPathType());
//                return;
//            }
//            channelDatPath = downloadPath.substring(0, downloadPath.length() - 4) + File.separator;
//            ServiceUtil.serviceUtil.redisService.set(handleInfo.getRedisKey(), handleInfo.getRedisKey());
//            log.info("{} 开始处理 {}", handleInfo.getTaskData().getSatelliteId(), handleInfo.getTaskData().getPath());
//            CommonResponse<Object> handleRet = CommonResponse.error("");
//            //@@@@
//            try {
//                handleRet = ServiceUtil.serviceUtil.dataTransmissionController.handleDataTransmissionFile(handleInfo.getTaskData().getSatelliteId(), handleInfo.getTaskData().getTaskId(), downloadPath, channelDatPath);
//            } catch (Exception e) {
//                ServiceUtil.serviceUtil.taskDataService.updateTaskDataStatus(handleInfo.getTaskData().getId(), handleInfo.getHandleConfig().getInsertUserId(), TaskDataStatusEnum.HANDLE_FAIL, e.getMessage());
//                log.error(e.getMessage(), e);
//            } finally {
//                ServiceUtil.serviceUtil.redisService.del(handleInfo.getRedisKey());
//            }
//            log.info("{} 完成处理 {}", handleInfo.getTaskData().getSatelliteId(), handleInfo.getTaskData().getPath());
//            boolean isSuccess = handleRet.isStatus();
//            if (!isSuccess) {
//                ServiceUtil.serviceUtil.taskDataService.updateTaskDataStatus(handleInfo.getTaskData().getId(), handleInfo.getHandleConfig().getInsertUserId(), TaskDataStatusEnum.HANDLE_FAIL);
//                return;
//            }
//            ServiceUtil.serviceUtil.taskDataService.updateTaskDataStatus(handleInfo.getTaskData().getId(), handleInfo.getHandleConfig().getInsertUserId(), TaskDataStatusEnum.HANDLE_SUCCESS, "分包完成，源文件删除");
//            // 源文件删除
//            new File(downloadPath).delete();
//            ServiceUtil.serviceUtil.taskDataService.removeTaskData(handleInfo.getTaskData().getId());
//            Map<String, Object> retMap = (Map<String, Object>) handleRet.getInfo();
//            stationId = ObjectUtil.isEmpty(retMap.get("stationId")) ? null : Long.valueOf(retMap.get("stationId").toString());
//        } else {
//            stationId = handleInfo.getStationId();
//            channelDatPath = handleInfo.getChannelDatPath();
//        }
//
//        Long taskId = handleInfo.getTaskData().getTaskId();
//        if (Boolean.valueOf(CommonUtil.getOptionVal(handleInfos, TaskDataSubTypeEnum.DATA_TRANSMISSION_NOTIFY))) {
//            Long fTaskId = taskId;
//            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
//                Long sendId = IdUtil.getSnowflakeNextId();
//                log.info("{}分包完成，{}调用信息交互统计信息 {} ", handleInfo.getTaskData().getPath(), sendId, fTaskId);
////                ServiceUtil.serviceUtil.satInformationService.dataTransmissionEndNotify(sendId, fTaskId);
//            });
//        }
//
//        List<BDataTransmissionFrameConfig> configs =
//                ServiceUtil.serviceUtil.dataTransmissionFrameConfigService.lambdaQuery()
//                        .eq(BDataTransmissionFrameConfig::getSatelliteId, handleInfo.getTaskData().getSatelliteId())
//                        .eq(BDataTransmissionFrameConfig::getHandleType, 2).list();
//        if (CollectionUtil.isEmpty(configs)) {
//            log.error("未找到虚拟信道标识 #{}", handleInfo.getTaskData().getSatelliteId());
//        }
//        Map<String, String> configDetail =
//                JacksonUtil.parseObject(configs.get(0).getHandleDetail(), new TypeReference<Map<String, String>>() {
//                });
//        if (CollectionUtil.isEmpty(configDetail)) {
//            log.error("未找到虚拟信道标识 #{}", handleInfo.getTaskData().getSatelliteId());
//        }
//        Map<String, String> channelNameMap = MapUtil.reverse(configDetail);
//        List<TaskDataHandleTypeDTO> dbHandleTypes = JacksonUtil.parseObject(satellite.getHandleDataConfig(), new TypeReference<List<TaskDataHandleTypeDTO>>() {
//        });
//        boolean isPackHandle = CommonUtil.getTaskDataHandleType(handleInfo.getHandleConfig().getHandleDetail(), TaskDataTypeEnum.DATA_TRANSMISSION_TASK_FILE.getType()) != null;
//
//        BDataTransmissionTask dataTransmissionTask = ServiceUtil.serviceUtil.dataTransmissionTaskService.getById(taskId);
//        ServiceUtil.serviceUtil.taskDataService.pushChannelDat(dataTransmissionTask, satellite, FileUtil.ls(channelDatPath));
//
//        for (File channeDatFile : FileUtil.ls(channelDatPath)) {
//            if (channeDatFile.isFile()) {
//                String checkChannelName = channeDatFile.getName().substring(0, channeDatFile.getName().length() - 4);
//                String curChannel = channelNameMap.get(checkChannelName);
//                if (StrUtil.isNotBlank(curChannel)) {
//                    TaskDataTypeEnum typeEnum = TaskDataTypeEnum.getEnumByType(CommonUtil.getTaskDataHandleType(dbHandleTypes, curChannel));
//                    if (ObjectUtil.isEmpty(typeEnum)) {
//                        log.info("未使用文件{}，跳过", checkChannelName);
//                        continue;
//                    }
//                    // 是否未选中的类型
//                    boolean isSelelctHandly = ObjectUtil.isNotEmpty(CommonUtil.getTaskDataHandleType(handleInfo.getHandleConfig().getHandleDetail(), typeEnum.getType()));
//                    log.info("类型 {} 选中状态：{}", typeEnum.getDesc(), isSelelctHandly);
//                    if (isPackHandle || isSelelctHandly) {
//                        BTaskData data = ServiceUtil.serviceUtil.taskDataService.lambdaQuery().eq(BTaskData::getParentId, handleInfo.getHandleConfig().getDataId()).eq(BTaskData::getName, channeDatFile.getName()).one();
//                        if (ObjectUtil.isNull(data)) {
//                            data = new BTaskData(typeEnum,
//                                    channeDatFile.getName(), channeDatFile.length(),
//                                    FilePathTypeEnum.LOCAL_ABSOLUTE, "",
//                                    channeDatFile.getPath(), TaskDataStatusEnum.WAITING,
//                                    LocalDateTime.now(), LocalDateTime.now(),
//                                    TaskTypeEnum.DATA_TRANSMISSION_TASK, handleInfo.getTaskData().getTaskId(),
//                                    handleInfo.getHandleConfig().getGroupId());
//                            data.setSatelliteId(satellite.getId());
//                            data.setParentId(handleInfo.getHandleConfig().getDataId());
//                        } else {
//                            data.setGroupId(handleInfo.getHandleConfig().getGroupId());
//                            data.setSize(channeDatFile.length());
//                            data.setStatus(TaskDataStatusEnum.WAITING);
//                            data.setUpdateTime(LocalDateTime.now());
//                        }
//                        data.setHandleConfig(JacksonUtil.toJsonString(handleInfo.getHandleConfig().getHandleDetail().get(0)));
//                        ServiceUtil.serviceUtil.taskDataService.saveOrUpdate(data);
//                        ServiceUtil.serviceUtil.taskDataService.updateTaskDataStatus(data.getId(), handleInfo.getHandleConfig().getInsertUserId(), TaskDataStatusEnum.WAITING);
//                        if (isSelelctHandly) {
//                            try {
//                                channelDatHandle(channeDatFile, datPath, channelDatPath, satellite, data, stationId, typeEnum);
//                            } catch (Exception e) {
//                                log.error(channelDatPath + "处理失败！", e);
//                            }
//                        }
//                    }
//                }
//            }
//        }
    }

    private void endHandle() {
        log.info("Thread{}处理完成", threadId);
        ServiceUtil.serviceUtil.redisService.hDel(SatRedisGlobalConstant.HASH_SMC_DATATRANSMISSION_QUEUE, threadId);
    }

    private void channelDatHandle(File channelDatFile, String datPath, String outPath, BSatellite satellite, BTaskData taskData, Long stationId, TaskDataTypeEnum typeEnum) {
        ServiceUtil.serviceUtil.taskDataService.updateTaskDataStatus(taskData.getId(), handleInfo.getHandleConfig().getInsertUserId(), TaskDataStatusEnum.HANDLING);
        String filePath = channelDatFile.getPath(), channelName = channelDatFile.getName();
        if (FileUtil.size(channelDatFile) > 0) {
            String subPath = PinyinUtil.getFirstLetter(channelName, "").toUpperCase();
            DataTransFileInfo pushInfo = new DataTransFileInfo(satellite.getId(), filePath, channelName, outPath + subPath, taskData.getId().toString());
            pushInfo.setInsertUserId(handleInfo.getHandleConfig().getInsertUserId());
            if (typeEnum.equals(TaskDataTypeEnum.IMAGING_TASK_FILE)) {
                pushInfo.setDownloadPath(datPath);
                pushInfo.setStationId(stationId);
                pushInfo.setDataId(taskData.getId());
                try {
                    log.info("调用图形处理。。。");
//                    ServiceUtil.serviceUtil.satImageProcessorServices.handleImageData(pushInfo);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
            } else if (typeEnum.equals(TaskDataTypeEnum.CAN_FILE)) {
                analysisCanTelemetryFrame(taskData, handleInfo.getHandleConfig(), satellite, filePath);
            } else if (typeEnum.equals(TaskDataTypeEnum.DATA_FILE_485)) {
                extractRS485Data(channelDatFile, taskData);
            } else if (typeEnum.equals(TaskDataTypeEnum.AIS_FILE)) {
                // HN0101_13300301_SC_20220409_224040_00000_0001_AIS.dat
                log.info("{} 提取AIS完成上传至OBS", satellite.getEnName());
                String aisFileName = channelDatFile.getParentFile().getName() + "_AIS.dat";
                String bucketFilePath = satellite.getEnName() + "/" + aisFileName;
                HWOBSUtil.multipartUpload("data-transmission-raw-data", bucketFilePath, channelDatFile);
                pushInfo.setSroucePath(bucketFilePath);
                pushInfo.setOutPath(filePath);
                pushInfo.setSatelliteId(satellite.getId());
                // ServiceUtil.serviceUtil.rocketMQService.asyncSendOrderly(RocketMQGlobalConstant.TOPIC_RELEASE_AIS_MSG, pushInfo);
                ServiceUtil.serviceUtil.taskDataService.lambdaUpdate()
                        .set(BTaskData::getName, aisFileName)
                        .set(BTaskData::getPathType, FilePathTypeEnum.OBS)
                        .set(BTaskData::getPathConfig, "data-transmission-raw-data")
                        .eq(BTaskData::getId, taskData.getId()).update();
                ServiceUtil.serviceUtil.taskDataService.updateTaskDataStatus(taskData.getId(), handleInfo.getHandleConfig().getInsertUserId(), TaskDataStatusEnum.HANDLE_SUCCESS);
                log.info("通知数据平台处理AIS数据");
//                DataPlatformUtil.playAis(bucketFilePath, satellite.getId());
                pushAis(channelDatFile, aisFileName);
            } else {
                log.info("{} 无操作", typeEnum.getDesc());
            }
        } else {
            ServiceUtil.serviceUtil.taskDataService.updateTaskDataStatus(taskData.getId(), handleInfo.getHandleConfig().getInsertUserId(), TaskDataStatusEnum.HANDLE_SUCCESS);
            ServiceUtil.serviceUtil.taskDataService.removeTaskData(taskData.getId());
            log.info("{} #{} 大小为0，跳过", satellite.getEnName(), filePath);
        }
    }

    private void pushAis(File channeDatFile, String aisFileName) {
        long limitLength = 1024 * 100;
        if (channeDatFile.length() < limitLength) {
            log.error("{} 数据小于 {} Kb ,暂不推送至【瓯海星】", aisFileName, limitLength / 1024);
            return;
        }
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            log.info("{} 推送至【瓯海星】", aisFileName);
            BFtpConfig ftpConfig = ServiceUtil.serviceUtil.ftpConfigService.lambdaQuery().eq(BFtpConfig::getType, FileTypeEnum.AIS_PUSH.getType()).last(SatSystemGlobalConstant.LAST_ONE).one();
            if (ObjectUtil.isNotNull(ftpConfig)) {
                Sftp ftp = new Sftp(ftpConfig.getHost(), ftpConfig.getPort(), ftpConfig.getFtpUser(), ftpConfig.getFtpPwd(), CharsetUtil.CHARSET_UTF_8);
                ftp.put(channeDatFile.getPath(), ftpConfig.getUploadPath() + "/" + aisFileName, new SftpMonitor(channeDatFile.length(), aisFileName), Sftp.Mode.APPEND);
                channeDatFile.delete();
                ftp.close();
            }
        });
    }

    /**
     * 提取Can中遥测帧
     */
    private List<String> extractCanTelemetryFrame(BSatellite satellite, File canDataFile) throws Exception {
        BufferedInputStream posBIS = new BufferedInputStream(new FileInputStream(canDataFile));
        byte[] buf = new byte[16];
        List<String> frames = new ArrayList<>();
        StringBuilder frameData = new StringBuilder();
        String regex = "1ACFFC1D" + satellite.getSignCode() + "\\w{1012}";
        while (posBIS.read(buf) != -1) {
            String temp = ByteUtil.toHex(buf);
            if (temp.startsWith("03C0000000") ||
                    temp.startsWith("83C0000000")) {
                frameData = new StringBuilder();
            }
            frameData.append(StrUtil.subWithLength(temp, 10, 14));
            if (temp.startsWith("03C0000049")
                    || temp.startsWith("83C0000049")) {
                Matcher matcher = RegexUtil.getMatcher(regex, frameData.toString());
                if (matcher.find()) {
                    frames.add(matcher.group());
                }
            }
        }
        posBIS.close();
        return frames;
    }

    /**
     * 生成Can中的遥测帧dat
     */
    private void generateCanTelemetryFrameFile(File datFile, List<String> frames) {
        try {
            datFile.createNewFile();
            BufferedOutputStream outputStream = new BufferedOutputStream(new FileOutputStream(datFile, true));
            for (String frame : frames) {
                outputStream.write(HexUtil.hexToBytes(frame));
            }
            outputStream.flush();
            outputStream.close();
        } catch (Exception e) {
            log.error(String.format("数传文件%s写入CAN中遥测数据文件失败！", datFile.getPath()), e);
        }
    }

    public void extractRS485Data(File datFile, BTaskData data485) {
        // 由于458数据已经进行拆分了，所以直接进行数据的提取,数据过多，直接入PG
        Long satelliteId = handleInfo.getHandleConfig().getSatelliteId();
        log.info("RS485总线数据提取");
        byte[] bytes = FileUtil.readBytes(datFile);
        if (bytes.length > 1) {
            String rawData = ByteUtil.toHex(bytes);
            List<BPackageData> packageDataList = new ArrayList<>();
            packageDataList.addAll(DFHY01Process.extractGnssMeasurementPackages(rawData));
            packageDataList.addAll(DFHY01Process.extractGyroMeasurementFrames(rawData));
            packageDataList.addAll(DFHY01Process.extractStarSensorRawMeasurementFrames(rawData));
            packageDataList.addAll(DFHY01Process.extractStarAttitudeDataFrames(rawData));
            if (CollectionUtil.isNotEmpty(packageDataList)) {
                Timestamp timestamp = new Timestamp(System.currentTimeMillis());
                Map<String, Long> pkgFlagMap = SpringUtil.getBean(IBPackageService.class).lambdaQuery().select(BPackage::getPkgFlag, BPackage::getId).eq(BPackage::getSatelliteId, satelliteId).list().stream().collect(Collectors.toMap(BPackage::getPkgFlag, BPackage::getId));
                packageDataList.forEach(item -> {
                    item.setTypeEnum(TelemetryTypeEnum.DATA_TRANSMISSION);
                    item.setInsertTime(timestamp);
                    item.setPackageId(pkgFlagMap.get(item.getPackageCode()));
                    if (ObjectUtil.isNull(item.getPackageId())) {
                        // 这里避免漏了配置，直接丢出去
                       throw new InvalidParamException("未配置包： " + item.getPackageCode());
                    }
                });
                log.info("数据推数至MQ {}", packageDataList.size());
                TimeInterval timeInterval = DateUtil.timer();

//                RocketMQService rocketMQService = SpringUtil.getBean(RocketMQService.class);
//                for (BPackageData packageData : packageDataList) {
//                    /* 将BPackageData置入数据同步队列 */
//                    rocketMQService.asyncSendOrderly(
//                            SatRocketMQGlobalConstant.TOPIC_POSTGRESQL_PACKAGE_DATA_SAVE_MSG,
//                            JacksonUtil.toJsonString(packageData));
//                }
                log.info("数据保存完成,耗时 {} s", timeInterval.intervalSecond());
            }
        }
        ServiceUtil.serviceUtil.taskDataService.updateTaskDataStatus(data485.getId(), handleInfo.getHandleConfig().getInsertUserId(), TaskDataStatusEnum.HANDLE_SUCCESS);
    }

    private File generateCanTelemetryFrameFile485(BSatellite satellite, List<String> frames) {
        Long taskId = this.handleInfo.getTaskData().getTaskId();
        BDataTransmissionTask dataTransmissionTask = ServiceUtil.serviceUtil.dataTransmissionTaskService.getById(taskId);
        String prefix = String.format("canTelemetryFrame485_%s_%s.dat", taskId, DateUtil.format(dataTransmissionTask.getScheduledStartTime(), "yyyyMMddHHmmss"));

        File canTelemetryFrameFile = new File(System.getProperty("java.io.tmpdir") + File.separator + prefix);
        generateCanTelemetryFrameFile(canTelemetryFrameFile, frames);
        String bucketFilePath = String.format("%s/CAN数据/telemetry_frame/%s", satellite.getEnName().toUpperCase(), canTelemetryFrameFile.getName());
        BTaskData can485FrameDat = new BTaskData();
        String bucketName = "data-transmission-output-data";
        can485FrameDat.setPathConfig(bucketName);
        can485FrameDat.setPathType(FilePathTypeEnum.OBS);
        can485FrameDat.setTaskType(TaskTypeEnum.DATA_TRANSMISSION_TASK);
        can485FrameDat.setType(TaskDataTypeEnum.CAN_TELEMETRY_FRAME_FILE);
        can485FrameDat.setGroupId(handleInfo.getHandleConfig().getGroupId());
        can485FrameDat.setPath(bucketFilePath);
        can485FrameDat.setInsertTime(LocalDateTime.now());
        can485FrameDat.setName(canTelemetryFrameFile.getName());
        can485FrameDat.setSize(canTelemetryFrameFile.length());
        can485FrameDat.setSatelliteId(satellite.getId());
        can485FrameDat.setStatus(TaskDataStatusEnum.WAITING);
        can485FrameDat.setTaskId(handleInfo.getTaskData().getTaskId());
        HWOBSUtil.multipartUpload(bucketName, bucketFilePath, canTelemetryFrameFile);
        canTelemetryFrameFile.delete();
        can485FrameDat.setParentId(handleInfo.getHandleConfig().getDataId());
        ServiceUtil.serviceUtil.taskDataService.save(can485FrameDat);
        return canTelemetryFrameFile;
    }

    private List<String> extractCanTelemetryFrame(BSatellite satellite, String canData) {
        List<String> frames = new ArrayList<>();
        StringBuilder frameData = new StringBuilder();
        String regex = satellite.getRegularFrameParseConfig().getFrameRegex();
        String[] canDataArray = StrUtil.split(canData, 16 * 2);
        for (int index = 0; index < canDataArray.length; index++) {
            String temp = canDataArray[index];
            if (temp.startsWith("03C0000000") ||
                    temp.startsWith("83C0000000")) {
                frameData = new StringBuilder();
            }
            frameData.append(StrUtil.subWithLength(temp, 10, 14));
            if (temp.startsWith("03C0000092")
                    || temp.startsWith("83C0000092")) {
                Matcher matcher = RegexUtil.getMatcher(regex, frameData.toString());
                if (matcher.find()) {
                    frames.add(matcher.group());
                }
            }
        }
        return frames;
    }


    private void analysisCanTelemetryFrame(BTaskData canDat, TaskDataHandleDTO handleConfig, BSatellite satellite, String canPath) {
        ServiceUtil.serviceUtil.taskDataService.updateTaskDataStatus(canDat.getId(), handleConfig.getInsertUserId(), TaskDataStatusEnum.HANDLE_SUCCESS);
        BDataTransmissionTask dataTransmissionTask = ServiceUtil.serviceUtil.dataTransmissionTaskService.getById(canDat.getTaskId());
        Long taskId = dataTransmissionTask.getId();
        LocalDateTime actualStartTime = dataTransmissionTask.getScheduledStartTime();
        String prefix = String.format("canTelemetryFrame_%s_%s", taskId, DateUtil.format(actualStartTime, "yyyyMMddHHmmss"));
        String pathPrefix = String.format("%s/CAN数据/telemetry_frame/%s", satellite.getEnName().toUpperCase(), prefix);
        int dataSize = HWOBSUtil.listByPrefix("data-transmission-output-data", pathPrefix, 100).size();
        String fileIndex = StrUtil.padPre(String.valueOf((dataSize + 1)), 2, '0');
        File canTelemetryFrameFile = new File(System.getProperty("java.io.tmpdir") + File.separator + String.format("%s_%s.dat", prefix, fileIndex));
        canDat.setName(canTelemetryFrameFile.getName());
        ServiceUtil.serviceUtil.taskDataService.saveOrUpdate(canDat);
        ServiceUtil.serviceUtil.taskDataService.updateTaskDataStatus(canDat.getId(), handleConfig.getInsertUserId(), TaskDataStatusEnum.WAITING);
        File canFile = new File(canPath);

        try {
            /* 遥测帧提取 */
            List<String> telemetryFrames = this.extractCanTelemetryFrame(satellite, canFile);
            /* 遥测dat文件写入 */
            this.generateCanTelemetryFrameFile(canTelemetryFrameFile, telemetryFrames);
        } catch (Exception e) {
            log.info("遥测帧提取失败>>", e);
        }

        boolean needUploadCanDataToObs = true, needPlayBackCanData = true;
        String bucketFilePath = String.format("%s/CAN数据/telemetry_frame/%s", satellite.getEnName().toUpperCase(), canTelemetryFrameFile.getName());
        String configInfo = null;
        if (ObjectUtil.isNotEmpty(handleConfig)) {
            TaskDataHandleTypeDTO canHandleConfig = CommonUtil.getTaskDataHandleType(handleConfig.getHandleDetail(), TaskDataTypeEnum.CAN_FILE.getType());
            needUploadCanDataToObs = Boolean.parseBoolean(CommonUtil.getOptionVal(Arrays.asList(canHandleConfig), TaskDataSubTypeEnum.CAN_UPLOAD_OBS));
            needPlayBackCanData = Boolean.parseBoolean(CommonUtil.getOptionVal(Arrays.asList(canHandleConfig), TaskDataSubTypeEnum.CAN_BACK));
            configInfo = JacksonUtil.toJsonString(canHandleConfig);
        }
        if (needUploadCanDataToObs) {
            final String bucketName = "data-transmission-output-data";
            canDat.setPathConfig(bucketName);
            canDat.setPathType(FilePathTypeEnum.OBS);
            canDat.setUpdateTime(LocalDateTime.now());
            canDat.setGroupId(handleInfo.getHandleConfig().getGroupId());
            canDat.setPath(bucketFilePath);
            HWOBSUtil.multipartUpload(bucketName, bucketFilePath, canTelemetryFrameFile);
            canTelemetryFrameFile.delete();
            canDat.setParentId(handleConfig.getDataId());
            canDat.setHandleConfig(configInfo);
            ServiceUtil.serviceUtil.taskDataService.saveOrUpdate(canDat);
        }
        ServiceUtil.serviceUtil.taskDataService.updateTaskDataStatus(canDat.getId(), handleConfig.getInsertUserId(), TaskDataStatusEnum.HANDLING);
        if (needPlayBackCanData) {
            /* 调用数据解析功能,按文件回放*/
//            TelemetryParseConfig parseConfig = new TelemetryParseConfig(
//                    dataTransmissionTask.getId(),
//                    DateUtil.toTimestamp(dataTransmissionTask.getActualStartTime()),
//                    TelemetryParseConfig.DataTypeEnum.CAN,
//                    true);
//            FramePlaybackConfig config = FramePlaybackConfig.makeDatConfig(
//                    satellite.getId(),
//                    canTelemetryFrameFile.getPath(), true,
//                    30, parseConfig);
//            ServiceUtil.serviceUtil.satTelemetryConsumerFeignService.playBackByDat(config);
        }
        ServiceUtil.serviceUtil.taskDataService.updateTaskDataStatus(canDat.getId(), handleConfig.getInsertUserId(), TaskDataStatusEnum.HANDLE_SUCCESS);
    }

}
