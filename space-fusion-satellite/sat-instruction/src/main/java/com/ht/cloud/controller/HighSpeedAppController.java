package com.ht.cloud.controller;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ZipUtil;
import cn.hutool.extra.ftp.Ftp;
import cn.hutool.extra.ftp.FtpMode;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.DingTalkMessage;
import com.ht.cloud.model.dto.HighSeedAppHandleDto;
import com.ht.cloud.model.dto.QueryHighInsAppDto;
import com.ht.cloud.model.dto.ef.AppHighSpeedDto;
import com.ht.cloud.model.entity.BFileHistory;
import com.ht.cloud.model.entity.BFtpConfig;
import com.ht.cloud.model.entity.BHighSpeedHistory;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.ht.cloud.model.enums.FileTypeEnum;
import com.ht.cloud.model.enums.HighSpeedHandle;
import com.ht.cloud.model.vo.ef.AppHighSpeedResultVo;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SatBasicFeignService;
import com.ht.cloud.utils.*;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.*;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;


@Slf4j
@RestController
@RequestMapping("/highSpeed")
public class HighSpeedAppController {

    @Autowired
    public IBInstructionTemplateService instructionTemplateService;
    @Autowired
    private IBSatelliteService satelliteService;
    @Autowired
    private IBFtpConfigService ftpConfigService;
    @Autowired
    private IBFileHistoryService historyService;

    @Autowired
    private IBHighSpeedHistoryService highSpeedHistoryService;
    @Autowired
    private SatBasicFeignService satBasicFeignService;

    @PostMapping(value = "/listPage")
    public CommonResponse<Page<BHighSpeedHistory>> listPage(@RequestBody QueryHighInsAppDto queryDto) {
        return CommonResponse.success(highSpeedHistoryService.listPage(queryDto));
    }

    @PostMapping(value = "/handle")
    public CommonResponse<?> handle(@RequestBody @Valid HighSeedAppHandleDto handleDto) {
        BHighSpeedHistory instructionApplication = highSpeedHistoryService.lambdaQuery().eq(BHighSpeedHistory::getId, handleDto.getDataId())
                .isNull(BHighSpeedHistory::getHandleUser)
                .one();
        if (ObjectUtil.isNull(instructionApplication)) {
            return CommonResponse.error("当前ID不允许拒绝，请检查状态");
        }
        highSpeedHistoryService.lambdaUpdate()
                .eq(BHighSpeedHistory::getId, handleDto.getDataId())
                .set(BHighSpeedHistory::getHandleTime, LocalDateTime.now())
                .set(BHighSpeedHistory::getStatus, handleDto.getStatus())
                .set(BHighSpeedHistory::getHandleDescription, handleDto.getDescription())
                .set(BHighSpeedHistory::getHandleUser, SatStpUtil.getLoginInfo().getUsername())
                .update();
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            sendResult(instructionApplication.getFileName(), true);
        });
        return CommonResponse.success();
    }

    @PostMapping(value = "/uploadApplication")
    public CommonResponse<AppHighSpeedResultVo> uploadApplication(@RequestBody @Valid AppHighSpeedDto requestDto) {
        log.info("uploadApplication=> {}", JacksonUtil.toJsonString(requestDto));
        String fileName = requestDto.getFileName();
        Long satelliteId = satelliteService.getAssignSatellite(requestDto.getSatelliteIdentify());
        if (ObjectUtil.isNull(satelliteId)) {
            return CommonResponse.errorMsg("未分配权限：" + requestDto.getSatelliteIdentify());
        }
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            BHighSpeedHistory highSpeedHistory = requestDto.transEty(fileName, satelliteId);

            BFtpConfig ftpConfig = ftpConfigService.lambdaQuery().eq(BFtpConfig::getType, FileTypeEnum.INS_UPLOAD_8511.getType()).one();
            BSatellite satellite = satelliteService.lambdaQuery().select(BSatellite::getSignCode).eq(BSatellite::getId, satelliteId).one();
            Map<String, Long> sateAutoMap = JacksonUtil.jsonToMap(satBasicFeignService.customDictGet(SatCustomDictGlobalConstant.HY_HIGH_SPEED_UPLOAD_LIST).getInfo(), String.class, Long.class);
            Map<Long, String> sateCodeMap = new HashMap<>();
            sateAutoMap.forEach((sateCode, sateId) -> {
                sateCodeMap.put(sateId, sateCode);
            });
            String sateCodeHy = sateCodeMap.get(satelliteId), ykgsFileName = String.format("%s_21550001_YKGS_%s_00000_0001.dat", sateCodeHy, LocalDateTimeUtil.format(LocalDateTime.now(), "yyyyMMdd_HHmmss"));
            // 下载到公共盘，缓存留历史
            File zipFile = new File(ftpConfig.getDownloadPath() + fileName), transFile = new File(ftpConfig.getDownloadPath() + ykgsFileName);
            try {
                Ftp ftp8511 = new Ftp(ftpConfig.getHost(), ftpConfig.getPort(), ftpConfig.getFtpUser(), ftpConfig.getFtpPwd(), StandardCharsets.UTF_8);
                /* 设置超时时间 */
                ftp8511.getClient().setSoTimeout(60 * 1000);
                ftp8511.getClient().enterLocalPassiveMode();
                ftp8511.setMode(FtpMode.Passive);
                ftp8511.cd(requestDto.getFilePath());
                log.info(" {} 8511文件下载 =》》{}", ftp8511.pwd(), zipFile.getPath());
                ftp8511.download(requestDto.getFileName(), zipFile);
                log.info("下载完成", fileName);
                ftp8511.close();
                BFileHistory fileHistory = new BFileHistory();
                fileHistory.setSatelliteCatlogNum(satelliteId.toString());
                fileHistory.setFtpId(ftpConfig.getId());
                fileHistory.setInsertTime(LocalDateTime.now());
                fileHistory.setFileSize(zipFile.length());
                fileHistory.setFileSize(zipFile.length());
                fileHistory.setFileName(zipFile.getName());
                fileHistory.setSrcFilePath(zipFile.getPath());
                fileHistory.setType(ftpConfig.getType());
                fileHistory.setStatus(3);
                historyService.save(fileHistory);
                highSpeedHistory.setDownloadHistoryId(fileHistory.getId());

                // 文件大小校验
                if (requestDto.getFileSize() != zipFile.length()) {
                    log.info("{}文件大小异常 {} # {}", fileName, requestDto.getFileSize(), zipFile.length());
                    speedHistoryError(highSpeedHistory, HighSpeedHandle.HANDLE_ERROR, fileName + "，文件大小异常:" + zipFile.length());
                    return;
                }

                // ZIP解压缩
                File unZipFile = ZipUtil.unzip(zipFile), datFile = unZipFile.listFiles()[0];
                Integer unZipFileLength = unZipFile.listFiles().length;
                if (unZipFileLength != 1) {
                    speedHistoryError(highSpeedHistory, HighSpeedHandle.HANDLE_ERROR, fileName + "，压缩包文件数量异常:" + unZipFileLength);
                    return;
                }

                // 长度校验
                byte[] datBytes = FileUtil.readBytes(datFile);
                int modByteLength = datBytes.length % 896;
                if (modByteLength != 0) {
                    speedHistoryError(highSpeedHistory, HighSpeedHandle.HANDLE_ERROR, fileName + "，文件字节长度异常:" + modByteLength);
                    return;
                }

                log.info("高速数据转化...");
                FileOutputStream outputStream = new FileOutputStream(transFile, false);

                String sateCode = HexUtil.hex2Bin(StrUtil.subByHex(satellite.getSignCode(), 1, 1));
                Object aesObj = SpringUtil.getBean(IRedisService.class).hGet(RedisGlobalConstant.HASH_SMC_INSTRUCTION_AES_KEY, satelliteId.toString());
                String aesKey = null;
                if (ObjectUtil.isNotNull(aesObj)) {
                    aesKey = aesObj.toString();
                    log.info("高速上注【加密】模式");
                } else {
                    log.info("高速上注【明态】模式");
                }
                // 数据拆分
                for (byte[] bytes : ArrayUtil.split(datBytes, 896)) {
                    // 同步字
                    byte[] frameHeaderByte = ByteUtil.subByLength(bytes, 0, 4);
                    // 版本号(2b) +	航天器标识SCID(8b)	 + 高速数据上注虚拟信道识别VCID(6b)
                    byte[] codeByte = ByteUtil.subByLength(bytes, 4, 2);
                    String codeBin = ByteUtil.toBin(codeByte);
                    // 航天识别器转化并拼接回去
                    String codeTrans = StrUtil.subByLength(codeBin, 0, 2)
                            + sateCode
                            + StrUtil.subByLength(codeBin, 10, 6);
                    codeByte = HexUtil.binToBytes(codeTrans);
                    // 虚拟信道计数(3B)+信令域(1B)+数据域(880B)+填充(4B)
                    byte[] channelByte = ByteUtil.subByLength(bytes, 6, 4);
                    byte[] dataByte = ByteUtil.subByLength(bytes, 10, 880);
                    byte[] fillByte = ByteUtil.subByLength(bytes, 890, 4);
                    // 数据加密参考：8.2.3高速上注数据加解密
                    try {
                        if (StrUtil.isNotBlank(aesKey)) {
                            /*加密*/
                            dataByte = AESUtil.aesCbcNoPaddingEncrypt(aesKey, dataByte);
                        }
                    } catch (Exception e) {
                        log.error("高速上注 AES 加密失败", e);
                    }
                    byte[] calcCrcByte = ArrayUtil.addAll(codeByte, channelByte, dataByte, fillByte);
                    byte[] crcByte = CrcCalcUtil.byteValue(2, calcCrcByte);
                    byte[] rsByte = ServiceUtil.instance.getRsByte();
                    outputStream.write(frameHeaderByte);
                    outputStream.write(codeByte);
                    outputStream.write(channelByte);
                    outputStream.write(dataByte);
                    outputStream.write(fillByte);
                    outputStream.write(crcByte);
                    outputStream.write(rsByte);
                }
                log.info("转换完成");
                outputStream.flush();
                outputStream.close();
            } catch (Exception e) {
                // 推送8511异常
                log.error("下载异常", fileName, e);
                speedHistoryError(highSpeedHistory, HighSpeedHandle.HANDLE_ERROR, "8511遥控文件下载失败");
                return;
            }
            try {
                log.info("{}告诉上注文件写入完成，准备通知寰宇", transFile.getName());
                ftpConfig = ftpConfigService.lambdaQuery().eq(BFtpConfig::getType, FileTypeEnum.INS_UPLOAD_HY.getType()).one();
                Ftp ftpHy = new Ftp(ftpConfig.getHost(), ftpConfig.getPort(), ftpConfig.getFtpUser(), ftpConfig.getFtpPwd());
                /* 设置超时时间 */
                ftpHy.getClient().setSoTimeout(60 * 1000);
                ftpHy.getClient().enterLocalPassiveMode();
                ftpHy.upload(ftpConfig.getUploadPath() + sateCodeHy + "/FILE/YKGS/", transFile);
                ftpHy.close();
                log.info("{}上传至【寰宇】完成", transFile.getName());
                BFileHistory fileHistory = new BFileHistory();
                fileHistory.setSatelliteCatlogNum(satelliteId.toString());
                fileHistory.setFtpId(ftpConfig.getId());
                fileHistory.setInsertTime(LocalDateTime.now());
                fileHistory.setFileSize(transFile.length());
                fileHistory.setFileSize(transFile.length());
                fileHistory.setSrcFilePath(transFile.getPath());
                fileHistory.setSrcFilePath(transFile.getPath());
                fileHistory.setFileName(transFile.getName());
                fileHistory.setTarFilePath(ftpConfig.getUploadPath() + File.separator + transFile.getName());
                fileHistory.setStatus(2);
                historyService.save(fileHistory);
                VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                    DingTalkMessage dingMsg = new DingTalkMessage(satelliteId, "8511-高速上注申请-" + fileName,
                            "发起原因【" + requestDto.getDescription() + "】，文件已推送至寰宇，请及时处理！！！", DingTalkLogEnum.INS_HIGH_SPEED_UPLOAD_APP);
                    ServiceUtil.instance.getRocketMQService().asyncSend(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(dingMsg.getSatelliteId())), dingMsg);
                });
            } catch (Exception e) {
                // 推送HY异常
                speedHistoryError(highSpeedHistory, HighSpeedHandle.UPLOAD_ERROR, "8511遥控文件推送寰宇异常");
                return;
            }
            highSpeedHistory.changeHandel(HighSpeedHandle.UPLOAD, StrUtil.EMPTY);
            highSpeedHistoryService.save(highSpeedHistory);
            SatHttpUtil.execute(ServiceUtil.instance.getInsHighSpeedUploadNotify(), AppHighSpeedResultVo.result(highSpeedHistory), null);
        });
        return CommonResponse.success(AppHighSpeedResultVo.emptyResult(fileName));
    }

    private void speedHistoryError(BHighSpeedHistory highSpeedHistory, HighSpeedHandle status, String errorMsg) {
        log.error(errorMsg);
        highSpeedHistory.changeHandel(status, errorMsg);
        highSpeedHistoryService.save(highSpeedHistory);
        SatHttpUtil.execute(ServiceUtil.instance.getInsHighSpeedUploadNotify(), AppHighSpeedResultVo.result(highSpeedHistory), null);
    }

    @GetMapping(value = "/sendResult")
    public CommonResponse<AppHighSpeedResultVo> sendResult(@RequestParam("fileName") String fileName, boolean notifyEf) {
        BHighSpeedHistory highSpeedHistory = highSpeedHistoryService.lambdaQuery().eq(BHighSpeedHistory::getFileName, fileName)
                .orderByDesc(BHighSpeedHistory::getId).last(SatSystemGlobalConstant.LAST_ONE).one();
        if (ObjectUtil.isNull(highSpeedHistory)) {
            return CommonResponse.errorMsg("未匹配到相关的文件名：" + fileName);
        }
        AppHighSpeedResultVo highSpeedResultVo = AppHighSpeedResultVo.result(highSpeedHistory);
        if (notifyEf) {
            SatHttpUtil.execute(ServiceUtil.instance.getInsHighSpeedUploadNotify(), highSpeedResultVo, null);
        }
        return CommonResponse.success(highSpeedResultVo);
    }

}
