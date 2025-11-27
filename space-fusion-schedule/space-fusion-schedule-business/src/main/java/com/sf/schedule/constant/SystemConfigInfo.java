package com.sf.schedule.constant;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 获取配置信息类
 */
@Component
public class SystemConfigInfo {

    @Value("${spring.application.name}")
    private String applicationName;

    public String getApplicationName() {
        return applicationName;
    }

    public static SystemConfigInfo instance;

    @PostConstruct
    public void init() {
        instance = this;
    }


}
