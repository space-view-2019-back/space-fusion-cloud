package com.ht.cloud.util;

import com.ht.cloud.service.*;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.opencv.core.Core;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;

/**
 * @program: sat-manager-cloud
 * @description: 用于调用Service与数据缓存
 * @author: JiachengLai
 * @create: 2021-03-19
 **/

@Slf4j
@Component
public class ServiceUtil {
    /* 用于调用 @Autowired注入的参数 */
    public static ServiceUtil instance;

    @Autowired
    public IRedisService redisService;

    @Autowired
    public IBStationService stationService;

    @Autowired
    public IDEnumerateService enumerateService;

    @Autowired
    public IBTaskDataService taskDataService;

    @Autowired
    public RocketMQService rocketMQService;

    public String tempPath = "";

    @PostConstruct
    public void init() {
        instance = this;
        initTempPath();
    }

    private void initTempPath() {
        try {
            File tempFile = File.createTempFile("test", ".dat");
            tempPath = tempFile.getParent();
            tempFile.deleteOnExit();
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
    }

    public static IRedisService getRedisService() {
        return ServiceUtil.instance.redisService;
    }

    public static IDEnumerateService getEnumerateService() {
        return ServiceUtil.instance.enumerateService;
    }

    public static void loadOpencv() {
        /*打印java.library.path，用于opencv 构建镜像*/
        log.info("library==>>>>>>>>>>{}", System.getProperty("java.library.path"));
        System.loadLibrary(Core.NATIVE_LIBRARY_NAME);
    }
}
