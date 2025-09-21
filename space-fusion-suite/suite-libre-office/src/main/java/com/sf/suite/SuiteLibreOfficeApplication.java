package com.sf.suite;

import com.alibaba.druid.spring.boot3.autoconfigure.DruidDataSourceAutoConfigure;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;


@EnableDiscoveryClient
@EnableScheduling
@SpringBootApplication(
        exclude = {
                DruidDataSourceAutoConfigure.class,
                HibernateJpaAutoConfiguration.class
        }
)
public class SuiteLibreOfficeApplication {
    public static void main(String[] args) {
        SpringApplication.run(SuiteLibreOfficeApplication.class, args);
    }
}
