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
@Schema(enumAsRef = true)
@ToString
public enum FileParseFlagEnum {

    WAIT(0, "未解析"),
    ING(1, "解析中"),
    SUCCESS(2, "解析成功"),
    FAIL(3, "解析失败");

    @EnumValue
    @JsonValue
    private Integer type;
    private String desc;

    @JsonCreator
    public static FileParseFlagEnum getEnum(Integer type) {
        FileParseFlagEnum[] enums = FileParseFlagEnum.values();
        for (FileParseFlagEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return WAIT;
    }
}
