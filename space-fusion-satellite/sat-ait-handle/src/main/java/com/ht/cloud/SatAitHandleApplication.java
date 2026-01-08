package com.ht.cloud;

import com.alibaba.cloud.nacos.discovery.NacosDiscoveryAutoConfiguration;
import com.alibaba.cloud.nacos.discovery.NacosDiscoveryClientConfiguration;
import com.alibaba.cloud.nacos.discovery.configclient.NacosConfigServerAutoConfiguration;
import com.alibaba.cloud.nacos.registry.NacosServiceRegistryAutoConfiguration;
import com.ht.cloud.config.RedisConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.scheduling.annotation.EnableScheduling;


@SpringBootApplication(exclude = {
        NacosDiscoveryAutoConfiguration.class,
        NacosConfigServerAutoConfiguration.class,
        NacosServiceRegistryAutoConfiguration.class,
        NacosDiscoveryClientConfiguration.class,
})
@EnableScheduling
public class SatAitHandleApplication {
    public static void main(String[] args) {
        SpringApplication.run(SatAitHandleApplication.class, args);
    }
}
