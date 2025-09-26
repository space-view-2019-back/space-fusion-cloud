package com.sf.suite.config;

import com.sf.core.service.IRedisService;
import com.sf.suite.constant.SfSuiteRedisGlobalConstant;
import com.sf.suite.factory.EventPullThreadPoolSingleton;
import com.sf.suite.model.dto.FileHandleEventDTO;
import com.sf.suite.service.ISFmEventHandleQueueService;
import com.sf.suite.thread.EventPullThread;
import com.sf.suite.util.ServiceUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class FileMonitorHandleMessageReceiver {

    @Autowired
    private ISFmEventHandleQueueService fmEventHandleQueueService;

    @Autowired
    private IRedisService redisService;

    public void receiveMessage(FileHandleEventDTO eventDTO, String channel) {
        //这里收到python的请求处理事件后，先入库
        fmEventHandleQueueService.save(eventDTO.transEty());
       long incrVal = ServiceUtil.instance.getRedisService().incr(SfSuiteRedisGlobalConstant.SF_SUITE_FILE_MONITOR_HANDLE_COUNT, 1);
       if(incrVal <= 10) {
           //数保存后，拉去下一个
           EventPullThreadPoolSingleton.getInstance().execute(new EventPullThread(1));
       }
    }

}
