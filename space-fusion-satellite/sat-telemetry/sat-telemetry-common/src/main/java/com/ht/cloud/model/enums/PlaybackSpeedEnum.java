package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;


@Getter
@AllArgsConstructor
public enum PlaybackSpeedEnum {


    ONE(1, 1024),
    TWO(2, 512),
    FOUR(4, 256),
    EIGHT(8, 128),
    SIXTEEN(16, 64),
    THIRTY_TWO(32, 32);

    @Setter
    @EnumValue
    private Integer value;

    private Integer millis;

    @JsonCreator
    public static PlaybackSpeedEnum getEnumByType(Integer type) {
        PlaybackSpeedEnum[] enums = values();
        for (PlaybackSpeedEnum temp : enums) {
            if (temp.value.equals(type)) {
                return temp;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return String.format("播放速度 %s倍，%s ms/帧", value, millis);
    }

    @JsonValue
    public Integer getValue() {
        return value;
    }
}
