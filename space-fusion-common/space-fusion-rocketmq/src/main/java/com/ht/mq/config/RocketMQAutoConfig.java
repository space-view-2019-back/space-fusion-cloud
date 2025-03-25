package com.ht.mq.config;

import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@Configuration
public class RocketMQAutoConfig {

    @Value("${spring.application.name}")
    private String producerGroup;

    @Bean
    public DefaultMQProducer defaultMQProducer(@Value("${rocketmq.name-server:}") String nameServer) {
        DefaultMQProducer producer = new DefaultMQProducer(producerGroup);
        producer.setNamesrvAddr(nameServer);
        return producer;
    }

}