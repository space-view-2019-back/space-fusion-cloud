package com.ht.cloud.satoken;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.context.model.SaRequest;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.fun.strategy.SaCorsHandleFunction;
import cn.dev33.satoken.reactor.filter.SaReactorFilter;
import cn.dev33.satoken.router.SaHttpMethod;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.router.SaRouterStaff;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ResponseEnum;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;


@Slf4j
@Configuration
public class CorsConfigure implements WebMvcConfigurer {

    @Value("${spring.profiles.active}")
    private String activeProfile;

    /**
     * CORS 跨域处理策略
     */
    @Bean
    public SaCorsHandleFunction corsHandle() {
        return (req, res, sto) -> {
            String reqOrigin = SaHolder.getRequest().getHeader("Origin");
            String origin = "";
            // 设置允许跨域的域名
            if ("sat".equals(activeProfile)) {
                origin = reqOrigin;
                // 来源为空，或不在名单内，需要拒绝掉请求
//                if (StrUtil.isNotBlank(reqOrigin) && reqOrigin.contains(".qxsjcloud.com")) {
//                    origin = reqOrigin;
//                }
                // 商密网过滤配置
            } else

                if ("sm".equals(activeProfile)) {
                // 来源为空，或不在名单内，需要拒绝掉请求
                if (StrUtil.isNotBlank(reqOrigin)
                        && (reqOrigin.contains(".qxsjcloud.com") || reqOrigin.contains("10.67.194.2"))) {
                    origin = reqOrigin;
                }
            } else {
                // 测试环境和开发环境直接放开，这里不可以直接用*，Chrome不允许
                origin = StrUtil.isNotEmpty(reqOrigin) ? reqOrigin : "*";
            }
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
