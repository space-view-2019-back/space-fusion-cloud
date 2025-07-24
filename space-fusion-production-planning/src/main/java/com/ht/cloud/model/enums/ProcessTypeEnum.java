package com.ht.cloud.model.enums;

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
public enum ProcessTypeEnum {

    /**
     * 新增审批
     */
    CREATE("CREATE",1,"新增"),
    /**
     * 编辑审批"
     */
    EDIT("EDIT",2,"编辑"),
    /**
     * 调整审批
     */
    ADJUST("ADJUST",3,"调整"),
    /**
     * 删除审批
     */
    DELETE("DELETE",4,"删除"),
    /**
     * 完成审批
     */
    COMPLETE("COMPLETE",5,"完成");

    /**
     * 存储在数据库中的值
     * 使用 @JsonValue 注解，当通过Jackson序列化时，会使用此字段的值。
     */
    @JsonValue
    @EnumValue
    private final String value;

    /**
     *  模板子类型
     */
    private final Integer templateSubType;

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
    public static ProcessTypeEnum fromValue(String value) {
        for (ProcessTypeEnum type : values()) {
            if (type.value.equalsIgnoreCase(value)) {
                return type;
            }
        }
        return null;
    }

}
