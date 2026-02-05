package com.ht.cloud.service.impl;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.CharsetUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.ftp.Ftp;
import cn.hutool.http.Header;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.type.TypeReference;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.dao.mapper.BTaskDataMapper;
import com.ht.cloud.model.bo.ChannelDatPushInfo;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.FileTypeEnum;
import com.ht.cloud.model.enums.TaskDataStatusEnum;
import com.ht.cloud.service.IBTaskDataService;
import com.ht.cloud.util.ServiceUtil;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.utils.FileUtil;
import com.sf.core.utils.HWOBSUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.sf.mq.service.IRocketMQService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2022-03-24
 */
@Slf4j
@Service
public class BTaskDataServiceImpl extends ServiceImpl<BTaskDataMapper, BTaskData> implements IBTaskDataService {

    @Autowired
    public IRocketMQService rocketMQService;

    @Override
    public void updateTaskDataStatus(Long id, Long userId, TaskDataStatusEnum statusEnum) {
        updateTaskDataStatus(id, userId, statusEnum, statusEnum.getDesc());
    }

    @Override
    public void updateTaskDataStatus(Long id, Long userId, TaskDataStatusEnum statusEnum, String desc) {
        lambdaUpdate().set(BTaskData::getUpdateTime, LocalDateTime.now())
                .set(BTaskData::getStatus, statusEnum)
                .set(BTaskData::getStatusDesc, desc)
                .eq(BTaskData::getId, id)
                .update();
        sendOrderlyLog(id, userId);
    }

    private void sendOrderlyLog(Long id, Long userId) {
        BTaskData data = getById(id);
//        if (ObjectUtil.isNotEmpty(data)) {
//            SServiceLog log = ServiceLogUtil.getLogInfo(ServiceLogTypeEnum.DATA_TRANSMISSION_PARSE, data, id, data.getSatelliteId());
//            if (ObjectUtil.isNotNull(userId)) {
//                log.setOperateUserId(userId);
//            }
//            rocketMQService.asyncSendOrderly(RocketMQGlobalConstant.TOPIC_SERVICE_LOG_MSG, log);
//        }
    }

    @Override
    public void removeTaskData(Long id) {
        lambdaUpdate().set(BTaskData::getIsDeleted, true)
                .eq(BTaskData::getId, id)
                .update();
    }

    @Override
    public void updateGroupId(Long id, Long groupId) {
        boolean isSuccess = lambdaUpdate().set(BTaskData::getGroupId, groupId).eq(BTaskData::getId, id)
                .ne(BTaskData::getGroupId, groupId).update();
        if (isSuccess) {
            lambdaUpdate().set(BTaskData::getGroupId, groupId).eq(BTaskData::getParentId, id).update();
        }
    }

    @Override
    public void pushChannelDat(BDataTransmissionTask dataTransmissionTask, BSatellite satellite, File... channelDatFiles) {
//        /* DCS推送 */
//        pushDcsData(dataTransmissionTask, satellite, channelDatFiles);
//
//        if (StrUtil.isNotEmpty(satellite.getDatNotifyUrl())) {
//            satellite = JacksonUtil.parseObject(ServiceUtil.serviceUtil.enumerateService.getValue("SatelliteList"), new TypeReference<List<BSatellite>>() {
//            }).stream().collect(Collectors.toMap(item -> item.getId(), sat -> sat)).get(satellite.getId());
//            /* 推送至中心FTP */
//            BFtpConfig ftpConfig = ServiceUtil.serviceUtil.ftpConfigService.lambdaQuery().eq(BFtpConfig::getType, FileTypeEnum.DAT_CACHE_PUSH.getType()).last(SatSystemGlobalConstant.LAST_ONE).one();
//            String fileDomain = ServiceUtil.serviceUtil.enumerateService.getValue("FILE_SER_HOST");
//            BFtpConfig canFtpConfig = ServiceUtil.serviceUtil.ftpConfigService.lambdaQuery().eq(BFtpConfig::getType, FileTypeEnum.CAN_JOB_PUSH.getType()).last(SatSystemGlobalConstant.LAST_ONE).one();
//
//            //            Sftp ftp = new Sftp(ftpConfig.getHost(), ftpConfig.getPort(), ftpConfig.getFtpUser(), ftpConfig.getFtpPwd(), CharsetUtil.CHARSET_UTF_8);
//            if (ObjectUtil.isNotNull(ftpConfig)) {
//                log.info("配置推送信息，准备推送至SFTP");
//                String filePath = String.format("%s/%s", satellite.getEnName(), LocalDateTimeUtil.format(LocalDateTime.now(), DatePattern.PURE_DATETIME_MS_PATTERN)),
//                        ftpPath = String.format("%s/%s", ftpConfig.getUploadPath() + "/channel", filePath);
////                ftp.mkDirs(ftpPath);
//
//                List<String> pushPathList = new ArrayList<>();
//                for (File channelDatFile : channelDatFiles) {
//                    String pushPath = ftpPath + "/" + channelDatFile.getName();
//                    String retUrl = HWOBSUtil.multipartUploadByFileName("qxsj-temp", pushPath, channelDatFile).getObjectUrl();
//                    pushPathList.add(retUrl);
//                    try {
//                        pushCanData(canFtpConfig, dataTransmissionTask, satellite, channelDatFile);
//                    } catch (Exception e) {
//                        log.error(e.getMessage(), e);
//                    }
////                    ftp.put(channelDatFile.getPath(),pushPath, new SftpMonitor(channelDatFile.length(),channelDatFile.getName()), Sftp.Mode.APPEND);
////                    pushPathList.add(String.format("%s%s",fileDomain,pushPath));
//                }
////                ftp.close();
//                /* 推送通知 */
//                ChannelDatPushInfo pushInfo = new ChannelDatPushInfo(pushPathList, satellite.getEnName(), dataTransmissionTask.getScheduledStartTime(), satellite.getId(), dataTransmissionTask.getId());
//                log.info("推送虚拟信道文件到达通知{} ", JacksonUtil.toJsonString(pushInfo));
//                // 由于23所这不能通讯，所以走MQ
//                ServiceUtil.serviceUtil.rocketMQService.asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_CHANNEL_DATA_MSG.concat(satellite.getId().toString()), pushInfo);
//            }
//        }
    }

    private static void pushDcsData(BDataTransmissionTask dataTransmissionTask, BSatellite satellite, File... channelDatFiles) {
//        String dcsName = "DCS数据", secret = "SNKmJ8kNcBlPCibYwEMX4sHVfvKuYODOf", reqUrl = "https://api.wstaiot.com/apis/api-dfh/aiot/thing/hub/dcs/dfh/v1", uuid = IdUtil.simpleUUID();
//        for (File channelDatFile : channelDatFiles) {
//            if (channelDatFile.getName().contains(dcsName)) {
//                List<Long> pushList = JacksonUtil.jsonToList(ServiceUtil.serviceUtil.enumerateService.getValue("DCS_PUSH_LIST"), Long.class);
//                if (pushList.contains(satellite.getId())) {
//                    File outFile = new File(channelDatFile.getPath().replaceAll(dcsName, String.format("DCS_%s", LocalDateTimeUtil.format(dataTransmissionTask.getScheduledStartTime(), DatePattern.PURE_DATETIME_PATTERN))));
//                    FileUtil.copy(channelDatFile, outFile, true);
//
//                    VirtualThreadExecutorSingleton.getInstance().execute(() -> {
//                        String pushUrl = HWOBSUtil.multipartUploadByFileName("sbt-dcs-data", satellite.getEnName(), outFile).getObjectUrl();
//                        Map<String, Object> formMap = new HashMap<>();
//                        formMap.put("uri", pushUrl);
//                        formMap.put("id", uuid);
//                        String lf = "\\n";
//                        Map<String, String> headerMap = new HashMap<>();
//                        headerMap.put("appKey", "eastred");
//                        headerMap.put("timestamp", "" + LocalDateTime.now().toInstant(ZoneOffset.ofHours(8)).toEpochMilli() / 1000);
//                        StringBuffer signBuffer = new StringBuffer(reqUrl).append(lf).append("POST").append(lf);
//
//                        headerMap.keySet().stream().sorted().forEach(item -> {
//                            signBuffer.append(item).append(StrUtil.COLON).append(headerMap.get(item)).append(lf);
//                        });
//                        signBuffer.append(lf);
//                        formMap.keySet().stream().sorted().forEach(item -> {
//                            signBuffer.append(item).append(StrUtil.COLON).append(formMap.get(item)).append(lf);
//                        });
//                        try {
//                            String signInfo = signBuffer.substring(0, signBuffer.length() - lf.length());
//                            String sign = hmacsha256(signInfo, secret);
//                            log.info("{} 加密信息：{}", signInfo, sign);
//                            headerMap.put("sign", sign);
//                        } catch (Exception e) {
//                            log.info("加密错误");
//                        }
//                        headerMap.put("id", uuid);
//                        headerMap.put(Header.CONTENT_TYPE.getValue(), "application/json");
//                        HttpResponse ret = HttpRequest.post(reqUrl)
//                                .addHeaders(headerMap)
//                                .timeout(3000)
//                                .body(JacksonUtil.toJsonString(formMap), "application/json").execute();
//                        log.info("思北图返回==》》{}", ret.body());
//                        outFile.deleteOnExit();
//                    });
//
//                }
//            }
//        }
    }


    public static String hmacsha256(String data, String key) throws Exception {
        Mac sha256_HMAC = Mac.getInstance("HmacSHA256");
        SecretKeySpec secret_key = new SecretKeySpec(key.getBytes("UTF-8"), "HmacSHA256");
        sha256_HMAC.init(secret_key);
        byte[] array = sha256_HMAC.doFinal(data.getBytes("UTF-8"));
        StringBuilder sb = new StringBuilder();
        for (byte item : array) {
            sb.append(Integer.toHexString((item & 0xFF) | 0x100).substring(1, 3));
        }
        return sb.toString();
    }

    private void pushCanData(BFtpConfig canFtpConfig, BDataTransmissionTask dataTransmissionTask, BSatellite satellite, File srcFile) {
        if (ObjectUtil.isNull(canFtpConfig)) {
            return;
        }
        String fileName = srcFile.getName(), canName = "CAN数据";
        log.info("{} 校验推送数据 {}####,文件名称{}", canFtpConfig.getDownloadPath(), satellite.getLabelName());
        if (canFtpConfig.getDownloadPath().contains(satellite.getLabelName()) && fileName.contains(canName)) {
            File outFile = new File(srcFile.getPath().replaceAll(canName, String.format("%s_CAN", LocalDateTimeUtil.format(dataTransmissionTask.getScheduledStartTime(), DatePattern.PURE_DATETIME_MS_PATTERN))));
            FileUtil.copy(srcFile, outFile, true);
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                LocalDateTime endTime = LocalDateTimeUtil.parse(canFtpConfig.getCopyPath(), DatePattern.PURE_DATETIME_MS_PATTERN), now = LocalDateTime.now();
                if (now.isBefore(endTime)) {
                    Ftp ftp = new Ftp(canFtpConfig.getHost(), canFtpConfig.getPort(), canFtpConfig.getFtpUser(), canFtpConfig.getFtpPwd(), CharsetUtil.CHARSET_UTF_8);
                    String ftpPath = String.format("%s/%s", canFtpConfig.getUploadPath(), satellite.getLabelName());
                    log.info("{}##{} CAN数据推送{}", canFtpConfig.getName(), satellite.getCnName(), outFile.getPath());
                    ftp.upload(ftpPath, outFile);
                    try {
                        ftp.close();
                        outFile.deleteOnExit();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            });
        }
    }

}
