package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.consumer.processing.HealthCheckConsumer;
import com.ht.cloud.dao.mapper.TDTempBFrameDataMapper;
import com.ht.cloud.factory.TelemetryFrameFactory;
import com.ht.cloud.model.bo.*;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.BFrameData;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.model.vo.FrameUnpackResult;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import com.ht.cloud.service.IBPackageService;
import com.ht.cloud.service.IDEnumerateService;
import com.ht.cloud.service.ITDTempBFrameDataService;
import com.ht.cloud.service.feign.SatInfoFeignService;
import com.ht.cloud.telemetry.frame.BaseTelemetryFrame;
import com.ht.cloud.utils.ByteUtil;
import com.ht.cloud.utils.SatelliteTimeUtil;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.*;
import com.sf.mq.service.IRocketMQService;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedInputStream;
import java.io.FileInputStream;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public class TempFrameDataSyncThread extends Thread {

    private TempFrameSyncConfig tempFrameSyncConfig;

    public TempFrameDataSyncThread() {
        this.tempFrameSyncConfig = JacksonUtil.parseObject(SpringUtil.getBean(IDEnumerateService.class).getByLabel("TEMP_FRAME_DATA_SYNC").getValue(), TempFrameSyncConfig.class); // 使用并发队列
        if(ObjectUtil.isEmpty(tempFrameSyncConfig.getDateTime())){
            tempFrameSyncConfig.setDateTime(LocalDateTime.now().minusDays(3));
        }
        log.info("tempFrameSyncConfig  {}",tempFrameSyncConfig);
        initThread();
    }

    private void initThread() {
        /* 初始化如线程 */
        log.info("加入【数据爬取队列】==>> {}", tempFrameSyncConfig.getSatelliteIds());
    }

    @Override
    public void run() {
        if(tempFrameSyncConfig.isOpen()){
            ITDTempBFrameDataService tempBFrameDataService = SpringUtil.getBean(ITDTempBFrameDataService.class);
            SatInfoFeignService satInfoFeignService = SpringUtil.getBean(SatInfoFeignService.class);
            LocalDateTime now = LocalDateTime.now();
            while (tempFrameSyncConfig.getDateTime().isBefore(now)) {
                Long startTime =  DateUtil.getUnixTime(tempFrameSyncConfig.getDateTime());
                LocalDateTime dateTime = tempFrameSyncConfig.getDateTime().plusSeconds(tempFrameSyncConfig.getSec());
                log.info(" {}开始查询遥测帧 # {} ~ {}", tempFrameSyncConfig.getSatelliteIds(),tempFrameSyncConfig.getDateTime(),dateTime);
                Long endTime  = DateUtil.getUnixTime(dateTime);
                tempFrameSyncConfig.getSatelliteIds().forEach(satelliteId -> {
                    List<BFrameData> frameDataList = tempBFrameDataService.queryByTime(satelliteId,startTime,endTime);
                    if (CollectionUtil.isNotEmpty(frameDataList) ) {
                        if(tempFrameSyncConfig.isPush()){
                            pushData(satInfoFeignService,frameDataList,satelliteId);
                        }else{
                            pullData(Timestamp.valueOf(dateTime),frameDataList,satelliteId);
                        }
                    }
                });
                tempFrameSyncConfig.setDateTime(dateTime);
            }
        }
    }

    private void pullData(Timestamp frameInsertTime, List<BFrameData> frameDataList, Long satelliteId) {
        TelemetryParseConfig parseConfig = TelemetryParseConfig.builder()
                .telemetryPlanId(IdUtil.getSnowflakeNextId())
                .frameInsertTime(frameInsertTime)
                .skipDelayedPackage(false)
                .parseParam(Boolean.TRUE)
                .canFlag(Boolean.FALSE)
                .parseCustomizedParam(false)
                .sendToHealthCheckQueue(true)
                .pushByWebsocket(false)
                .dataTypeEnum(TelemetryParseConfig.DataTypeEnum.REALTIME)
                .build();
        frameDataList.forEach(frameData -> {
            try {
                TelemetryFrameDataMessage tcpData = new TelemetryFrameDataMessage(satelliteId, frameData.getData(), parseConfig);
                try {
                    BaseTelemetryFrame frameHandler = TelemetryFrameFactory.makeTelemetryFrame(tcpData);
                    /* 遥测帧解析 */
                    FrameUnpackResult frameUnpackResult = frameHandler.unpack();
                    if(ObjectUtil.isNotNull(frameUnpackResult)){
                        /* 遥测数据健康判读 */
                        HealthCheckConsumer.consume(frameHandler.makeHealthCheckMessageBO(frameUnpackResult));
                    }
                } catch (Exception e) {
                    log.error("遥测帧解析异常", e);
                }
            } catch (Exception e) {
                log.error("查询TD数据异常", e);
            }
            ThreadUtil.sleep(100);
        });
    }


    private  void pushData(SatInfoFeignService satInfoFeignService,List<BFrameData> frameDataList,Long satelliteId){
        frameDataList.forEach(frameData -> {
            String frameDataHEx = ByteUtil.toHex(frameData.getData());
            log.info("获取到遥测帧 {} ", frameDataHEx);
            try {
                satInfoFeignService.receiveTempFrame(TempSatelliteFrameData.make(satelliteId, frameDataHEx));
            } catch (Exception e) {
                log.error("查询TD数据异常",e);
            }
            ThreadUtil.sleep(1000);
        });
    }
}
