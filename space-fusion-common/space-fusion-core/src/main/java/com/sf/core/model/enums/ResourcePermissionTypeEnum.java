package com.sf.core.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Getter
@AllArgsConstructor
public enum ResourcePermissionTypeEnum {

    /**
     * 资源
     */
    RESOURCE(0, "资源"),

    /**
     * 所有参数
     */
    ALL_PARAM(1, "所有参数"),

    /**
     * 指定包
     */
    PACKAGE(2, "指定包"),

    /**
     * 参数
     */
    PARAM(3, "参数"),

    /**
     * 所有指令
     */
    ALL_INSTRUCTION(4, "所有指令"),

    /**
     * 指令组
     */
    INSTRUCTION_GROUP(5, "指令组"),

    /**
     * 指令
     */
    INSTRUCTION(6, "指令"),

    /**
     * 分系统
     */
    SYSTEM_GROUP(7, "分系统");

    /**
     * 类型的唯一标识符。
     */
    @JsonValue
    @EnumValue
    private Integer type;

    /**
     * 类型的描述信息。
     */
    @Getter
    private String desc;

    @JsonCreator
    public static ResourcePermissionTypeEnum getEnum(Integer type) {
        ResourcePermissionTypeEnum[] enums = ResourcePermissionTypeEnum.values();
        for (ResourcePermissionTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

    public List<ResourcePermissionTypeEnum> getQueryType() {
        switch (this) {
            case PARAM -> {
                return Arrays.asList(PARAM, PACKAGE, ALL_PARAM);
            }
            case INSTRUCTION -> {
                return Arrays.asList(INSTRUCTION, INSTRUCTION_GROUP, ALL_INSTRUCTION);
            }
            case RESOURCE -> {
                return Arrays.asList(RESOURCE);
            }
        }
        return new ArrayList<>();
    }

    public ResourcePermissionTypeEnum getGroupType() {
        switch (this) {
            case PARAM, PACKAGE, ALL_PARAM -> {
                return PARAM;
            }
            case INSTRUCTION, INSTRUCTION_GROUP, ALL_INSTRUCTION -> {
                return INSTRUCTION;
            }
            case RESOURCE -> {
                return RESOURCE;
            }
        }
        return null;
    }

    public String getPermissionKey(String detail) {
        return getDesc() + "_" + detail;
    }

}
