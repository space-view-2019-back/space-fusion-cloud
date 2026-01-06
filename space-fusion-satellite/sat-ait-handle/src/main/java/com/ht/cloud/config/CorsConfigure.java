package com.ht.cloud.config;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.fun.strategy.SaCorsHandleFunction;
import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;


@Slf4j
@Configuration
public class CorsConfigure implements WebMvcConfigurer {

    /**
     * CORS 跨域处理策略
     */
    @Bean
    public SaCorsHandleFunction corsHandle() {
        return (req, res, sto) -> {
            String reqOrigin = SaHolder.getRequest().getHeader("Origin");
            String   origin = StrUtil.isNotEmpty(reqOrigin) ? reqOrigin : "*";;
            res
                    // 允许指定域访问跨域资源
                    .setHeader("Access-Control-Allow-Origin", origin)
                    // 允许所有请求方式
                    .setHeader("Access-Control-Allow-Methods", "POST, GET, OPTIONS")
                    // 有效时间
                    .setHeader("Access-Control-Max-Age", "3600")
                    // 允许的header参数
                    .setHeader("Access-Control-Allow-Headers", "Authorization,X-Custom-Header,accept, content-type,cache-control,x-requested-with")
                    // 允许将详情请求暴露给页面
                    .setHeader("Access-Control-Allow-Credentials", "true");
            // 如果是预检请求，则立即返回到前端
//            SaRouter.match(SaHttpMethod.OPTIONS)
//                    .free(r -> System.out.println("--------OPTIONS预检请求，不做处理"))
//                    .back();
        };
    }

}
