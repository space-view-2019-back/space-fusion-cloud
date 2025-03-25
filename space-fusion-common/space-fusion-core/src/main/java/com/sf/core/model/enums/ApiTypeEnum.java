package com.sf.core.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ApiTypeEnum {

    /**
     * 系统内部API，只允许系统间相互调用
     */
    SYSTEM_API(0),

    /**
     * 白名单接口，不鉴权可以调用
     */
    WHITE_API(1),

    /**
     * 对外开放接口，需登录鉴权
     */
    OPEN_API(2),

    /**
     * 公用接口，登录不授权可以访问
     */
    PUBLIC_API(3),

    /**
     * socket 地址，无需处理
     */
    SOCKET_API(4),
    ;

    @EnumValue
    @JsonValue
    private final Integer type;


    @JsonCreator
    public static ApiTypeEnum getEnum(Integer type) {
        ApiTypeEnum[] enums = ApiTypeEnum.values();
        for (ApiTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
