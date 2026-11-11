package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 自定义字典值类型枚举
 *
 * @author Wh
 * @since 2026-11-10
 */
@Getter
@AllArgsConstructor
public enum CustomDictTypeEnum {

    /**
     * 文本类型
     */
    TXT( "txt", "文本类型"),

    /**
     * 下拉列表
     */
    SELECT( "select", "下拉列表"),

    /**
     * 对象类
     */
    JSON("json", "对象类"),

    ;
    /**
     * 前端类型标识
     */
    @JsonValue
    @EnumValue
    private final String code;

    /**
     * 类型描述
     */
    private final String desc;

    /**
     * 根据数据库中的值查找对应的枚举实例
     *
     * @param code 数据库存储的值
     * @return 对应的枚举实例，如果找不到则返回 null
     */
    @JsonCreator
    public static CustomDictTypeEnum fromValue(String code) {
        for (CustomDictTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 根据前端类型标识查找对应的枚举实例
     *
     * @param code 前端类型标识（txt/select/json）
     * @return 对应的枚举实例，如果找不到则返回 null
     */
    public static CustomDictTypeEnum fromCode(String code) {
        for (CustomDictTypeEnum item : values()) {
            if (item.getCode().equalsIgnoreCase(code)) {
                return item;
            }
        }
        return null;
    }

}
