package com.ht.cloud.utils;


import com.ht.cloud.model.entity.BProvider;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.DingTalkLogEnum;

import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBTelemetryPlanService;

import com.sf.api.feign.SpaceFusionBasicFeignService;
import com.sf.core.service.IRedisService;
import com.sf.mq.service.IRocketMQService;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @program: sat_manager
 * @description: 用于调用Service层工具类
 * @author: JiachengLai
 * @create: 2020-09-02
 **/
@Data
@Slf4j
@Component
public class ServiceUtil {

    /* 用于调用 @Autowired注入的参数 */
    public static ServiceUtil instance;


    /*===================MQ 服务调用==========================*/
    @Autowired
    private IRocketMQService rocketMQService;

    @PostConstruct
    public void init() {
        instance = this;
    }

    @Value("${spring.profiles.active}")
    private String activeProfile;


}
