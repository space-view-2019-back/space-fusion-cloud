package com.sf.suite.thread;

import cn.hutool.core.util.ObjectUtil;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.ThreadUtil;
import com.sf.suite.constant.SfSuiteRedisGlobalConstant;
import com.sf.suite.factory.EventHandleThreadPoolSingleton;
import com.sf.suite.factory.EventPullThreadPoolSingleton;
import com.sf.suite.model.entity.BFmComputer;
import com.sf.suite.model.entity.RFmComputerUser;
import com.sf.suite.model.entity.SFmEventHandleQueue;
import com.sf.suite.model.entity.SFmHandleFileLogs;
import com.sf.suite.model.enums.FileHandleStatusEnum;
import com.sf.suite.service.ISFmEventHandleQueueService;
import com.sf.suite.service.ISFmHandleFileLogsService;
import com.sf.suite.util.ServiceUtil;
import lombok.extern.slf4j.Slf4j;


@Slf4j
public class EventHandleThread extends Thread {

    private SFmEventHandleQueue eventHandleQueue;
    private SFmHandleFileLogs fileLogs;


    public EventHandleThread(SFmEventHandleQueue eventHandleQueue) {
        this.eventHandleQueue =eventHandleQueue; // 使用并发队列
    }


    @Override
    public void run() {
        try{
            startHandle();
        } catch (Exception e) {
            if(ObjectUtil.isNotNull(fileLogs)){
                ServiceUtil.instance.getFmHandleFileLogsService().removeById(fileLogs.getId());
            }
            //如果发送异常，需要重新处理
            ThreadUtil.safeSleep(30*1000);
            EventHandleThreadPoolSingleton.getInstance().execute(this);
        }

    }
    private void startHandle() {
        BFmComputer fmComputer = ServiceUtil.instance.addComputer(eventHandleQueue.getEventDTO().getHostName());
        RFmComputerUser fmComputerUser = ServiceUtil.instance.addComputerUser(fmComputer,eventHandleQueue.getEventDTO().getUserName());
        fileLogs = eventHandleQueue.toLog(fmComputerUser);
        log.info("开始处理 {}",fileLogs.getFileName());
        ServiceUtil.instance.getFmHandleFileLogsService().save(fileLogs);
        if(fileLogs.isBigFile()){
            updateLog(FileHandleStatusEnum.FILE_TOO_LARGE);
        }else{
            //调用AI，进行文件分析

        }
        endHandle();
    }
    private void endHandle() {
        log.info("{} 处理结束 ,结果为：{}",fileLogs.getFileName(),fileLogs.getHandleStatus());
        switch (fileLogs.getHandleStatus()) {
            case FILE_TOO_LARGE,UPLOAD_COMPLETED_PENDING_CONFIRMATION -> {
                ServiceUtil.instance.getRedisService().convertAndSend(SfSuiteRedisGlobalConstant.TOPIC_SF_SUITE_FILE_MONITOR_RECEIVE,fileLogs.notifyJson());
            }
        }
        ServiceUtil.instance.getFmEventHandleQueueService().removeById(eventHandleQueue.getId());
        //数保存后，拉去下一个
        EventPullThreadPoolSingleton.getInstance().execute(new EventPullThread(1));
    }

    public void updateLog(FileHandleStatusEnum handleStatus) {
        fileLogs.setHandleStatus(handleStatus);
        ServiceUtil.instance.getFmHandleFileLogsService().lambdaUpdate()
                .eq(SFmHandleFileLogs::getId, fileLogs.getId())
                .set(SFmHandleFileLogs::getHandleStatus, fileLogs.getHandleStatus())
                .update();
    }
}
