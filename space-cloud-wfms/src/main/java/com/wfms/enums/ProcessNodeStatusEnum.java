package com.wfms.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.Arrays;
import java.util.List;

/**
 * 用户状态Enum
 */
@Getter
@AllArgsConstructor
public enum ProcessNodeStatusEnum {

    UN_START(1, "未启动", 1),
    START(2, "已启动", 2),
    APPLY(3, "节点提交", 3),
    COMPLETE(4, "已完成", 6),
    DELAY(5, "已延迟", 5),
    REJECT(6, "已驳回", 4),
    STOP(7, "终止", 7),

    ;

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    private Integer sort;

    @JsonCreator
    public static ProcessNodeStatusEnum getEnumByType(Integer type) {
        ProcessNodeStatusEnum[] enums = ProcessNodeStatusEnum.values();
        for (ProcessNodeStatusEnum temp : enums) {
            if (temp.type.equals(type)) {
                return temp;
            }
        }
        return null;
    }

    @JsonValue
    public Integer getType() {
        return type;
    }

    public static List<ProcessNodeStatusEnum> EDIT_ENUM = Arrays.asList(UN_START, DELAY, REJECT);

    public static boolean unEdit(ProcessNodeStatusEnum nodeStatus) {
        return !EDIT_ENUM.contains(nodeStatus);
    }

}
