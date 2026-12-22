package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 项目状态
 * <p>推进中：1；转订单：2；关闭：3。项目创建时初始化为「推进中」。</p>
 *
 * @author Wh
 * @since 2026-12-17
 */
@Getter
@AllArgsConstructor
public enum ProjectStatusEnum {

    /**
     * 推进中
     */
    IN_PROGRESS(1, "推进中"),

    /**
     * 转订单
     */
    ORDER_TRANSFERRED(2, "转订单"),

    /**
     * 关闭
     */
    CLOSED(3, "关闭");

    /**
     * 数据库存储值 / 前端传入的标识
     */
    @JsonValue
    @EnumValue
    private final Integer code;

    /**
     * 中文名称
     */
    private final String label;

    /**
     * 解析前端传入的标识
     *
     * @param code 标识
     * @return 状态，未匹配返回 null
     */
    @JsonCreator
    public static ProjectStatusEnum fromValue(Integer code) {
        if (code == null) {
            return null;
        }
        for (ProjectStatusEnum status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        return null;
    }
}
