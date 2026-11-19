package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 合同性质枚举
 */
@Getter
@AllArgsConstructor
public enum BudgetConfigTypeEnum {

    /**
     * 项目
     */
    NORMAL(0),

    /**
     * 小计
     */
    SUBTOTAL(1),

    /**
     * 合计
     */
    TOTAL(2),

    /**
     * 可输入
     */
    INPUT(3),


    /**
     * 版本复制
     */
    COPY(4),

    /**
     * 可新增
     */
    ADD(5),

    /**
     * 自动计算（差额、完成率等，前端只读）
     */
    COMPUTED(6),

    ;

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
     * @return 对应的 ContractNature 枚举实例，如果找不到则返回 null
     */
    @JsonCreator
    public static BudgetConfigTypeEnum fromValue(Integer value) {
        for (BudgetConfigTypeEnum nature : values()) {
            if (nature.getType().equals(value)) {
                return nature;
            }
        }
        return null;
    }

}
