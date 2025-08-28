package com.ht.cloud.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum FileParseFlagEnum {

    WAIT(0, "未解析"),
    ING(1, "解析中"),
    SUCCESS(2, "解析成功"),
    FAIL(3, "解析失败");

    private Integer type;
    private String desc;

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
