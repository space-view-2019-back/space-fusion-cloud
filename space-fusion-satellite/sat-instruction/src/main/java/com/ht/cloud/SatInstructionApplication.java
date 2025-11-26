package com.ht.cloud;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2021-04-25
 **/


@EnableDiscoveryClient
@EnableFeignClients(basePackages = {"com.ht.cloud.service.feign", "com.sf.api.feign"})
@SpringBootApplication
public class SatInstructionApplication {
    public static void main(String[] args) {
        SpringApplication.run(SatInstructionApplication.class, args);
    }
}
