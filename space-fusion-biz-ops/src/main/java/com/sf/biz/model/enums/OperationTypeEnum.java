package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 信号添加基本信息
 */
@Getter
@AllArgsConstructor
public enum OperationTypeEnum {

    /**
     * 新增审批
     */
    NORMAL(0,"无变化"),

    /**
     * 新增审批
     */
    CREATE(1,"新增"),
    /**
     * 编辑审批"
     */
    UPDATE(2,"编辑"),
    /**

    /**
     * 删除审批
     */
    DELETE(3,"删除");
    /**
     * 存储在数据库中的值
     * 使用 @JsonValue 注解，当通过Jackson序列化时，会使用此字段的值。
     */
    @JsonValue
    @EnumValue
    private final Integer value;

    /**
     * 描述
     */
    private final String desc;
    /**
     * 根据数据库中的值查找对应的枚举实例。
     *
     * @param value 数据库存储的值
     * @return 对应的 PlanType 枚举实例，如果找不到则返回 null
     */
    @JsonCreator
    public static OperationTypeEnum fromValue(Integer value) {
        for (OperationTypeEnum type : values()) {
            if (type.getValue().equals(value)) {
                return type;
            }
        }
        return null;
    }

}
