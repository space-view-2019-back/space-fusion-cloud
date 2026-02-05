package com.ht.cloud.thread;


import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.ais.AisExtractConfig;
import com.ht.cloud.model.bo.ais.AisExtractResult;
import com.ht.cloud.model.bo.ais.AisHandleInfo;
import com.ht.cloud.model.entity.BAisTotal;
import com.ht.cloud.model.entity.BVoyageData;
import com.ht.cloud.model.entity.BVoyageGpsData;
import com.ht.cloud.model.entity.RAisPushHistory;
import com.ht.cloud.utils.AisExtractUtil;
import com.ht.cloud.utils.AisParseUtil;
import com.ht.cloud.utils.ByteUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.utils.HWOBSUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import dk.tbsalling.aismessages.ais.messages.*;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedInputStream;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;


@Slf4j
public class AisDataParseThread extends Thread {

    private final AisHandleInfo handleInfo;
    private final AisExtractConfig aisExtractConfig;
    private final String threadName;

    public AisDataParseThread(AisHandleInfo handleInfo) {
        super("AIS数据解析#" + FileUtil.getName(handleInfo.getDataPath()));
        this.handleInfo = handleInfo;
        this.threadName = FileUtil.getName(handleInfo.getDataPath());
        this.aisExtractConfig = handleInfo.getAisExtractConfig();
        String handleJson = JacksonUtil.toJsonString(handleInfo);
        log.info("@@{} 添加至队列，等待处理AIS，待处理", handleJson);
        ServiceUtil.instance.getRedisService().hSet(SatRedisGlobalConstant.HASH_SMS_AIS_HANDLE_AIS_PARSE_QUEUE, threadName, handleJson);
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
        ServiceUtil.instance.getRedisService().hDel(SatRedisGlobalConstant.HASH_SMS_AIS_HANDLE_AIS_PARSE_QUEUE, threadName);
    }

    private void startHandle() throws Exception {
        /* 判断AIS数据来源 */
        RAisPushHistory pushHistory = new RAisPushHistory(handleInfo.getHistoryId(), handleInfo.getDataPath());
        pushHistory.appendDesc("收到解析请求");
        String aisPath = ServiceUtil.instance.getTempPath() + FileUtil.getName(handleInfo.getDataPath());
        HWOBSUtil.multipartDownload(SatSystemGlobalConstant.AIS_BUCKET_NAME, handleInfo.getDataPath(), aisPath);
        File aisFile = new File(aisPath);
        pushHistory.appendDesc("下载完成");
        /**
         * 这里是存放解析正确的
         */
        AisExtractResult extractSuccessResult = emptyResult();
        /**
         * 这里存放从AIS 文件中提取出来的
         */
        AisExtractResult extractAllResult = emptyResult();
        extractHandleAisData(extractSuccessResult, extractAllResult, aisFile);
        pushHistory.appendDesc("提取完成");


        log.info("========S {} 数据统计 S==========", threadName);
        log.info("{}", JacksonUtil.toJsonString(extractSuccessResult));
        log.info("========E {} 数据统计 E==========", threadName);

        List<BAisTotal> aisTotalList = new ArrayList<>();
        extractSuccessResult.getMsgTotalMap().forEach((msgType, totalAtom) -> {
            if (totalAtom.get() > 0) {
                aisTotalList.add(BAisTotal.builder().historyId(handleInfo.getHistoryId())
                        .msgType(msgType)
                        .aisTotal(totalAtom.get())
                        .satelliteId(aisExtractConfig.getSatId())
                        .totalType(2).build());
            }
        });

        pushHistory.appendDesc("统计完成");
        pushHistory.putPushCount(extractSuccessResult.getAisTotal().get());
        pushHistory.setPushDetail(JacksonUtil.toJsonString(extractSuccessResult));
        pushHistory.setAisTotalInfo(JacksonUtil.toJsonString(extractAllResult));

        ServiceUtil.instance.getAisPushHistoryService().save(pushHistory);

        aisTotalList.add(BAisTotal.builder().historyId(handleInfo.getHistoryId())
                .msgType(0)
                .aisTotal(extractSuccessResult.getAisTotal().get())
                .satelliteId(aisExtractConfig.getSatId())
                .totalType(1).build());
        /* 统计数据入库 */
        ServiceUtil.instance.getAisTotalService().saveBatch(aisTotalList);
        log.info("移除文件{}", aisFile.getPath());
        aisFile.delete();
    }


    public AisExtractResult emptyResult() {
        AisExtractResult extractSuccessResult = new AisExtractResult(aisExtractConfig.getSatId());
        extractSuccessResult.setMsgTotalMap(AisExtractUtil.transAisTotalMap(Boolean.FALSE));
        extractSuccessResult.setAisTotal(new AtomicInteger());
        return extractSuccessResult;
    }

    private void handleAisData(AisExtractResult extractSuccessResult, AisExtractResult extractAllResult, AisExtractResult extractResult) {
        if (ObjectUtil.isNull(extractAllResult.getStartTime())) {
            extractAllResult.setStartTime(extractResult.getStartTime());
        }
        extractAllResult.setEndTime(extractResult.getEndTime());

        extractAllResult.getAisTotal().addAndGet(extractResult.getAisTotal().get());
        extractResult.getMsgTotalMap().forEach((key, val) -> {
            extractAllResult.getMsgTotalMap().get(key).getAndAdd(extractResult.getMsgTotalMap().get(key).get());
        });
        List<AISMessage> parse = AisParseUtil.parse(extractResult.getAisBinData());
        if (CollectionUtil.isEmpty(parse)) {
            return;
        }
        log.info("========{}提取AIS数据 {} 条==========", threadName, parse.size());
        List<BVoyageGpsData> voyageGpsDataList = new ArrayList<>();
        List<BVoyageData> voyageDataList = new ArrayList<>();
        for (AISMessage aisMessage : parse) {
            Integer msgType = aisMessage.getMessageType().getCode();
            extractSuccessResult.getMsgTotalMap().get(msgType).incrementAndGet();
            extractSuccessResult.getAisTotal().incrementAndGet();
            if (aisMessage instanceof ShipAndVoyageData
                    || aisMessage instanceof ClassBCSStaticDataReport) {
                // 缓存最后船只信息
                BVoyageData staticData = AisParseUtil.getVoyageData(aisMessage);
                if (ObjectUtil.isNotNull(staticData)) {
                    voyageDataList.add(staticData);
                }
            } else if (aisMessage instanceof LongRangeBroadcastMessage
                    || aisMessage instanceof PositionReport
                    || aisMessage instanceof StandardClassBCSPositionReport
            ) {
                BVoyageGpsData gpsData = AisParseUtil.getGpsData(aisMessage);
                gpsData.setSatelliteId(aisExtractConfig.getSatId());
                voyageGpsDataList.add(gpsData);
            }
        }
        if (CollectionUtil.isNotEmpty(voyageDataList)) {
            ServiceUtil.instance.getVoyageDataThread().addData(voyageDataList);
        }
        cacheGpsData(voyageGpsDataList);

    }

    /* 保存最新的一条动态数据 */
    private void cacheGpsData(List<BVoyageGpsData> voyageGpsDataList) {
        log.info("船只GPS数据入库 {}条", voyageGpsDataList.size());
        ServiceUtil.instance.getVoyageGpsDataService().saveBatch(voyageGpsDataList);
        ServiceUtil.instance.getVoyagePointDataThread().addData(voyageGpsDataList);
    }

    private void extractHandleAisData(AisExtractResult extractSuccessResult, AisExtractResult extractAllResult, File aisFile) throws Exception {
        log.info("AIS数据提取 >>>>> 开始");
        /* 开始解析统计 */
        byte[] dataBuf = new byte[1024 * 1024 * 10];
        BufferedInputStream inputStream = new BufferedInputStream(Files.newInputStream(aisFile.toPath()));
        String subData;
        while (inputStream.read(dataBuf) != -1) {
            String hexData = ByteUtil.toHex(dataBuf); // 根据具体需求，将读取的字节数组转换为十六进制字符串
            int lastIdx = hexData.lastIndexOf(aisExtractConfig.getAisEndMark());
            if (lastIdx > -1) {
                hexData.substring(0, lastIdx + aisExtractConfig.getAisEndMark().length());
                subData = hexData.substring(lastIdx);
            } else {
                subData = StrUtil.EMPTY;
            }
            // 残余数据拼接
            hexData = subData + hexData;
            log.info("AIS数据提取>>>>> 提取中");
            handleAisData(extractSuccessResult, extractAllResult, AisExtractUtil.extAisBinMsg(hexData, aisExtractConfig, Boolean.TRUE));
        }
        inputStream.close();
        log.info("AIS数据提取>>>>> 完成");
    }

}
