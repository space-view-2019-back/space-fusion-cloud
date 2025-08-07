package com.sf.basic.config;

import com.ht.mq.service.impl.IRocketMQServiceImpl;
import com.sf.core.config.batis.BaseMybatisPlusConfig;
import com.sf.core.config.exception.GlobalExceptionHandler;
import com.sf.core.config.json.BaseJacksonConfig;
import com.sf.core.config.redis.BaseRedisConfig;
import com.sf.core.service.ResourceService;
import com.sf.core.service.impl.ResourceServiceServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@ComponentScan(basePackages = {"com.sf.core.config","com.sf.core.utils.auth"})
public class BasicConfig {

    @Bean
    public ResourceService resourceService() {
        return new ResourceServiceServiceImpl();
    }

    @Bean
    public GlobalExceptionHandler globalExceptionHandler() {
        return new GlobalExceptionHandler();
    }

    @Bean
    public IRocketMQServiceImpl rocketMQService() {
        return new IRocketMQServiceImpl();
    }

}