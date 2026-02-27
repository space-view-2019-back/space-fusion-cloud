package com.wfms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;


@EnableDiscoveryClient
@EnableFeignClients
@EnableScheduling
@ConfigurationPropertiesScan("com.wfms.properties")
@EnableConfigurationProperties
@SpringBootApplication(scanBasePackages = {"com.wfms", "com.sf.core.service", "com.sf.core.utils"})
public class SpaceFunsionWfmsApplication {

    public static void main(String[] args) {
        SpringApplication.run(SpaceFunsionWfmsApplication.class, args);
    }

}
