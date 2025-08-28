package com.ht.cloud.thread;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.thread.ThreadUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.entity.BAisHistory;
import com.ht.cloud.model.entity.RAisPushHistory;
import com.ht.cloud.model.enums.AisPushStatusEnum;
import com.ht.cloud.utils.AisExtractUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.utils.HWOBSUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;


@Slf4j
public class AisCxwPushThread extends Thread {
    private File cxyAisFile;
    private RAisPushHistory aisPushHistory;
    private Integer pushCount;

    public AisCxwPushThread(RAisPushHistory aisPushHistory) {
        super("船讯网AIS推送#" + FileUtil.getName(aisPushHistory.getPushObsPath()));
        log.info("添加推送线程：{}", getName());
        String tempPath = ServiceUtil.instance.getTempPath() + FileUtil.getName(aisPushHistory.getPushObsPath());
        HWOBSUtil.multipartDownload(SatSystemGlobalConstant.AIS_BUCKET_NAME, aisPushHistory.getPushObsPath(), tempPath);
        this.cxyAisFile = new File(tempPath);
        this.aisPushHistory = aisPushHistory;
        this.pushCount = aisPushHistory.getPushCount();
    }

    @Override
    public void run() {
        if (!cxyAisFile.exists() || cxyAisFile.length() < 100) {
            log.error("【{}】无可以推送数据", getName());
            return;
        }
        aisPushHistory.setExpHandle(Boolean.FALSE);
        List<String> dataList = FileUtil.readUtf8Lines(cxyAisFile);
        log.info("{} 收到AIS报文数据 {} 条", getName(), dataList.size());
        AtomicInteger pushTotalAtomic = new AtomicInteger(aisPushHistory.getPushStartIdx());
        Map<Integer, AtomicInteger> msgTotalMap = ObjectUtil.isNotNull(aisPushHistory.getPushDetail()) ? JacksonUtil.jsonToMap(aisPushHistory.getPushDetail(), Integer.class, AtomicInteger.class) : AisExtractUtil.transCxwAisTotalMap();
        pushAisData(pushTotalAtomic, msgTotalMap, dataList);
        updatePushInfo(pushTotalAtomic, msgTotalMap);
        if (!aisPushHistory.getExpHandle()) {
            aisPushHistory.setPushStatus(AisPushStatusEnum.SUCCESS);
            aisPushHistory.appendDesc("推送完成");
            log.info("{} 推送完成", getName());
        }
        ServiceUtil.instance.getAisPushHistoryService().updateById(aisPushHistory);
        cxyAisFile.delete();
    }

    private void pushAisData(AtomicInteger pushTotalAtomic, Map<Integer, AtomicInteger> msgTotalMap, List<String> dataList) {
        try {
            pushAisDataIng(pushTotalAtomic, msgTotalMap, dataList);
        } catch (Exception e) {
            log.error(cxyAisFile.getName() + "!!!!网络异常，推送中断", e);
            aisPushHistory.setPushStatus(AisPushStatusEnum.FAIL);
            aisPushHistory.appendDesc("网络异常，推送中断");
            aisPushHistory.setExpHandle(Boolean.TRUE);
            ThreadUtil.safeSleep(1000 * 10);
            pushAisData(pushTotalAtomic, msgTotalMap, dataList);
        }
    }

    private void pushAisDataIng(AtomicInteger pushTotalAtomic, Map<Integer, AtomicInteger> msgTotalMap, List<String> dataList) {
        int starIdx = pushTotalAtomic.get();
        LocalDateTime now = LocalDateTime.now();
        aisPushHistory.setPushStatus(AisPushStatusEnum.HANDLE);
        aisPushHistory.appendDesc("开始推送");
        aisPushHistory.setPushTime(now);
        log.info("{} 开始推送,开始下标 {}", getName(), starIdx);
        ServiceUtil.instance.getAisPushHistoryService().updateById(aisPushHistory);
        ServiceUtil.instance.getAisHistoryService().lambdaUpdate().set(BAisHistory::getLastPushTime, now).eq(BAisHistory::getId, aisPushHistory.getHistoryId()).update();

        for (int idx = starIdx; idx < dataList.size(); idx++) {
            String data = dataList.get(idx);
            int msgComIdx = data.indexOf(StrUtil.COMMA);
            Integer msgType = Integer.valueOf(data.substring(0, msgComIdx));
            ServiceUtil.instance.getCxwNettyClient().sendData(data.substring(msgComIdx + 1) + StrUtil.CRLF);
            pushTotalAtomic.incrementAndGet();
            msgTotalMap.get(msgType).incrementAndGet();
            // 每1000条更新一次，避免异常重启丢失大量数据
            if (pushTotalAtomic.get() % 1000 == 0) {
                log.info("{} 推送中", getName());
                updatePushInfo(pushTotalAtomic, msgTotalMap);
                ServiceUtil.instance.getAisPushHistoryService().lambdaUpdate()
                        .eq(RAisPushHistory::getId, aisPushHistory.getId())
                        .set(RAisPushHistory::getPushDetail, aisPushHistory.getPushDetail())
                        .set(RAisPushHistory::getPushCount, aisPushHistory.getPushCount())
                        .set(RAisPushHistory::getPushEndIdx, aisPushHistory.getPushEndIdx())
                        .update();
            }
        }
    }

    private void updatePushInfo(AtomicInteger pushTotalAtomic, Map<Integer, AtomicInteger> msgTotalMap) {
        aisPushHistory.setPushDetail(JacksonUtil.toJsonString(msgTotalMap));
        aisPushHistory.setPushEndIdx(pushTotalAtomic.get());
        aisPushHistory.setPushCount(pushCount + aisPushHistory.getPushEndIdx() - aisPushHistory.getPushStartIdx());
    }
}
