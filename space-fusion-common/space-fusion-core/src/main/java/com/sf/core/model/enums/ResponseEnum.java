package com.sf.core.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ResponseEnum {

    OK(200, "OK"),
    FORBIDDEN(403, "权限不足"),
    NOT_FOUND(404, "资源不存在"),
    SERVICE_UNAVAILABLE(503, "服务异常"),
    WRONG_REQUEST_METHOD(500, "请求方式有误,请检查 GET/POST"),
    UNAUTHORIZED(20011, "用户未登录或登陆已过期,请重新登陆"),
    OPERATION_CONFIRM(50001, "二次确认"),
    VALIDATE_FAILED(90003, "参数校验失败"),
    UPDATE_FAILED(90004, "数据修改失败"),
    EXPIRE_PROCESS(40002, "流程非最新节点"),
    FAILED(99999, "其他错误");

    @JsonValue
    private final Integer code;

    private final String msg;

    @JsonCreator
    public static ResponseEnum getEnum(Integer code) {
        for (ResponseEnum ety : ResponseEnum.values()) {
            if (ety.getCode().equals(code)) {
                return ety;
            }
        }
        return null;
    }
}
