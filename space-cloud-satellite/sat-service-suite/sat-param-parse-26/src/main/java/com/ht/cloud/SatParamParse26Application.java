package com.ht.cloud;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;


@ConfigurationPropertiesScan("com.ht.cloud.config.properties")
@EnableConfigurationProperties
@EnableDiscoveryClient
@SpringBootApplication
public class SatParamParse26Application {
    public static void main(String[] args) {
        SpringApplication.run(SatParamParse26Application.class, args);
    }
}
