package com.ht.cloud.filter;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.reactor.context.SaReactorSyncHolder;
import cn.dev33.satoken.same.SaSameUtil;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.utils.CacheUtil;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.api.RequestApi;
import com.sf.core.model.enums.ResponseEnum;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.extern.slf4j.Slf4j;
import org.reactivestreams.Publisher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.core.io.buffer.DefaultDataBufferFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * 全局过滤器类，负责在Spring Cloud Gateway中处理HTTP请求和响应。
 * 该类实现了GlobalFilter和Ordered接口，用于修改ServerWebExchange的响应对象，将其替换成自定义的ResponseDecorator。
 * 主要功能包括检查响应头的Accept-Encoding以确定是否需要进行Gzip压缩，并在需要时对响应进行压缩处理。
 *
 * @program: sat-manager-cloud-per
 * @description: 网关过滤器
 * @auther: JiachengLai
 * @create: 2022-06-29
 **/
@Slf4j
@Component
public class RequestGlobalFilter implements GlobalFilter, Ordered {

    @Autowired
    private CacheUtil cacheUtil;

    private final String SATELLITE_ID = "satelliteId";
    private final String SATELLITE_IDS = "satelliteIds";
    // 限流阈值
    private static final int TIME_WINDOW = 1; // 秒

    /**
     * 过滤器方法，对请求进行处理。
     * 在这里我们修改了ServerWebExchange的响应对象，替换成自定义的ResponseDecorator。
     *
     * @param exchange ServerWebExchange对象，表示HTTP请求和响应的上下文
     * @param chain    GatewayFilterChain对象，用于调用下一个过滤器
     * @return Mono<Void>，表示异步处理的完成信号
     */
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        // 当前请求地址，包含微服务名
        String reqUrl = request.getPath().value();
        log.info("reqUrl:{}", reqUrl);
        RequestApi requestApi = cacheUtil.getCacheApi(reqUrl);
        if (ObjectUtil.isNull(requestApi)) {
            return forbidden(exchange, "异常地址", reqUrl);
        }
        String limitKey = String.format("limit_%s", reqUrl);
        switch (requestApi.getType()) {
            case SYSTEM_API -> {
                return forbidden(exchange, "非法访问API", reqUrl);
            }
            case OPEN_API, PUBLIC_API ->{
                try {
                    // 先 set 上下文，再调用 Sa-Token 同步 API，并在 finally 里清除上下文
                    SaReactorSyncHolder.setContext(exchange);
                    StpUtil.checkLogin();
                }catch (Exception e){
                    return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(CustomGatewayFilter.errorResponseAuth)));
                }finally {
                    SaReactorSyncHolder.clearContext();
                }
                // limitKey = SpaceFusionStpUtil.getLoginId()+ limitKey;
            }
        }

       // if(!validRequestLimit(limitKey)){
       //     return requestLimit(exchange,  limitKey);
       //  }

        // JSON内容错处理
        // if (requestApi.needValid()) {
        //     if(!MediaType.APPLICATION_JSON.includes(request.getHeaders().getContentType())){
        //         return forbidden(exchange, "异常参数", reqUrl);
        //     }
        //     /* 获取用户的权限 */
        //     List<String> permssionList = StpUtil.getPermissionList();
        //     // 鉴权
        //     return DataBufferUtils.join(request.getBody())
        //             .flatMap(dataBuffer -> {
        //                 // 将DataBuffer转换为字符串
        //                 String body = dataBuffer.toString(StandardCharsets.UTF_8);
        //                 // 释放DataBuffer
        //                 DataBufferUtils.release(dataBuffer);
        //                 JSONObject jsonObject = JSONObject.parseObject(body);
        //                 // 获取单个卫星ID或多个卫星ID,如前端乱传参数，以单星为主
        //                 List<String> satelliteIds = new ArrayList<>();
        //                 Optional.ofNullable(jsonObject.getString(SATELLITE_ID)).ifPresent(satelliteIds::add);
        //                 Optional.ofNullable(jsonObject.getJSONArray(SATELLITE_IDS)).ifPresent(array ->
        //                         array.forEach(id -> satelliteIds.add(id.toString()))
        //                 );
        //                 String apiUrl = reqUrl.substring(1);
        //                 // 构建权限校验的请求路径列表
        //                 List<String> permissionUrls = new ArrayList<>();
        //                 if (CollectionUtil.isEmpty(satelliteIds)) {
        //                     // 如果没有卫星ID，按普通接口权限校验
        //                     permissionUrls.add(apiUrl);
        //                 } else {
        //                     // 如果有卫星ID，按卫星ID进行权限校验
        //                     for (String satelliteId : satelliteIds) {
        //                         permissionUrls.add(apiUrl + StrUtil.C_SLASH + satelliteId);
        //                     }
        //                 }
        //                 // 校验请求路径是否有权限
        //                 for (String permissionUrl : permissionUrls) {
        //                     if (!permssionList.contains(permissionUrl)) {
        //                         return forbidden(exchange, "越权访问", permissionUrl);
        //                     }
        //                 }
        //                 // 重新创建一个新的DataBuffer
        //                 DataBuffer newDataBuffer = exchange.getResponse().bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        //                 // 继续执行过滤器链
        //                 return chain.filter(exchange.mutate().request(getRequest(newDataBuffer, request)).response(exchange.getResponse()).build());
        //             });
        // }
        // 如果请求没有请求体，直接继续执行过滤器链
        return chain.filter(exchange.mutate().response(getDecoratedResponse(exchange.getResponse(),limitKey)).build());
    }

    public boolean validRequestLimit(String redisKey) {
        if (cacheUtil.getRedisService().hasKey(redisKey)) {
            return false;
        }
        cacheUtil.getRedisService().set(redisKey, "1",TIME_WINDOW);
        return true;
    }

    // 设置响应状态为403 Forbidden，并终止过滤器链
    private Mono<Void> forbidden(ServerWebExchange exchange, String msgKey, String url) {
        // 设置响应状态为403 Forbidden，并终止过滤器链
        log.error("【{}】### {}", msgKey, url);
        return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(CustomGatewayFilter.errorResponse403)));
    }

    private Mono<Void> requestLimit(ServerWebExchange exchange,String url) {
        // 设置响应状态为403 Forbidden，并终止过滤器链
        log.error("请求限流 ### {}", url);
        return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(CustomGatewayFilter.errorResponseLimit)));
    }


    private ServerHttpRequestDecorator getRequest(DataBuffer newDataBuffer, ServerHttpRequest request) {
        return new ServerHttpRequestDecorator(request) {
            @Override
            public Flux<DataBuffer> getBody() {
                return Flux.just(newDataBuffer);
            }
        };
    }

    private   ServerHttpResponseDecorator getDecoratedResponse(ServerHttpResponse originalResponse,String redisKey){
      return   new ServerHttpResponseDecorator(originalResponse) {
            @Override
            @SuppressWarnings(value = "unchecked")
            public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                cacheUtil.getRedisService().del(redisKey);
                return super.writeWith(body);
            }
        };
    }


    /**
     * 指定过滤器的执行顺序。
     * 返回值越小，过滤器的优先级越高。
     *
     * @return 执行顺序值
     */
    @Override
    public int getOrder() {
        return -1000;
    }

}
