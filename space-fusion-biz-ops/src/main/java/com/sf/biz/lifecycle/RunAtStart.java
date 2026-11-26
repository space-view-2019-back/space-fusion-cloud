package com.sf.biz.lifecycle;

import com.sf.biz.service.IErpCrawlService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;


@Slf4j
@Component
public class RunAtStart implements ApplicationRunner {

    @Autowired
    private IErpCrawlService erpCrawlService;

    /**
     * 上一轮ERP爬取未结束时跳过本次执行
     */
    private final AtomicBoolean erpCrawling = new AtomicBoolean(false);

    @Override
    public void run(ApplicationArguments args)  {
//        erpCrawlService.crawlAll();
    }

    /**
     * 脚本2：定时爬取ERP单据数据
     * 每小时执行一次，爬取入库成本调整单、采购入库单、采购申请单并入库
     */
    /*@Scheduled(cron = "0 0 * * * ?")
    public void crawlErpData() {
        if (!erpCrawling.compareAndSet(false, true)) {
            log.warn("上一轮ERP数据爬取尚未结束，本次跳过");
            return;
        }
        try {
            erpCrawlService.crawlAll();
        } catch (Exception e) {
            log.error("ERP数据爬取失败", e);
        } finally {
            erpCrawling.set(false);
        }
    }*/


}
