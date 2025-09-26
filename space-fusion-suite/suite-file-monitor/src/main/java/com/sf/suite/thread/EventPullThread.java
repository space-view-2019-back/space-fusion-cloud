package com.sf.suite.thread;


import com.sf.core.utils.JacksonUtil;
import com.sf.suite.constant.SfSuiteRedisGlobalConstant;
import com.sf.suite.model.dto.FileHandleEventDTO;
import com.sf.suite.util.ServiceUtil;
import lombok.extern.slf4j.Slf4j;


@Slf4j
public class EventPullThread extends Thread {

    private Integer pushSize;

    public EventPullThread(Integer pushSize) {
        this.pushSize = pushSize;
        log.info("文件扫描线程触发，需要文件数量 {}",pushSize);
    }

    @Override
    public void run() {
        ServiceUtil.instance.getRedisService().incr(SfSuiteRedisGlobalConstant.SF_SUITE_FILE_MONITOR_HANDLE_COUNT, pushSize);
        ServiceUtil.instance.getFmEventHandleQueueService().lambdaQuery()
                .last(String.format(" limit %s",pushSize))
                .list().forEach(item->{
                    FileHandleEventDTO eventDTO = JacksonUtil.parseObject(item.getHandleJson(),FileHandleEventDTO.class);
                    log.info("添加待处理文件至线程队列 {}#{}",item.getId(),eventDTO.getFileInfo().getFilePath());
        });
    }
}
