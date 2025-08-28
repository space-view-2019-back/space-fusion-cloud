package com.ht.cloud.lifecycle;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.controller.CheckController;
import com.ht.cloud.service.IBFileHistoryService;
import com.ht.cloud.service.IDEnumerateService;
import com.ht.cloud.util.PythonHttpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;


@Component
@Slf4j
public class RunAtStart implements ApplicationRunner {

    @Autowired
    private IDEnumerateService enumerateService;

    @Autowired
    private IBFileHistoryService fileHistoryService;

    @Autowired
    private CheckController checkController;

    @Override
    public void run(ApplicationArguments args) {
        log.info(JacksonUtil.toJsonString(checkController.opencv()));
        log.info(JacksonUtil.toJsonString(checkController.gdal()));
        initPythonInfo();
    }

    private void initPythonInfo() {
        DEnumerate pythonApiEnum = enumerateService.lambdaQuery().eq(DEnumerate::getLabel, "PythonApiUrl").one();
        if (ObjectUtil.isNotEmpty(pythonApiEnum)) {
            PythonHttpUtil.initReqUrl(pythonApiEnum.getValue());
        }
    }

//    /**
//     * FTP 扫描下载文件
//     */
//    @Scheduled(cron = "0/30 * * * * ?")
//    public void scanFtpFile() {
//        fileHistoryService.scanFtpFile();
//    }

}
