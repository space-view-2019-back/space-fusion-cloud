package com.ht.cloud.filter;


import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ResponseEnum;
import com.sf.core.utils.JacksonUtil;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
@Order(-2)
public class CustomGatewayFilter implements ErrorWebExceptionHandler {

    public static final byte[] errorResponse403 = JacksonUtil.toJsonString(CommonResponse.error403()).getBytes();
    private static final byte[] errorResponse404 = JacksonUtil.toJsonString(CommonResponse.error404()).getBytes();
    private static final byte[] errorResponse503 = JacksonUtil.toJsonString(CommonResponse.error503()).getBytes();
    private static final byte[] errorResponseDef = JacksonUtil.toJsonString(CommonResponse.validateError()).getBytes();
    public static final byte[] errorResponseLimit = JacksonUtil.toJsonString(CommonResponse.error(ResponseEnum.VALIDATE_FAILED, "请求次数超出限制")).getBytes();
    public static final byte[] errorResponseAuth = JacksonUtil.toJsonString(CommonResponse.error(ResponseEnum.UNAUTHORIZED, "TOKEN异常")).getBytes();

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        // 如果是 404 错误，则返回自定义 JSON 错误响应
        if (ex instanceof ResponseStatusException) {
            Integer httpStatus = ((ResponseStatusException) ex).getStatusCode().value();
            return handleError(exchange, httpStatus);
        }
        // 其他错误交给默认的处理器
        return Mono.error(ex);
    }

    private Mono<Void> handleError(ServerWebExchange exchange, Integer httpStatus) {
        // 自定义 404 错误返回的 JSON
        byte[] errorResponse = null;
        switch (ResponseEnum.getEnum(httpStatus)) {
            case FORBIDDEN -> errorResponse = errorResponse403;
            case NOT_FOUND -> errorResponse = errorResponse404;
            case SERVICE_UNAVAILABLE -> errorResponse = errorResponse503;
            default -> errorResponse = errorResponseDef;
        }
        exchange.getResponse().setStatusCode(HttpStatus.OK);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(errorResponse)));
    }

}
