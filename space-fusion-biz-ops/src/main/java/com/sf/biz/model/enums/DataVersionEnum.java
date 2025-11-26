package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 版本类型
 */
@Getter
@AllArgsConstructor
public enum DataVersionEnum {

    /**
     * 收入计划
     */
    REVENUE_SCHEME(1,"收入计划"),

    /**
     * 收入计划节点
     */
    REVENUE_SCHEME_NODE(2,"收入计划节点"),


    /**
     * 项目
     */
    PROJECT_INFO(3,"项目信息"),

    /**
     * 收款计划
     */
    RECEIVABLE_SCHEME(4,"收款计划"),

    /**
     * 收款计划节点
     */
    RECEIVABLE_SCHEME_NODE(5,"收款计划节点"),

    /**
     * 预算计划
     */
    BUDGET_SCHEME(6,"预算计划"),


    ;
   ;

    /**
     * 存储在数据库中的值
     * 使用 @JsonValue 注解，当通过Jackson序列化时，会使用此字段的值。
     */
    @JsonValue
    @EnumValue
    private final Integer type;

    private final String desc;


    /**
     * 根据数据库中的值查找对应的枚举实例。
     *
     * @param value 数据库存储的值
     * @return 对应的 PlanType 枚举实例，如果找不到则返回 null
     */
    @JsonCreator
    public static DataVersionEnum fromValue(Integer value) {
        for (DataVersionEnum type : values()) {
            if (type.getType().equals(value)) {
                return type;
            }
        }
        return null;
    }

}
