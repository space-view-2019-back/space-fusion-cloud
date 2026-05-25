package com.ht.cloud.startup;

import com.ht.cloud.model.entity.BParamReport;
import com.ht.cloud.service.IBParamReportService;
import com.ht.cloud.thread.ParamReportGenerateThread;
import com.sf.core.utils.SpringUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


@Slf4j
@Order(999)
@Component
@ConditionalOnProperty(name = "startup.ParamDataPusher.enabled", havingValue = "true", matchIfMissing = true)
public class ParamReportPusher implements CommandLineRunner {

    /**
     * 单线程池，用于计算参数报表
     */
    public static final ExecutorService paramReportThreadPool = Executors.newSingleThreadExecutor();

    @Override
    public void run(String... args) {
        loadHandleParamReport();
        log.info("[参数推送]遥测推送线程加载完毕...");
    }

    private void loadHandleParamReport() {
        SpringUtil.getBean(IBParamReportService.class).loadHandleParamReport().forEach(ParamReportPusher::addParamReport);
    }

    public static void addParamReport(BParamReport paramReport){
        paramReportThreadPool.execute( new ParamReportGenerateThread(paramReport));
    }
}
