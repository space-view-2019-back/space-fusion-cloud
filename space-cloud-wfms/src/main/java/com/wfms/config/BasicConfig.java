package com.wfms.config;

import com.ht.mq.service.impl.IRocketMQServiceImpl;
import com.sf.core.config.exception.GlobalExceptionHandler;
import com.sf.core.service.ResourceService;
import com.sf.core.service.impl.ResourceServiceServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BasicConfig {
    @Bean
    public IRocketMQServiceImpl rocketMQService() {
        return new IRocketMQServiceImpl();
    }

}