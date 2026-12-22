package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 项目周进展数据来源
 *
 * @author Wh
 * @since 2026-12-18
 */
@Getter
@AllArgsConstructor
public enum ProjectWeeklyProgressSourceEnum {

    /**
     * 导入：来源为项目导入模板的「本周工作进展（截至X月X日）」动态列
     */
    IMPORT(1, "导入"),

    /**
     * 手工填报
     */
    MANUAL(2, "手工填报");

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

    /**
     * 按标识解析
     *
     * @param code 标识
     * @return 枚举，未匹配返回 null
     */
    @JsonCreator
    public static ProjectWeeklyProgressSourceEnum fromValue(Integer code) {
        if (code == null) {
            return null;
        }
        for (ProjectWeeklyProgressSourceEnum source : values()) {
            if (source.code.equals(code)) {
                return source;
            }
        }
        return null;
    }
}
