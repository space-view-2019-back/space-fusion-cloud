package com.ht.cloud;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;


@SpringBootApplication
@EnableDiscoveryClient
public class SpaceFusionGatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(SpaceFusionGatewayApplication.class, args);
    }
}
