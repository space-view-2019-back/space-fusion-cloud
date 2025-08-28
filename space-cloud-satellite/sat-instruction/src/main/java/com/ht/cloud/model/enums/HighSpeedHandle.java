package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum HighSpeedHandle {

    HANDLE(1, "处理中"),
    HANDLE_ERROR(2, "处理失败"),
    UPLOAD(3, "上注中"),
    UPLOAD_ERROR(4, "上注失败"),
    UPLOAD_SUCCESS(5, "上注成功"),
    CANCEL(6, "取消");

    @EnumValue
    @JsonValue
    private Integer type;
    private String description;

    @JsonCreator
    public static HighSpeedHandle getEnum(Integer insertType) {
        HighSpeedHandle[] enums = HighSpeedHandle.values();
        for (HighSpeedHandle temp : enums) {
            if (temp.getType().equals(insertType)) {
                return temp;
            }
        }
        return null;
    }

}