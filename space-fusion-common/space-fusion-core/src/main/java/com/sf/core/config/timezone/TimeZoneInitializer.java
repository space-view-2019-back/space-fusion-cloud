package com.sf.core.config.timezone;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.TimeZone;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-02-08
 **/
@Slf4j
@Component
public class TimeZoneInitializer implements ApplicationRunner {

    @Override
    public void run(ApplicationArguments args) throws Exception {
        // 设置JVM时区为UTC+8
        TimeZone.setDefault(TimeZone.getTimeZone("GMT+8"));
        log.info("已设置时区为UTC+8");
    }
}