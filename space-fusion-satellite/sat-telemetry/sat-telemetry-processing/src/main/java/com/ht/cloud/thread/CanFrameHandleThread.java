package com.ht.cloud.thread;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.factory.TelemetryFrameFactory;
import com.ht.cloud.model.bo.ParseDatConfig;
import com.ht.cloud.model.bo.TelemetryFrameDataMessage;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.vo.FrameUnpackResult;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import com.ht.cloud.service.IBPackageService;
import com.ht.cloud.telemetry.frame.BaseTelemetryFrame;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.*;
import com.sf.mq.service.IRocketMQService;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

@Slf4j
public class CanFrameHandleThread extends Thread {

    private final ParseDatConfig parseDatConfig;

    public CanFrameHandleThread(ParseDatConfig parseDatConfig) {
        this.parseDatConfig = parseDatConfig; // 使用并发队列
        initThread();
    }

    private void initThread() {
        /* 初始化如队列 */
        String json = JacksonUtil.toJsonString(parseDatConfig);
        SpringUtil.getBean(IRedisService.class).hSet(SatRedisGlobalConstant.HASH_SMS_TELEMETRY_CAN_FRAME_HANDLE, parseDatConfig.getObsFilePath(), json);
        log.info("加入【CAN遥测析队列】==>> {}", json);

    }

    @Override
    public void run() {
       try{
           handleDat();
       } catch (Exception e) {
           log.error("CanFrameHandleThread 发现未知异常", e);
       } finally {
           endThread();
       }
    }

    private void endThread() {
        SpringUtil.getBean(IRedisService.class).hDel(SatRedisGlobalConstant.HASH_SMS_TELEMETRY_CAN_FRAME_HANDLE, parseDatConfig.getObsFilePath());
        log.info("回放完成，移除【CAN遥测解析队列】==>> {}", parseDatConfig.getObsFilePath());
    }

    public void handleDat() throws IOException {
        /* 找到对应的遥测包，并进行匹配 */
        String fileName = FileUtil.getName(parseDatConfig.getObsFilePath())
                , tempPath = CacheManager.getTempPath() + fileName;
        HWOBSUtil.multipartDownload(parseDatConfig.getBucketName(), parseDatConfig.getObsFilePath(), tempPath);
        log.info("文件已下载至>>>  {}", tempPath);
        BSatellite satellite = CacheManager.getBSatellite(parseDatConfig.getSatelliteId());
        if (BSatellite.FrameTypeEnum.REGULAR.equals(satellite.getFrameType())) {
            TelemetryParseConfig.DataTypeEnum  dataTypeEnum = parseDatConfig.getObsFilePath().contains("can_frame")? TelemetryParseConfig.DataTypeEnum.CAN:TelemetryParseConfig.DataTypeEnum.REALTIME;
            TelemetryParseConfig parseConfig = TelemetryParseConfig.builder()
                    .telemetryPlanId(IdUtil.getSnowflakeNextId())
                    .frameInsertTime(Timestamp.valueOf(LocalDateTime.now()))
                    .skipDelayedPackage(false)
                    .parseParam(Boolean.FALSE)
                    .parseCustomizedParam(false)
                    .sendToHealthCheckQueue(false)
                    .pushByWebsocket(false)
                    .dataTypeEnum(dataTypeEnum)
                    .build();
            playbackByLiveDat(parseConfig, satellite.getRegularFrameParseConfig().getFrameByteLen(),tempPath);
        }
    }

    private void playbackByLiveDat(TelemetryParseConfig parseConfig, int frameLength,String filePath) throws IOException {
        byte[] buffer = new byte[frameLength];
        log.info("开始读取 {}", filePath);
        BufferedInputStream inputStream = new BufferedInputStream(new FileInputStream(filePath));
        AtomicInteger integer = new AtomicInteger();
        IRocketMQService rocketMQService = SpringUtil.getBean(IRocketMQService.class);
        AtomicReference<Timestamp> startTimestamp = new AtomicReference<>(),endTimestamp = new AtomicReference<>();
        while (inputStream.read(buffer) != -1) {
            TelemetryFrameDataMessage tcpData = new TelemetryFrameDataMessage(parseDatConfig.getSatelliteId(), buffer, parseConfig);
            try {
                BaseTelemetryFrame frameHandler = TelemetryFrameFactory.makeTelemetryFrame(tcpData);
                /* 遥测帧解析 */
                assert frameHandler != null;
                FrameUnpackResult frameUnpackResult = frameHandler.unpack();
                if (ObjectUtil.isNotNull(frameUnpackResult) && frameHandler.getValid()) {
                    if(startTimestamp.get() != null){
                        endTimestamp.set(frameUnpackResult.getFrameData().getSatelliteTime());
                    }else{
                        startTimestamp.set(frameUnpackResult.getFrameData().getSatelliteTime());
                    }
//                    rocketMQService .syncSendOrderly(SatRocketMQGlobalConstant.TOPIC_TDENGINE_FRAME_DATA_SAVE_MSG, frameUnpackResult.getFrameData());
                    rocketMQService .syncBatchSendOrderly(
                            SatRocketMQGlobalConstant.TOPIC_TDENGINE_PACKAGE_DATA_SAVE_MSG, frameUnpackResult.getPackageDataList()
                    );
                }
                integer.incrementAndGet();
                ThreadUtil.sleep(10);
            } catch (Exception e) {
                log.error("dat 析异常 {}", parseDatConfig.getObsFilePath(),e);
            }
        }
        inputStream.close();
        if(integer.get() > 0){
            log.info(" {} 共计 {} 条，时间范围 【{}至{}】", parseDatConfig.getObsFilePath(), integer.get(),startTimestamp.get(),endTimestamp.get());
            customHandle(DateUtil.toLocalDateTime(startTimestamp.get()).minusMinutes(5) ,DateUtil.toLocalDateTime(endTimestamp.get()).plusMinutes(5));
            return;
        }
        log.error("============{}============= 无数据",parseDatConfig.getObsFilePath());
    }

    private void customHandle(LocalDateTime satarTime,LocalDateTime endTime) {
        if(ObjectUtil.isNull(parseDatConfig.getHandleType())){
           return;
        }

        switch (parseDatConfig.getHandleType()) {
            case 1->{
                String reqUrl = "sat-telemetry-statistics/paramData/imageGenerate";
                Map<String, String> paramMap = new HashMap<>();
                paramMap.put("satelliteId",parseDatConfig.getSatelliteId().toString());
                paramMap.put("startTime", LocalDateTimeUtil.formatNormal(satarTime));
                paramMap.put("endTime",LocalDateTimeUtil.formatNormal(endTime));
                SpringUtil.getBean(IBPackageService.class).callService(reqUrl,paramMap);
            }
        }
    }

}
