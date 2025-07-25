package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.dao.mapper.TDTempBFrameDataMapper;
import com.ht.cloud.model.bo.ParseDatConfig;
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

    private QuerySatelliteDTO satelliteDTO;

    public TempFrameDataSyncThread() {
        this.satelliteDTO = JacksonUtil.parseObject(SpringUtil.getBean(IDEnumerateService.class).getByLabel("TEMP_FRAME_DATA_SYNC").getValue(), QuerySatelliteDTO.class); // 使用并发队列
        initThread();
    }

    private void initThread() {
        /* 初始化如线程 */
        log.info("加入【数据爬取队列】==>> {}", satelliteDTO.getSatelliteId());
    }

    @Override
    public void run() {
        ITDTempBFrameDataService tempBFrameDataService = SpringUtil.getBean(ITDTempBFrameDataService.class);
        SatInfoFeignService satInfoFeignService = SpringUtil.getBean(SatInfoFeignService.class);
        BFrameData lastFrameData = null;
        while (true) {
            String frameDataHEx ="1ACFFC1DDD601016F4B602BA4E023A1D0D404CE0FA1D06D0F5003709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D7190618D73222A91849E3491B4AD70656312809D709772937E977295789F789578957895789576FBE8CD6F91D26D8E10B8E57EB589648964896489648A9D7095709D71A1F81D747DE05DE0FD3B7D619D767DF87D70DDFA9DFAED160D164DFAFD70AD50BD70AD70BD70AD5AAD64FD704D704DE5FDE42DE37D719DF01DF54DF53DF57D709D00DD18BD17CDFF5D704D70434D9CA09D727D709F4C15F09C409DC0E3808D709D709D709D709D709D709D709D709D3C15F09E50CD709D709D709D70128FED70FD012F8F4339CFB6388133C8C95ADD70B289FD70816D0D709D709D709D70128FED70FD50FBEE7D72D1F81D74FB29300EC137EC303D5FABFADD7284229873BDC188E33E6098403DD09FB0982098417F8163CA31521B604D5FABFDCD73D7F16874EDC188033E6098403DD09FDF67409871757899209F8ECFC09E818B16FD769D109D739D726D709D724D738D709F809FB09E509D709D72BF509F53BD50BD709D72CD60A3F09D609D709C62AF6379B3FD702D409340A63F1B7094E09CECA9109E409D7099F0ED548D7C4D709D709D709D709D709D709D709D709D709D7A17DA37DA37DA37DA37DA37DA37DA37DA37D09D7197DA33D09CFCAEC09E409D709DF0EAC2BD709D709D709D709D709D709D709D709D709D709D7817DA37DA37DA37DA37DA37DA37DA37DA37D09D7197DA3530D97FED709F408D709D71BDE09D709D705D70ED71A3609D719C1CA6D09D7099F09E609D001D4090F09DC0DD9FED709F202DB05DD01DC0EDC04D019D004C11AC31AC31DC607DA04DF0ED906DB04DA19C70FDA1BC61BD90DF7FED709C5F6DA059E08D709D709FA09D709D7090664BA78D3582009D76CD709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D709D3960909D71ED708D71CD71CD71ED71CC71F14DD5F0C07175B01225DD3BBD3100589D73AD709D741D0FA4ADAE309D709D709D709D709D709D709D709D709D7095FA37DA37DA37DA37DA37DA37DA37DA37DA3D709C7A37DE3D3110589D73AD709D701D0647F09D709D709D709D709D709D709D709D709D709D7095FA37DA37DA37DA37DA37DA37DA37DA37DA3D709C7A37D8BD3393789D718C71F132CD56F9A0BED09D9499C09ED09D0C9D3193789D732B394654977491B4AD70257352809D709772937A977295789F789578957895789576FBF9FD6F91E38DA22A51157EB32961BCC";
            log.info("获取到遥测帧 {} ", frameDataHEx);
            try {
                satInfoFeignService.receiveTempFrame(TempSatelliteFrameData.make(satelliteDTO.getSatelliteId(), frameDataHEx));
            } catch (Exception e) {
                log.error("查询TD数据异常",e);
            }
//                log.info("开始查询遥测帧 {} ", satelliteDTO.getSatelliteId());
//            BFrameData frameData = tempBFrameDataService.query(satelliteDTO.getSatelliteId());
//            if (
//                    ObjectUtil.isNull(lastFrameData)
//                    || (ObjectUtil.isNull(frameData)  && frameData.getSatelliteTime().equals(lastFrameData.getSatelliteTime()))
//            ) {
//                lastFrameData = frameData;
//                String frameDataHEx = ByteUtil.toHex(frameData.getData());
//                log.info("获取到遥测帧 {} ", frameDataHEx);
//                try {
//                    satInfoFeignService.receiveTempFrame(TempSatelliteFrameData.make(satelliteDTO.getSatelliteId(), frameDataHEx));
//                } catch (Exception e) {
//                    log.error("查询TD数据异常",e);
//                }
//
//            }
            ThreadUtil.sleep(1000);
        }
    }
}
