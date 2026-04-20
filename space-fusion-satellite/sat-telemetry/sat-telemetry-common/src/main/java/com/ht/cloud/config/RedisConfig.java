package com.ht.cloud.config;

import com.sf.core.config.redis.BaseRedisConfig;
import com.sf.mq.service.IRocketMQService;
import com.sf.mq.service.impl.IRocketMQServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @program: sat-manager-cloud
 * @description: Redis相关配置
 * @author: JiachengLai
 * @create: 2021-03-17
 **/
@Configuration
public class RedisConfig extends BaseRedisConfig {

    @Bean
    public IRocketMQServiceImpl rocketMQService() {
        return new IRocketMQServiceImpl();
    }

}
