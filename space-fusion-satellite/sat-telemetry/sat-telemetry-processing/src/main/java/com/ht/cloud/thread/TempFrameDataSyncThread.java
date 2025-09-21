package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.dao.mapper.TDTempBFrameDataMapper;
import com.ht.cloud.model.bo.ParseDatConfig;
import com.ht.cloud.model.bo.TempFrameSyncConfig;
import com.ht.cloud.model.bo.TempSatelliteFrameData;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.BFrameData;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.service.IBPackageService;
import com.ht.cloud.service.IDEnumerateService;
import com.ht.cloud.service.ITDTempBFrameDataService;
import com.ht.cloud.service.feign.SatInfoFeignService;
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
        initThread();
    }

    private void initThread() {
        /* 初始化如线程 */
        log.info("加入【数据爬取队列】==>> {}", tempFrameSyncConfig.getSatelliteId());
    }

    @Override
    public void run() {
        ITDTempBFrameDataService tempBFrameDataService = SpringUtil.getBean(ITDTempBFrameDataService.class);
        SatInfoFeignService satInfoFeignService = SpringUtil.getBean(SatInfoFeignService.class);
        while (true) {
            Long startTime =  DateUtil.getUnixTime(tempFrameSyncConfig.getDateTime());
            LocalDateTime dateTime = tempFrameSyncConfig.getDateTime().plusSeconds(tempFrameSyncConfig.getSec());
            log.info(" {}开始查询遥测帧 # {} ~ {}", tempFrameSyncConfig.getSatelliteId(),tempFrameSyncConfig.getDateTime(),dateTime);
            tempFrameSyncConfig.setDateTime(dateTime);
            Long endTime  = DateUtil.getUnixTime(tempFrameSyncConfig.getDateTime());
            List<BFrameData> frameDataList = tempBFrameDataService.queryByTime(tempFrameSyncConfig.getSatelliteId(),startTime,endTime);
            if (CollectionUtil.isNotEmpty(frameDataList) ) {
                frameDataList.forEach(frameData -> {
                    String frameDataHEx = ByteUtil.toHex(frameData.getData());
                    log.info("获取到遥测帧 {} ", frameDataHEx);
                    try {
                        satInfoFeignService.receiveTempFrame(TempSatelliteFrameData.make(tempFrameSyncConfig.getSatelliteId(), frameDataHEx));
                    } catch (Exception e) {
                        log.error("查询TD数据异常",e);
                    }
                    ThreadUtil.sleep(1000);
                });
            }else {
                ThreadUtil.sleep(200);
            }
        }
    }
}
