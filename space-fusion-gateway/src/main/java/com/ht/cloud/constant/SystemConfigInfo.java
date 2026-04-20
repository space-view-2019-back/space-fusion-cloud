package com.ht.cloud.constant;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 获取配置信息类
 */
@Component
public class SystemConfigInfo {

    @Value("${use.application.environment:#{null}}")
    private String applicationEnvironment; // 可以为 null

    public String getApplicationEnvironment() {
        return applicationEnvironment;
    }

    public static SystemConfigInfo instance;

    @PostConstruct
    public void init() {
        instance = this;
    }


}
