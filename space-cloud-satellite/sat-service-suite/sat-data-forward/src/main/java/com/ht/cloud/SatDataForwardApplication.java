package com.ht.cloud;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;


@SpringBootApplication
@EnableScheduling
public class SatDataForwardApplication {
    public static void main(String[] args) {
        System.setProperty("java.net.preferIPv4Stack", "true");// 只使用IPV4
        SpringApplication.run(SatDataForwardApplication.class, args);
    }
}
