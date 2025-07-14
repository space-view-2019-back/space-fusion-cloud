/*
package com.wfms.config.satoken;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.context.model.SaRequest;
import cn.dev33.satoken.filter.SaServletFilter;
import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaHttpMethod;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.router.SaRouterStaff;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.wfms.bo.CommonResponse;
import com.wfms.enums.ErrorResponseEnum;
import com.wfms.util.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Slf4j
@Configuration
public class SaTokenConfigure implements WebMvcConfigurer {

    */
/**
     * 注册 Sa-Token 拦截器打开注解鉴权功能
     *//*

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 注册 Sa-Token 拦截器打开注解鉴权功能
        registry.addInterceptor(new SaInterceptor(handle -> {
            // 如果是预检请求，则立即返回到前端
            SaRouter.match(SaHttpMethod.OPTIONS)
                    .free(r -> {
                        // do nothing
                    })
                    .back();
            // 指定一条 match 规则
            SaRouter.match("/**")
                    .notMatch(
                            "/user/loginByMobile", //手机接口
                            "/user/auth", //手机接口
                            "/workTime/testTime", //发送验证码
                            "/user/loginByToken", //手机接口
                            "/user/getDingLoginUrl", //手机接口
                            "/user/sendSmsCode", //发送验证码
                            "/doc.html",    //swaggerUI
                            "/webjars/**",
                            "/swagger-resources",
                            "/other/weatherInfo",
                            "/v2/api-docs/**"
                    )
                    .check(r -> {
                        StpUtil.checkLogin();
                    });        // 要执行的校验动作，可以写完整的 lambda 表达式

        })).addPathPatterns("/**");

    }

    */
/**
     * 注册Sa-Token全局过滤器
     *//*

    @Bean
    public SaServletFilter getSaServletFilter() {
        return new SaServletFilter()
                // 拦截地址
                .addInclude("/**")
                // 前置函数：在每次认证函数之前执行
                .setBeforeAuth(obj -> {
                    // 允许跨域
                    this.allowCors();
                    // 允许预检
                    this.allowOptions();
                })
                // 鉴权方法：每次访问进入
                .setAuth(obj -> {
                    */
/* 放行公开接口 *//*

                    SaRouter.match(
                                    "/user/loginByMobile", //手机接口
                                    "/user/sendSmsCode", //发送验证码
                                    "/workTime/testTime", //发送验证码
                                    "/user/auth", //手机接口
                                    "/user/loginByToken", //手机接口
                                    "/user/getDingLoginUrl", //手机接口
                                    "/doc.html",    //swaggerUI
                                    "/webjars/**",
                                    "/swagger-resources",
                                    "/other/weatherInfo",
                                    "/v2/api-docs/**"
                            )
                            .stop();
                    */
/* WebSocket鉴权 *//*

                    SaRouter.match("/socket/**", this::permitWebsocket);
                    */
/* 登录校验 -- 拦截所有路由 *//*

                    SaRouter.match("/**", r -> {
                        */
/* 检查用户登录状态 *//*

                        StpUtil.checkLogin();
                    });
                })
                // 异常处理方法：每次setAuth函数出现异常时进入，这里只能返回字符串，返回对象会被.toString()
                .setError(e -> {
                    log.error("sa-token错误：" + e.getMessage());
                    return JacksonUtil.toJsonString(CommonResponse.error(ErrorResponseEnum.UNAUTHORIZED, e.getMessage()));
                });
    }

    */
/**
     * 允许WebSocket放行
     *//*

    private void permitWebsocket(SaRouterStaff r) {
        SaRequest request = SaHolder.getRequest();
//        if (ObjectUtil.isNotNull(request.getHeader("Sec-WebSocket-Protocol"))) {
//            r.back();
//        }
        String[] urlSplits = request.getRequestPath().replace("/socket/", "").split("/");
        */
/* 校验前端WebSocket传参是否有两个，链接格式：url/uuid/token *//*

        if (urlSplits.length != 2) {
            r.back();
        }
        */
/* 校验token正确性 *//*

        Object loginId = StpUtil.getLoginIdByToken(urlSplits[1]);
        if (ObjectUtil.isNull(loginId)) {
            r.back();
        }
        r.stop();
    }

    */
/**
     * 允许跨域
     *//*

    private void allowCors() {
        // 获取origin
        String origin = SaHolder.getRequest().getHeader("Origin");
        origin = StrUtil.isEmpty(origin) ? "*" : origin;
        // 设置跨域响应头
        SaHolder.getResponse()
                // 允许指定域访问跨域资源
                .setHeader("Access-Control-Allow-Origin", origin)
                // 允许所有请求方式
                .setHeader("Access-Control-Allow-Methods", "POST, GET, OPTIONS, DELETE")
                // 有效时间
                .setHeader("Access-Control-Max-Age", "3600")
                // 允许的header参数
                .setHeader("Access-Control-Allow-Headers", "WfmsAuthorization,X-Custom-Header,accept, content-type,SystemTag")
                // 允许将详情请求暴露给页面
                .setHeader("Access-Control-Allow-Credentials", "true");
    }

    */
/**
     * 允许预检
     *//*

    private void allowOptions() {
        // 如果是预检请求，则立即返回到前端
        SaRouter.match(SaHttpMethod.OPTIONS)
                .free(r -> {
                    // do nothing
                })
                .back();
    }

}
*/
