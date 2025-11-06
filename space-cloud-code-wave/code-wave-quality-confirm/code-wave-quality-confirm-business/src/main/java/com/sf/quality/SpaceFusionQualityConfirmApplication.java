package com.sf.quality;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2021-03-15
 **/

@MapperScan("com.sf.quality.dao.mapper")
@EnableDiscoveryClient
@EnableFeignClients(basePackages = {"com.sf.api", "com.sf.quality.service.feign"})
@SpringBootApplication
@EnableScheduling
public class SpaceFusionQualityConfirmApplication {
    public static void main(String[] args) {
        SpringApplication.run(SpaceFusionQualityConfirmApplication.class, args);
    }
}
