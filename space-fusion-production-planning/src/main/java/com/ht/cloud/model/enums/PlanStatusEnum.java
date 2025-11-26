package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.sf.core.model.vo.VueSelectVO;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 信号添加基本信息
 */
@Getter
@AllArgsConstructor
public enum PlanStatusEnum {

    /**
     * 未开始
     */
    NOT_STARTED("NOT_STARTED", "未开始","gray"),

    /**
     *进行中
     */
    IN_PROGRESS("IN_PROGRESS", "进行中","blue"),
    /**
     *按时完成
     */
    COMPLETED_ON_TIME("COMPLETED_ON_TIME", "按时完成","green"),
    /**
     *逾期完成
     */
    COMPLETED_LATE("COMPLETED_LATE", "逾期完成","orange"),
    /**
     *已逾期
     */
    OVERDUE("OVERDUE", "已逾期","orange"),

    /**
     * 已终止
     */
    STOP("STOP", "已终止","red"),

    /**
     *提前完成
     */
    COMPLETE_IN_ADVANCE("COMPLETE_IN_ADVANCE", "提前完成","green"),
    ;

    /**
     * 存储在数据库中的值
     * 使用 @JsonValue 注解，当通过Jackson序列化时，会使用此字段的值。
     */
    @JsonValue
    @EnumValue
    private final String value;

    private String desc;

    private String color;

    /**
     * 根据数据库中的值查找对应的枚举实例。
     *
     * @param value 数据库存储的值
     * @return 对应的 PlanType 枚举实例，如果找不到则返回 null
     */
    @JsonCreator
    public static PlanStatusEnum fromValue(String value) {
        for (PlanStatusEnum type : values()) {
            if (type.value.equalsIgnoreCase(value)) {
                return type;
            }
        }
        return null;
    }

}
