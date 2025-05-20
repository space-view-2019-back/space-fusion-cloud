package com.ht.cloud.satoken;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.context.model.SaRequest;
import cn.dev33.satoken.exception.NotPermissionException;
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

/**
 * @program: sat-manager-cloud
 * @description: Sa-Token配置类
 * @author: JiachengLai
 * @create: 2022-06-10
 **/
@Slf4j
@Configuration
public class SaTokenConfigure {

    @Value("${spring.profiles.active}")
    private String activeProfile;

    /**
     * 注册Sa-Token全局过滤器
     */
    @Bean
    public SaReactorFilter getSaReactorFilter() {
        return new SaReactorFilter()
                // 拦截地址
                .addInclude("/**")
                // 前置函数：在每次认证函数之前执行
                .setBeforeAuth(obj -> {
                    // 允许跨域
                    this.allowCors();
                    // 标记来自前端的请求
                    this.forwardAcceptEncoding();
                    // 允许预检
                    this.allowOptions();
                })
                // 鉴权方法：每次访问进入
                .setAuth(obj -> {
                    // 设置一些安全响应头
                    SaHolder.getResponse()
                            // 服务器名称
                            .setServer("sat-manager-cloud")
                            // 是否可以在iframe显示视图： DENY=不可以 | SAMEORIGIN=同域下可以 | ALLOW-FROM uri=指定域名下可以
                            .setHeader("X-Frame-Options", "SAMEORIGIN")
                            // 是否启用浏览器默认XSS防护： 0=禁用 | 1=启用 | 1; mode=block 启用, 并在检查到XSS攻击时，停止渲染页面
                            .setHeader("X-XSS-Protection", "1; mode=block")
                            // 禁用浏览器内容嗅探
                            .setHeader("X-Content-Type-Options", "nosniff")
                    ;
                    /* WebSocket鉴权 */
                    SaRouter.match("/infoWebSocket/**", this::allowWebsocket);
                })
                // 异常处理方法：每次setAuth函数出现异常时进入，这里只能返回字符串，返回对象会被.toString()
                .setError(e -> {
                    log.error("{} sa-token错误：{}", e.getClass().getName(), e.getMessage());
                    if (e instanceof NotPermissionException) {
                        return JacksonUtil.toJsonString(CommonResponse.error(ResponseEnum.FORBIDDEN, e.getMessage()));
                    }
                    return JacksonUtil.toJsonString(CommonResponse.error(ResponseEnum.UNAUTHORIZED, e.getMessage()));
                });
    }

    /**
     * 允许WebSocket放行
     */
    private void allowWebsocket(SaRouterStaff r) {
        SaRequest request = SaHolder.getRequest();
        if (ObjectUtil.isNotNull(request.getHeader("Sec-WebSocket-Protocol"))) {
            r.back();
        }

        String[] urlSplits = request.getRequestPath().replace("/infoWebSocket/", "").split("/");
        /* 校验前端WebSocket传参是否有两个，链接格式：url/uuid/token */
        if (urlSplits.length != 2) {
            r.back();
        }
        /* 校验token正确性 */
        Object loginId = StpUtil.getLoginIdByToken(urlSplits[1]);
        if (ObjectUtil.isNull(loginId)) {
            r.back();
        }
        r.stop();
    }

    /**
     * 允许跨域
     */
    private void allowCors() {
        String reqOrigin = SaHolder.getRequest().getHeader("Origin");
        String origin = "";
        // 设置允许跨域的域名
        if ("prod".equals(activeProfile)) {
            // 来源为空，或不在名单内，需要拒绝掉请求
            if (StrUtil.isNotBlank(reqOrigin) && reqOrigin.contains(".qxsjcloud.com")) {
                origin = reqOrigin;
            }
            // 商密网过滤配置
        } else if ("sm".equals(activeProfile)) {
            // 来源为空，或不在名单内，需要拒绝掉请求
            if (StrUtil.isNotBlank(reqOrigin)
                    && (reqOrigin.contains(".qxsjcloud.com") || reqOrigin.contains("10.67.194.2"))) {
                origin = reqOrigin;
            }
        } else {
            // 测试环境和开发环境直接放开，这里不可以直接用*，Chrome不允许
            origin = StrUtil.isNotEmpty(reqOrigin) ? reqOrigin : "*";
        }
        // 设置跨域响应头
        SaHolder.getResponse()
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
    }

    /**
     * 标记来自前端的请求
     */
    private void forwardAcceptEncoding() {
        SaHolder.getResponse().setHeader("Accept-Encoding", SaHolder.getRequest().getHeader("Accept-Encoding"));
    }

    /**
     * 允许预检
     */
    private void allowOptions() {
        // 如果是预检请求，则立即返回到前端
        SaRouter.match(SaHttpMethod.OPTIONS)
                .free(r -> {
                    // do nothing
                })
                .back();
    }
}
