package com.sf.biz.config;

import com.sf.core.config.exception.GlobalExceptionHandler;
import com.sf.core.service.ResourceService;
import com.sf.core.service.impl.ResourceServiceServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@ComponentScan(basePackages = {"com.sf.core.config","com.sf.core.utils.auth", "com.sf.api.*"})
public class BasicConfig {

    @Bean
    public ResourceService resourceService() {
        return new ResourceServiceServiceImpl();
    }

    @Bean
    public GlobalExceptionHandler globalExceptionHandler() {
        return new GlobalExceptionHandler();
    }

}