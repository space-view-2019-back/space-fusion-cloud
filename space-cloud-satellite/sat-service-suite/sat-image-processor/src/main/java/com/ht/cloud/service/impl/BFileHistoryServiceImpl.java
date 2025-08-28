package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.ftp.Ftp;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.dao.mapper.BFileHistoryMapper;
import com.ht.cloud.factory.CachedThreadPoolSingleton;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.FilePathTypeEnum;
import com.ht.cloud.model.enums.TaskDataStatusEnum;
import com.ht.cloud.model.enums.TaskDataTypeEnum;
import com.ht.cloud.model.enums.TaskTypeEnum;
import com.ht.cloud.model.vo.FileVo;
import com.ht.cloud.service.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.net.ftp.FTPFile;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2022-01-27
 */
@Slf4j
@Service
public class BFileHistoryServiceImpl extends ServiceImpl<BFileHistoryMapper, BFileHistory> implements IBFileHistoryService {
    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBFtpConfigService ftpConfigService;

    @Autowired
    private IBStationService stationService;

    @Autowired
    private IBDataTransmissionTaskService dataTransmissionTaskService;

    @Autowired
    private IBTaskDataService taskDataService;

    @Override
    public void scanFtpFile() {
        String redisKey = "SMC:INFORMATION:LOCK:SCANFTP:%s";
        List<BFtpConfig> ftpList = ftpConfigService.lambdaQuery().ge(BFtpConfig::getFunction, 3).list();
        for (BFtpConfig ftpConfig : ftpList) {
            String redisLockKey = String.format(redisKey, ftpConfig.getType().concat(ftpConfig.getId().toString()).toUpperCase());
            Object obj = redisService.get(redisLockKey);
            if (obj != null) {
                continue;
            }
            CachedThreadPoolSingleton.getInstance().execute(() -> {
                redisService.set(redisLockKey, 1, 60 * 60);
                try {
                    Ftp ftp = new Ftp(ftpConfig.getHost(), ftpConfig.getPort(), ftpConfig.getFtpUser(), ftpConfig.getFtpPwd());
                    ftp.getClient().enterLocalPassiveMode();
                    FTPFile[] ftpFiles = ftp.lsFiles(ftpConfig.getUploadPath());
//                    log.info("FPT 根目录{},文件处理路径 {} ", ftp.pwd(),ftpConfig.getUploadPath());
                    if (ObjectUtil.isEmpty(ftpFiles)) {
                        log.info("{} 文件列表为空", ftpConfig.getName());
                        return;
                    }
                    List<FTPFile> checkFileList = Arrays.asList(ftpFiles);
                    List<FileVo> files = checkFileList.stream().filter(ftpFile -> {
                        if (ftpFile.getName().matches(ftpConfig.getFilePrefix())) {
                            // 需要文件相差时间判断
                            if (ftpConfig.getBetweenSecond() > 0) {
                                String[] fileInfo = ftpFile.getName().split("_");
                                long betweenSeconds = Duration.between(DateUtil.parseLocalDateTime(fileInfo[3] + fileInfo[4], "yyyyMMddHHmmss"), LocalDateTime.now()).getSeconds();
                                return betweenSeconds > ftpConfig.getBetweenSecond();
                            }
                            return true;
                        }
                        return false;
                    }).map(ftpFile -> {
                        return new FileVo(ftpFile.getName(), ftpFile.getTimestamp().getTimeInMillis(), ftpFile.getSize());
                    }).collect(Collectors.toList());
                    if (CollectionUtil.isNotEmpty(files)) {
                        files.sort((a, b) -> a.getUpdateTime().compareTo(b.getUpdateTime()));
                        String key = ftpConfig.getType().concat(ftpConfig.getId().toString());
                        Object cacheFileTime = redisService.hGet(RedisGlobalConstant.STRING_SMC_FTP_FILE_TIME, key);
                        Long startTime = cacheFileTime == null ? 0L : Long.valueOf(cacheFileTime.toString());
                        List<FileVo> saveFileList = files.stream().filter(fileVo -> fileVo.getUpdateTime() > startTime)
                                .filter(fileVo -> {
                                    String timeCacheKey = String.format(RedisGlobalConstant.HASH_SMC_FTP_FILE_TIME_CACHE, fileVo.getFileName());
                                    Object timeCache = redisService.get(timeCacheKey);
                                    if (ObjectUtil.isEmpty(timeCache)) {
                                        // 缓存更新时间
                                        redisService.set(timeCacheKey, fileVo.getUpdateTime().toString(), 30 * 60);
                                        return false;
                                    }
                                    log.info("当前文件时间 {} ###### 缓存时间 {} ", fileVo.getUpdateTime(), timeCache);
                                    // 当前文件时间和缓存时间不一致,文件有更新
                                    if (!fileVo.getUpdateTime().equals(Long.valueOf(timeCache.toString()))) {
                                        log.info("文件{}更新，最近时间{},等待更新完成", fileVo.getFileName(), fileVo.getUpdateTime());
                                        // 缓存更新时间,跳过文件
                                        redisService.set(timeCacheKey, fileVo.getUpdateTime().toString(), 30 * 60);
                                        return false;
                                    }
                                    log.info("文件{}更新完成，等待下载", fileVo.getFileName());
                                    return true;
                                }).collect(Collectors.toList());
                        for (FileVo fileVo : saveFileList) {
                            String fileSrcPath = ftpConfig.getDownloadPath() + File.separator + fileVo.getFileName();
                            generateDataTask(fileVo, ftpConfig, fileSrcPath);
                            redisService.hSet(RedisGlobalConstant.STRING_SMC_FTP_FILE_TIME, key, fileVo.getUpdateTime());
                        }
                    }
                    ftp.close();
                } catch (Exception e) {
                    log.error("下载文件异常：" + ftpConfig.getName(), e);
                } finally {
                    redisService.del(redisLockKey);
                }
            });
        }
    }

    private void generateDataTask(FileVo fileVo, BFtpConfig ftpConfig, String fileSrcPath) throws Exception {
        String[] fileInfo = fileVo.getFileName().split("_");
        String bitMark = fileInfo[1];
        LocalDateTime taskStartTime = DateUtil.parseLocalDateTime(fileInfo[3] + fileInfo[4], "yyyyMMddHHmmss");

        BStation station = null;
        log.info("检测到数传文件名中存在地面站标识{}..", bitMark);
        List<BStation> stations = this.stationService.lambdaQuery().eq(BStation::getBitMark, bitMark).list();
        if (CollectionUtil.isNotEmpty(stations)) {
            station = stations.get(0);
            log.info("数传文件中的地面站标识{}在数据库中存在，为{}", bitMark, station.getName());
        } else {
            log.info("数传文件中的地面站标识{}在数据库中不存在!!!", bitMark);
        }
        int threshold = 30;
        List<BDataTransmissionTask> transmissionTasks = this.dataTransmissionTaskService.lambdaQuery()
                .eq(BDataTransmissionTask::getSatelliteId, Long.valueOf(ftpConfig.getSatelliteCatlogNum()))
                .eq(ObjectUtil.isNotNull(station), BDataTransmissionTask::getStationId, station == null ? -1L : station.getId())
                .between(BDataTransmissionTask::getScheduledStartTime, taskStartTime.minusMinutes(threshold), taskStartTime.plusMinutes(threshold))
                .orderByDesc(BDataTransmissionTask::getScheduledStartTime)
                .list();
        if (CollectionUtil.isEmpty(transmissionTasks)) {
            log.error(fileVo.getFileName() + "未匹配到对应的数传记录");
            return;
        }
        BTaskData data = new BTaskData(
                TaskDataTypeEnum.DATA_TRANSMISSION_TASK_FILE,
                fileVo.getFileName(), FileUtil.size(new File(fileSrcPath)),
                FilePathTypeEnum.FTP, ftpConfig.getId().toString(), fileSrcPath,
                TaskDataStatusEnum.WAITING,
                LocalDateTime.now(), LocalDateTime.now(),
                TaskTypeEnum.DATA_TRANSMISSION_TASK, transmissionTasks.get(0).getId(),
                IdUtil.getSnowflake(0, 0).nextId());
        data.setSatelliteId(transmissionTasks.get(0).getSatelliteId());
        taskDataService.save(data);
        log.info("{} 保存文件#{}至数据管理", ftpConfig.getName(), fileVo.getFileName());
    }
}
