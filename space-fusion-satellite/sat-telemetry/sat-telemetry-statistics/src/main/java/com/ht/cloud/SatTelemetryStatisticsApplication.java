package com.ht.cloud;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2021-03-15
 **/
@EnableDiscoveryClient
@EnableFeignClients(basePackages = {"com.ht.cloud.service.feign", "com.sf.api.feign"})
@SpringBootApplication
public class SatTelemetryStatisticsApplication {
    public static void main(String[] args) {
        SpringApplication.run(SatTelemetryStatisticsApplication.class, args);
    }
}
