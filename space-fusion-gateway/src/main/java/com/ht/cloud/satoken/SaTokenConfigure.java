package com.ht.cloud.satoken;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.context.SaTokenContext;
import cn.dev33.satoken.context.SaTokenContextDefaultImpl;
import cn.dev33.satoken.context.model.SaRequest;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.fun.strategy.SaCorsHandleFunction;
import cn.dev33.satoken.reactor.filter.SaReactorFilter;
import cn.dev33.satoken.reactor.filter.SaTokenContextFilterForReactor;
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
import org.springframework.context.annotation.Primary;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * @program: sat-manager-cloud
 * @description: Sa-Token配置类
 * @author: JiachengLai
 * @create: 2022-06-10
 **/
@Slf4j
@Configuration
public class SaTokenConfigure {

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
                    // 标记来自前端的请求
                    this.forwardAcceptEncoding();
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
                    SaRouter.match("/socket/**", this::allowWebsocket);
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
       String authInfo =  request.getParam("auth");
        if (StrUtil.isBlank(authInfo)) {
            r.back();
        }
        /* 校验token正确性 */
        Object loginId = StpUtil.getLoginIdByToken(request.getParam("auth"));
        if (ObjectUtil.isNull(loginId)) {
            r.back();
        }
        r.stop();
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
