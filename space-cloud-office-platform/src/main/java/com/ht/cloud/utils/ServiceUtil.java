package com.ht.cloud.utils;

import com.ht.cloud.thread.DingRobotNotifyThread;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.service.IRedisService;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Getter
@Component
public class ServiceUtil {

    /* 用于调用 @Autowired注入的参数 */
    public static ServiceUtil instance;

    @Autowired
    private IRedisService redisService;


    private Map<String,Long> meetingAudioFileMap = new HashMap<String,Long>();


    public String tempPath = "";
    public DingRobotNotifyThread dingRobotNotifyThread;

    @PostConstruct
    public void init() {
        instance = this;
        initTempPath();
        initDingRobotThread();
    }

    private void initDingRobotThread() {
        dingRobotNotifyThread = new DingRobotNotifyThread();
        VirtualThreadExecutorSingleton.getInstance().execute(dingRobotNotifyThread);
    }

    private void initTempPath() {
        try {
            File tempFile = File.createTempFile("test", ".dat");
            tempPath = tempFile.getParent() + File.separator;
            tempFile.deleteOnExit();
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }

}
