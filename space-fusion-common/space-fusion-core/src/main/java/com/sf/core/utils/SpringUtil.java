package com.sf.core.utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2023-10-20
 **/
@Slf4j
@Order(Integer.MIN_VALUE)
@Component
public class SpringUtil extends cn.hutool.extra.spring.SpringUtil {

    static {
        log.info("SpringUtil初始化完成！");
    }
}
