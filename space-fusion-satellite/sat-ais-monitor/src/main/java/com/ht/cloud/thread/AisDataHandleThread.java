package com.ht.cloud.thread;


import cn.hutool.core.io.FileUtil;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.AisCxwDataHandle;
import com.ht.cloud.model.bo.ais.AisExtractConfig;
import com.ht.cloud.model.bo.ais.AisHandleInfo;
import com.ht.cloud.model.entity.BAisHistory;
import com.ht.cloud.model.entity.RAisPushHistory;
import com.ht.cloud.model.enums.AisPushChannelEnum;
import com.ht.cloud.model.enums.AisSourceEnum;
import com.ht.cloud.utils.*;
import com.sf.core.utils.HWOBSUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedInputStream;
import java.io.File;
import java.nio.file.Files;


/**
 * 这个线程做三件事情
 * 1. 把数据提取出来，推送给创讯网 obs://qxsj-plat-ais/cxw-ais/
 * 2. 原始数据推送给瓯海星
 * 2. 转发解析数据给AIS处理微服务
 */
@Slf4j
public class AisDataHandleThread extends Thread {

    private AisHandleInfo handleInfo;

    private AisExtractConfig aisExtractConfig;
    private String threadName;

    public AisDataHandleThread(AisHandleInfo handleInfo) {
        super("AIS数据【预处理】#" + FileUtil.getName(handleInfo.getDataPath()));
        this.threadName = FileUtil.getName(handleInfo.getDataPath());
        this.handleInfo = handleInfo;
        this.aisExtractConfig = handleInfo.getAisExtractConfig();
        String handleJson = JacksonUtil.toJsonString(handleInfo);
        log.info("@@{} 添加至队列，等待处理AIS推送，待处理", handleJson);
        ServiceUtil.instance.getRedisService().hSet(RedisGlobalConstant.HASH_SMS_AIS_MONITOR_AIS_PUSH_QUEUE, threadName, handleJson);
    }

    @Override
    public void run() {
        try {
            startHandle();
            endHandle();
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }

    private void endHandle() {
        log.info("{} 处理完成,清除缓存信息", handleInfo.getDataPath());
        ServiceUtil.instance.getRedisService().hDel(RedisGlobalConstant.HASH_SMS_AIS_MONITOR_AIS_PUSH_QUEUE, threadName);
    }

    private void startHandle() {
        String obsPath = handleInfo.getDataPath();
        File aisFile;
        /* 判断AIS数据来源 */
        if (!AisSourceEnum.DATA_FIX.equals(handleInfo.getSourceType())) {
            String aisPath = ServiceUtil.instance.getTempPath() + FileUtil.getName(handleInfo.getDataPath());
            HWOBSUtil.multipartDownload(SatSystemGlobalConstant.AIS_BUCKET_NAME, handleInfo.getDataPath(), aisPath);
            aisFile = new File(aisPath);
        } else {
            aisFile = new File(handleInfo.getDataPath());
            obsPath = AisPushChannelEnum.PUSH_DFH.getObsPath(aisExtractConfig.getSatEnName(), threadName);
            HWOBSUtil.multipartUpload(SatSystemGlobalConstant.AIS_BUCKET_NAME, obsPath, aisFile).getObjectUrl();
        }
        BAisHistory aisHistory = BAisHistory.makeHistory(aisExtractConfig.getSatId(), threadName, obsPath, handleInfo.getSourceType());
        aisHistory.setFileSize(aisFile.length());
        boolean hasPermission = ServiceUtil.instance.getSatelliteService().checkCxyPermission(aisExtractConfig.getSatId());
        boolean errorData = aisFile.length() < 1024;
        /* 判断AIS文件是否有效 */
        if (errorData) {
            String errorMsg = "文件过小，不做处理";
            log.error("{} ### {}", aisFile.getName(), errorMsg);
            aisHistory.setValid(Boolean.FALSE);
            aisHistory.setLastPushTime(aisHistory.getCreateTime());
        }
        ServiceUtil.instance.getAisHistoryService().save(aisHistory);
        if (!errorData) {
            //取消解析和船讯网的推送
//            if (hasPermission) {
//                try {
//                    ServiceUtil.instance.getNewSingleThreadPool().execute(new AisCxwPushThread(handleCxwAisData(aisFile, aisHistory)));
//                } catch (Exception e) {
//                    log.error("CXW数据转换异常！！！", e);
//                }
//            }
//            handleInfo.setHistoryId(aisHistory.getId());
//            log.info("parse AIS数据  ####{}", JacksonUtil.toJsonString(handleInfo));
//            ServiceUtil.instance.getNewSingleThreadPool().execute(new AisDataParseThread(handleInfo));
            ServiceUtil.instance.getAisHistoryService().pushOhx(aisHistory, aisFile);
        }
        log.info("移除文件{}", aisFile.getName());
        aisFile.delete();
    }

    private RAisPushHistory handleCxwAisData(File aisFile, BAisHistory cxyHistory) throws Exception {
        log.info("CXW数据转换>>>>> 开始 {}", aisFile.getName());
        AisCxwDataHandle aisCxwDataHandle = new AisCxwDataHandle(aisExtractConfig, cxyHistory);
        /* 开始解析统计 */
        byte[] dataBuf = new byte[1024 * 1024 * 10];
        BufferedInputStream inputStream = new BufferedInputStream(Files.newInputStream(aisFile.toPath()));
        while (inputStream.read(dataBuf) != -1) {
            String hexData = ByteUtil.toHex(dataBuf); // 根据具体需求，将读取的字节数组转换为十六进制字符串
            int lastIdx = hexData.lastIndexOf(aisExtractConfig.getAisEndMark());
            if (lastIdx > -1) {
                hexData.substring(0, lastIdx + aisExtractConfig.getAisEndMark().length());
            }
            log.info("CXW数据转换>>>>> 转换中 {}", aisFile.getName());
            aisCxwDataHandle.appendRawData(AisExtractUtil.extAisBinMsg(hexData, aisExtractConfig, Boolean.TRUE));
        }
        inputStream.close();
        log.info("CXW数据转换>>>>> 完成 {}", aisFile.getName());
        return aisCxwDataHandle.endAppend();
    }


}
