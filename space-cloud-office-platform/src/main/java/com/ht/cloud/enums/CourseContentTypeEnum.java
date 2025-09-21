package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum CourseContentTypeEnum {

    /**
     * 0 - 文档
     */
    PPT(0),

    /**
     * 1 - 视频
     */
    VIDEO(1),

    ;


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码


    @JsonCreator
    public static CourseContentTypeEnum getEnum(Integer status) {
        CourseContentTypeEnum[] enums = CourseContentTypeEnum.values();
        for (CourseContentTypeEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }

}
