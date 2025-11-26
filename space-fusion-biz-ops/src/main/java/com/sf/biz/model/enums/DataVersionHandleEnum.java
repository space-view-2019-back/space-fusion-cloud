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
public enum DataVersionHandleEnum {

    /**
     * 数据更新
     */
    DATA_UPDATE(1),

    /**
     * 审批回退
     */
    APPLY_ROLLBACK(2);

    /**
     * 存储在数据库中的值
     * 使用 @JsonValue 注解，当通过Jackson序列化时，会使用此字段的值。
     */
    @JsonValue
    @EnumValue
    private final Integer type;
    /**
     * 根据数据库中的值查找对应的枚举实例。
     *
     * @param value 数据库存储的值
     * @return 对应的 PlanType 枚举实例，如果找不到则返回 null
     */
    @JsonCreator
    public static DataVersionHandleEnum fromValue(Integer value) {
        for (DataVersionHandleEnum type : values()) {
            if (type.getType().equals(value)) {
                return type;
            }
        }
        return null;
    }

}
