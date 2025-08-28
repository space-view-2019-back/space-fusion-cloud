package com.ht.cloud.service.impl;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.ftp.Ftp;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.dao.mapper.BFileHistoryMapper;
import com.ht.cloud.model.bo.DataFileBO;
import com.ht.cloud.model.entity.BFileHistory;
import com.ht.cloud.model.entity.BFtpConfig;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.FileTypeEnum;
import com.ht.cloud.service.IBFileHistoryService;
import com.ht.cloud.service.IBFtpConfigService;
import com.ht.cloud.service.IBSatelliteService;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.FileUtil;
import com.sf.core.utils.HWOBSUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.net.ftp.FTPFile;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2022-09-01
 */
@Slf4j
@Service
public class BFileHistoryServiceImpl extends ServiceImpl<BFileHistoryMapper, BFileHistory> implements IBFileHistoryService {

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBFtpConfigService ftpConfigService;

    @Autowired
    private IBSatelliteService satelliteService;

    private Map<String, DataFileBO> fileCheckMap = new HashMap<>();

    @Override
    public void scanFtpFile() {
        List<BFtpConfig> ftpList = ftpConfigService.lambdaQuery().eq(BFtpConfig::getProviderId, 1L).eq(BFtpConfig::getFunction, 1).eq(BFtpConfig::getType, FileTypeEnum.DATA_TRANS_DOWNLOAD.getType()).list();
        for (BFtpConfig ftpConfig : ftpList) {
            String redisLockKey = String.format(RedisGlobalConstant.STRING_SMC_COMMON_SCAN_FTP_LOCK, ftpConfig.getType().concat(ftpConfig.getId().toString()).toUpperCase());
            Object obj = redisService.get(redisLockKey);
            if (obj != null) {
                continue;
            }
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                redisService.set(redisLockKey, 1);
                try {
                    Ftp ftp = new Ftp(ftpConfig.getHost(), ftpConfig.getPort(), ftpConfig.getFtpUser(), ftpConfig.getFtpPwd());
                    /* 设置超时时间 */
                    ftp.getClient().setSoTimeout(60 * 1000);
                    ftp.getClient().enterLocalPassiveMode();
                    FTPFile[] ftpFiles = ftp.lsFiles(ftpConfig.getUploadPath());
                    if (ObjectUtil.isEmpty(ftpFiles)) {
                        log.info("{} 文件列表为空", ftpConfig.getName());
                        return;
                    }
                    BSatellite satellite = satelliteService.lambdaQuery().eq(BSatellite::getCatalogNumber, ftpConfig.getSatelliteCatlogNum()).one();
                    /*满足正则表达式，并且没有下载过*/
                    Arrays.asList(ftpFiles).stream().filter(item -> item.getName().matches(ftpConfig.getFilePrefix()) && !isDownload(item, ftpConfig)).forEach(srcFile -> {
                        DataFileBO dataFile = fileCheckMap.get(srcFile.getName());
                        if (ObjectUtil.isEmpty(dataFile)) {
                            dataFile = new DataFileBO(srcFile.getName(), srcFile.getSize(), 1);
                            fileCheckMap.put(srcFile.getName(), dataFile);
                        } else {
                            if (dataFile.getCheckCount() >= 10) {
                                log.info("{}文件完整,开始处理>>>>{}", ftpConfig.getName(), dataFile.getFileName());
                                startDownload(ftp, ftpConfig, srcFile, satellite);
                                fileCheckMap.remove(srcFile.getName());
                            }
                            if (srcFile.getSize() == dataFile.getFileLength()) {
                                dataFile.addCount();
                                log.info("{}文件校验中>>>>{}", srcFile.getName(), dataFile.getCheckCount());
                            } else {
                                dataFile.clearCount(srcFile.getSize());
                            }
                        }
                    });
                    ftp.close();
                } catch (Exception e) {
                    log.error("下载文件异常：" + ftpConfig.getName(), e);
                } finally {
                    redisService.del(redisLockKey);
                }
            });
        }
    }

    @Override
    public void clearFtpFileLock() {
        List<BFtpConfig> ftpList = ftpConfigService.lambdaQuery().eq(BFtpConfig::getProviderId, 1L).eq(BFtpConfig::getFunction, 1).eq(BFtpConfig::getType, FileTypeEnum.DATA_TRANS_DOWNLOAD.getType()).list();
        for (BFtpConfig ftpConfig : ftpList) {
            String redisLockKey = String.format(RedisGlobalConstant.STRING_SMC_COMMON_SCAN_FTP_LOCK, ftpConfig.getType().concat(ftpConfig.getId().toString()).toUpperCase());
            redisService.del(redisLockKey);
        }
    }

    private void generateFileHistory(File downFile, BFtpConfig ftpConfig, String fileSrcPath, String fileTarPath) {
        BFileHistory fileHistory = new BFileHistory();
        fileHistory.setFileName(downFile.getName());
        fileHistory.setTarFilePath(fileSrcPath);
        fileHistory.setSrcFilePath(fileTarPath);
        fileHistory.setFtpId(ftpConfig.getId());
        // 再次拿取本地文件
        downFile = FileUtil.file(fileTarPath);
        fileHistory.setFileSize(FileUtil.size(downFile));
        fileHistory.setInsertTime(LocalDateTime.now());
        fileHistory.setStatus(3);
        fileHistory.setType(ftpConfig.getType());
        fileHistory.setSatelliteCatlogNum(ftpConfig.getSatelliteCatlogNum());
        log.info("文件#{}记录生成完成", fileSrcPath);
        this.save(fileHistory);
    }

    private void startDownload(Ftp ftp, BFtpConfig ftpConfig, FTPFile fileInfo, BSatellite satellite) {
        // HN1A_01_002778_20220830_KS4P1_R0.dat，这种格式直接上传到OBS
        String downFileName = fileInfo.getName();
        log.info("文件重命名 {}==》》》{}", fileInfo.getName(), downFileName);
        String fileSrcPath = ftpConfig.getUploadPath() + "/" + fileInfo.getName(), fileTarPath = ftpConfig.getDownloadPath() + "/" + downFileName;
        File downFile = FileUtil.file(fileTarPath);
        log.info("FTP {} 下载目标文件#{}，下载至#{},文件最后更新时间 {}", ftpConfig.getName(), fileSrcPath, fileTarPath, DateUtil.formatByDefault(fileInfo.getTimestamp().getTime()));
        ftp.download(fileSrcPath, downFile);
        log.info("文件下载完成");
        generateFileHistory(downFile, ftpConfig, fileSrcPath, fileTarPath);
        log.info("开始上传至OBS");
        // 上传到OBS
        HWOBSUtil.multipartUpload("data-transmission-raw-data", ftpConfig.getCopyPath() + "/" + downFileName, downFile);
        log.info("上传OBS完成，移除本地文件 {}", downFile.getPath());
        downFile.delete();
    }

    private boolean isDownload(FTPFile fileInfo, BFtpConfig ftpConfig) {
        String redisLockKey = String.format(RedisGlobalConstant.STRING_SMC_COMMON_FTP_FILE_LOCK, fileInfo.getName());
        Object redisObj = redisService.get(redisLockKey);
        if (ObjectUtil.isNotEmpty(redisObj)) {
            return true;
        }
        String tarPath = ftpConfig.getUploadPath() + "/" + fileInfo.getName();
        long checkSize = this.lambdaQuery()
                .eq(BFileHistory::getFtpId, ftpConfig.getId())
                .eq(BFileHistory::getTarFilePath, tarPath)
                .eq(BFileHistory::getFileSize, fileInfo.getSize())
                .count();
        if (checkSize > 0) {
            redisService.set(redisLockKey, fileInfo.getName(), 60 * 60 * 24 * 2);
            return true;
        }
        return false;
    }
}
