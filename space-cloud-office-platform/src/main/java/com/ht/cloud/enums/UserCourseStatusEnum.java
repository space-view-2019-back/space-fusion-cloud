package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum UserCourseStatusEnum {


    /**
     * 0 - 进行中
     */
    ING(0),

    /**
     * 1 - 已结束
     */
    END(1),
    ;


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码


    @JsonCreator
    public static UserCourseStatusEnum getEnum(Integer status) {
        UserCourseStatusEnum[] enums = UserCourseStatusEnum.values();
        for (UserCourseStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }

}
