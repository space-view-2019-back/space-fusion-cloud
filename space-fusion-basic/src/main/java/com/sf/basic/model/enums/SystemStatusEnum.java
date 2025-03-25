package com.sf.basic.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum SystemStatusEnum {

    /**
     * 维护中状态，值为 0。
     * 表示系统正在进行维护，无法使用。
     */
    MAINTENANCE(0),

    /**
     * 正常运行状态，值为 1。
     * 表示系统处于正常运行状态，可以使用。
     */
    RUNNING(1),

    /**
     * 停止使用状态，值为 2。
     * 表示系统已经停止使用，无法访问或操作。
     */
    STOPPED(2);

    /**
     * 状态值，对应整数类型的值。
     */
    @JsonValue
    @EnumValue
    private final int status;


    /**
     * 根据代码获取对应的状态枚举。
     *
     * @param status 状态的代码
     * @return 对应的状态枚举，如果没有匹配的代码则返回 null
     */
    @JsonCreator
    public static SystemStatusEnum fromCode(int status) {
        for (SystemStatusEnum statusEnum : SystemStatusEnum.values()) {
            if (statusEnum.getStatus() == status) {
                return statusEnum;
            }
        }
        return null; // 如果没有匹配的状态，返回 null
    }

}
