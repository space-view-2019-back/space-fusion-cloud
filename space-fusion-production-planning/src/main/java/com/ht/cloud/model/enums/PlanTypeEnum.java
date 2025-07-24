package com.ht.cloud.model.enums;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonValue;
import com.ht.cloud.model.entity.BModel;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.apache.logging.log4j.core.config.plugins.validation.constraints.NotBlank;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 信号添加基本信息
 */
@Getter
@AllArgsConstructor
public enum PlanTypeEnum {

    /**
     * 合同节点
     */
    CONTRACT("CONTRACT",1,"合同节点"),
    /**
     * 年度节点
     */
    ANNUAL("ANNUAL",2,"年度节点"),
    /**
     * 月度节点
     */
    MONTHLY("MONTHLY",3,"月度节点"),
    /**
     * 宇航能力建设计划
     */
    AEROSPACE("AEROSPACE",4,"宇航能力建设计划"),
    /**
     * 部门管理专用
     */
    DEPARTMENT("DEPARTMENT",5,"部门管理专用");

    /**
     * 存储在数据库中的值
     * 使用 @JsonValue 注解，当通过Jackson序列化时，会使用此字段的值。
     */
    @JsonValue
    @EnumValue
    private final String value;

    private final int templateType;

    private final String desc;


    /**
     * 根据数据库中的值查找对应的枚举实例。
     *
     * @param value 数据库存储的值
     * @return 对应的 PlanType 枚举实例，如果找不到则返回 null
     */
    @JsonCreator
    public static PlanTypeEnum fromValue(String value) {
        for (PlanTypeEnum type : values()) {
            if (type.value.equalsIgnoreCase(value)) {
                return type;
            }
        }
        return null;
    }

}
