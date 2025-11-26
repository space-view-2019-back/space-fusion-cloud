package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.sf.core.utils.StrUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 信号添加基本信息
 */
@Getter
@AllArgsConstructor
public enum DataProcessTypeEnum {

    /**
     * 收入计划
     */
    REVENUE_SCHEME(1,"收入计划", "b_revenue_scheme","r_revenue_scheme_node"),

    /**
     * 项目管理
     */
    PROJECT(2,"项目管理", "b_projects", StrUtil.EMPTY),

    /**
     * 收款计划
     */
    RECEIVABLE_PLAN(3,"收款计划", "b_receivable_scheme", "r_receivable_scheme_node"),

    BUDGET_SCHEME(4,"预算计划", "b_budget_scheme", StrUtil.EMPTY),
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
     * 主表
     */
    private final String tableName;
    /**
     * 子表
     */
    private final String subTableName;


    /**
     * 根据数据库中的值查找对应的枚举实例。
     *
     * @param value 数据库存储的值
     * @return 对应的 PlanType 枚举实例，如果找不到则返回 null
     */
    @JsonCreator
    public static DataProcessTypeEnum fromValue(Integer value) {
        for (DataProcessTypeEnum type : values()) {
            if (type.getType().equals(value)) {
                return type;
            }
        }
        return null;
    }

}
