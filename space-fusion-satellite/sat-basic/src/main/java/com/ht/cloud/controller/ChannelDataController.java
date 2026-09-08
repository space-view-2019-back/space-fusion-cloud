package com.ht.cloud.controller;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ZipUtil;
import cn.hutool.extra.ftp.Ftp;
import cn.hutool.extra.ftp.FtpMode;
import com.ht.cloud.model.dto.ef.ChannelDataNotifyDto;
import com.ht.cloud.model.entity.BFtpConfig;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.FileTypeEnum;
import com.ht.cloud.service.IBFtpConfigService;
import com.ht.cloud.service.IBSatelliteService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.JacksonUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.File;
import java.nio.charset.StandardCharsets;

/**
 * 数传虚拟信道数据
 */
@Slf4j
@Tag(name = "channelDataController", description = "数传虚拟信道数据相关的接口，包括数据通知等功能")
@RestController
@SatPermission(satellite = true, apiDesc = "数传虚拟信道数据")
@RequestMapping("channelData")
public class ChannelDataController {

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBFtpConfigService ftpConfigService;

    /**
     * 数传虚拟信道数据通知
     */
    @Operation(summary = "数传虚拟信道数据通知", description = "接收数传虚拟信道数据通知并下载解压处理")
    @PostMapping("/notify")
    @SatPermission(satellite = true, apiDesc = "数传虚拟信道数据通知")
    public CommonResponse<?> notify(@RequestBody @Valid ChannelDataNotifyDto notifyDto) {
        log.info("数传虚拟信道数据通知：{}", JacksonUtil.toJsonString(notifyDto));
        Long satelliteId = satelliteService.getAssignSatellite(notifyDto.getSatelliteIdentify());
        if (ObjectUtil.isNull(satelliteId)) {
            return CommonResponse.errorMsg("未分配权限：" + notifyDto.getSatelliteIdentify());
        }
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            BFtpConfig ftpConfig = ftpConfigService.lambdaQuery().eq(BFtpConfig::getType, FileTypeEnum.INS_UPLOAD_8511.getType()).one();
            BSatellite satellite = satelliteService.lambdaQuery().select(BSatellite::getCnName).eq(BSatellite::getId, satelliteId).one();

            File srcZipFile = new File(notifyDto.getFilePath());
            String zipName = srcZipFile.getName();
            // 下载到公共盘，缓存留历史
            File zipFile = new File(ftpConfig.getDownloadPath() + zipName);
            try {
                Ftp ftp8511 = new Ftp(ftpConfig.getHost(), ftpConfig.getPort(), ftpConfig.getFtpUser(), ftpConfig.getFtpPwd(), StandardCharsets.UTF_8);
                /* 设置超时时间 */
                ftp8511.getClient().setSoTimeout(60 * 1000);
                ftp8511.getClient().enterLocalPassiveMode();
                ftp8511.setMode(FtpMode.Passive);
                ftp8511.cd(srcZipFile.getPath());
                log.info("{} # {} 8511文件下载 =》》{}", satellite.getCnName(), ftp8511.pwd(), zipFile.getPath());
                ftp8511.download(zipFile.getName(), zipFile);
                log.info(" {} 下载完成 {}", satellite.getCnName(), zipFile.getName());
                ftp8511.close();

                // ZIP解压缩
                File unZipFile = ZipUtil.unzip(zipFile);
                Integer unZipFileLength = unZipFile.listFiles().length;
                if (unZipFileLength != 1) {
                    log.error("{} 压缩包为空文件" + unZipFileLength);
                    return;
                }
//                for (File numFile : unZipFile.listFiles()) {
//                    for (File satFile : numFile.listFiles()) {
//                        for (File chanelFile : satFile.listFiles()) {
//                            /**
//                             * SSYC=实时遥测；直接回放
//                             * CAN：提取遥测
//                             * RS485:
//                             *      轨道姿态广播,030100FF00 && 030100FF0E
//                             *      GPS原始测量,055A0A0000 && 055A0A002D
//                             *      BD原始测量,056A0A0000 && 056A0A002D
//                             *      定位广播,030200FF00 && 030200FF08
//                             */
//                        }
//                    }
//                }
            } catch (Exception e) {
                // 8511推送异常
                log.error("下载异常 {}", zipName, e);
                return;
            }
        });
        return CommonResponse.success();
    }

}