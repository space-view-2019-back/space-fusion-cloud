package com.wfms.config;

import com.sf.mq.service.impl.IRocketMQServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BasicConfig {
    @Bean
    public IRocketMQServiceImpl rocketMQService() {
        return new IRocketMQServiceImpl();
    }

}