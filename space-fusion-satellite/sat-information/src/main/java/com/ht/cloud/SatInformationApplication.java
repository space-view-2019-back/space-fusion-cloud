package com.ht.cloud;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableDiscoveryClient
@SpringBootApplication
@EnableFeignClients(basePackages = {"com.ht.cloud.service.feign", "com.sf.api.feign"})
@EnableScheduling
public class SatInformationApplication {
    public static void main(String[] args) {
        SpringApplication.run(SatInformationApplication.class, args);
    }
}
