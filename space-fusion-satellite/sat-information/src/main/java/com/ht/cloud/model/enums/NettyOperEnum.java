package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;


@Getter
@AllArgsConstructor
public enum NettyOperEnum {

    START(1, "启动"),
    STOP(2, "停止"),
    RETSART(3, "重启");

    @EnumValue
    @JsonValue
    private Integer type;
    private String desc;

    @JsonCreator
    public static NettyOperEnum getEnum(Integer type) {
        NettyOperEnum[] enums = NettyOperEnum.values();
        for (NettyOperEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
