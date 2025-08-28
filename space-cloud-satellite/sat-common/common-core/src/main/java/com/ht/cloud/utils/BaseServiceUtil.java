package com.ht.cloud.utils;

import com.ht.cloud.service.ICustomRedisService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * @program: sat-manager-cloud
 * @description: 用于调用Service与数据缓存
 * @author: JiachengLai
 * @create: 2021-03-19
 **/

@Component
public class BaseServiceUtil {
    /* 用于调用 @Autowired注入的参数 */
    public static BaseServiceUtil serviceUtil;

    @Autowired
    public ICustomRedisService customRedisService;

    @PostConstruct
    public void init() {
        serviceUtil = this;
    }

    public static ICustomRedisService getCustomRedisService() {
        return BaseServiceUtil.serviceUtil.customRedisService;
    }
}
