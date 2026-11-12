package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 项目类型
 * <p>开拓项目 / 立项项目。决定是否可编制项目预算、默认立项审批链终审人与看板统计分类。</p>
 */
@Getter
@AllArgsConstructor
public enum ProjectTypeEnum {

    /**
     * 开拓项目：不做项目预算，默认市场部负责人终审
     */
    DEVELOPMENT(1, "开拓项目"),

    /**
     * 立项项目：支持全周期项目预算，默认公司领导终审
     */
    ESTABLISHED(2, "立项项目");

    /**
     * 数据库存储值
     */
    @JsonValue
    @EnumValue
    private final Integer code;

    /**
     * 中文名称
     */
    private final String label;

    @JsonCreator
    public static ProjectTypeEnum fromValue(Integer code) {
        for (ProjectTypeEnum type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return null;
    }
}
