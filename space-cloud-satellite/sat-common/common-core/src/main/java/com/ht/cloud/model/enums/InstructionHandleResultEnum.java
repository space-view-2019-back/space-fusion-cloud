package com.ht.cloud.model.enums;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum InstructionHandleResultEnum {

    WAIT(0, "处理中"),
    SUCCESS(1, "处理成功"),
    FAIL(2, "处理失败"),
    SKIP(3, "跳过处理");

    @JsonValue
    private Integer status;

    private String desc;

    public static InstructionHandleResultEnum getEnum(Integer status) {
        InstructionHandleResultEnum[] enums = InstructionHandleResultEnum.values();
        for (InstructionHandleResultEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }
}
