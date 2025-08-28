package com.ht.cloud.config;

import com.sf.core.config.exception.GlobalExceptionHandler;
import com.sf.core.service.ResourceService;
import com.sf.core.service.impl.ResourceServiceServiceImpl;
import com.sf.mq.service.IRocketMQService;
import com.sf.mq.service.impl.IRocketMQServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@ComponentScan(basePackages = {"com.sf.*.config", "com.sf.core.concurrent.rate"})
public class BasicConfig {

    @Bean
    public ResourceService resourceService() {
        return new ResourceServiceServiceImpl();
    }

    @Bean
    public IRocketMQService rocketMQService() {
        return new IRocketMQServiceImpl();
    }


    @Bean
    public GlobalExceptionHandler globalExceptionHandler() {
        return new GlobalExceptionHandler();
    }

}