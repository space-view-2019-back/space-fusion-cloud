package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.model.entity.BProviderServiceNotify;
import com.ht.cloud.model.enums.hy.HuanYuApiEnum;
import com.ht.cloud.model.vo.zte.ZteGnssDataVo;
import com.ht.cloud.model.vo.zte.ZtePushConfig;
import com.ht.cloud.service.IBProviderServiceNotifyService;
import com.ht.cloud.utils.SatHttpUtil;
import com.sf.api.feign.SatBasicFeignService;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

@Slf4j
public class ZteParamPushThread extends Thread {

    private Queue<List<BPackageData>> dataQueue;

    @Getter
    private volatile boolean paused;

    private  ZtePushConfig ztePushConfig;

    private BProviderServiceNotify serviceNotify;

    public ZteParamPushThread() {
        this.dataQueue = new ConcurrentLinkedQueue<>(); // 使用并发队列
        initThread();
    }


    private void initThread() {
        String ztePushConfigEnum = SpringUtil.getBean(SatBasicFeignService.class).customDictGet(SatCustomDictGlobalConstant.ZTE_PUSH_CONFIG).getInfo();
        log.info("加载【ZTE】推送信息 {}", ztePushConfigEnum);
        ztePushConfig =   JacksonUtil.parseObject(ztePushConfigEnum, ZtePushConfig.class);
        this.serviceNotify = SpringUtil.getBean(IBProviderServiceNotifyService.class).lambdaQuery().eq(BProviderServiceNotify::getProviderId, 996L)
                .eq(BProviderServiceNotify::getFunCode, HuanYuApiEnum.ZTE_GNSS_PUSH.getFunCode()).one();
        log.info("加载【ZTE】推送信息 {}", JacksonUtil.toJsonString(serviceNotify));
    }

    public void addData(List<BPackageData> dataList) {
        Long satelliteId = dataList.getFirst().getBPackage().getSatelliteId();
        if (ztePushConfig.getSatId().equals(satelliteId)) {
            dataQueue.add(dataList); // 将数据加入队列
            resumeThread();
        }
    }

    private void pauseThread() {
        this.paused = true;
    }

    private void resumeThread() {
        this.paused = false;
        synchronized (this) {
            notify();
        }
    }

    @Override
    public void run() {
        while (true) {
            if (dataQueue.isEmpty()) {
                pauseThread();
            }
            while (!dataQueue.isEmpty()) {
                List<BPackageData> pollDataList = dataQueue.poll();
                try {
                    handlePackageData(pollDataList);
                } catch (Exception e) {
                    log.error("通知【ZTE】失败",e);
                }
            }
            if (paused) {
                synchronized (this) {
                    try {
                        wait();
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    private void handlePackageData(List<BPackageData> pollDataList) {
        pollDataList.stream().filter(item-> ztePushConfig.getPackageCode().equals(item.getBPackage().getPkgCode())
                        &&  item.getValid()
                        && ztePushConfig.getParamType().contains(item.getTypeEnum()))
                .forEach((packageData) -> {
                    ZteGnssDataVo zteGnssDataVo = new ZteGnssDataVo(ztePushConfig.getZteSatId());
                    packageData.getParamDataList().stream().filter(paramData -> ztePushConfig.getParamMap().containsKey(paramData.getParaCode()))
                            .forEach(paramData -> {
                        String zteParamCode =  ztePushConfig.getParamMap().get(paramData.getParaCode());
//                        String value = paramData.getParamValueDetail().contains("-")? paramData.getParamValueDetail(): String.format("%.6f",paramData.getParamValue());
                        String value = String.format("%.6f",paramData.getParamValue());
                        if("TMG0A028".equals(zteParamCode)) {
                            value = String.valueOf(paramData.getParamValue().intValue());
                        }
                        zteGnssDataVo.addData(zteParamCode, value);
                    });
                    if (CollectionUtil.isNotEmpty(zteGnssDataVo.getGnss())) {
                        try{
                            SatHttpUtil.execute(serviceNotify, zteGnssDataVo, null);
                        } catch (Exception e) {
                            log.error("ZTE GNSS 推送失败");
                        }
                    }
        });
    }

}
