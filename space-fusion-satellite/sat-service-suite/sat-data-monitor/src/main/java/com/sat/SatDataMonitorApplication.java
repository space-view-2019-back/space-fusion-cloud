package com.sat;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class SatDataMonitorApplication {

    public static void main(String[] args) {
        SpringApplication.run(SatDataMonitorApplication.class, args);
    }

}
