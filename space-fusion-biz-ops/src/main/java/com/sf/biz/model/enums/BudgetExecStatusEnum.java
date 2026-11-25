package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.sf.biz.util.BudgetAmountUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

/**
 * 预算执行状态（预算执行跟踪列表的「执行状态」徽标）
 * <p>导入数据里没有该字段，按 预算数 / 已执行 推算：
 * <ol>
 *     <li>预算数 ≤ 0：未开始</li>
 *     <li>已执行 ≤ 0：未执行</li>
 *     <li>已执行 ≥ 预算数：已完成</li>
 *     <li>其余：执行中</li>
 * </ol>
 * </p>
 *
 * @author Wh
 * @since 2026-11-24
 */
@Getter
@AllArgsConstructor
public enum BudgetExecStatusEnum {

    /**
     * 未开始：没有预算数
     */
    NOT_STARTED(1, "未开始"),

    /**
     * 未执行：有预算数但完全没有执行
     */
    NOT_EXECUTED(2, "未执行"),

    /**
     * 执行中：预算数 > 已执行 > 0
     */
    IN_PROGRESS(3, "执行中"),

    /**
     * 已完成：已执行 ≥ 预算数
     */
    FINISHED(4, "已完成"),

    ;

    /**
     * 数据库/前端值
     */
    @JsonValue
    @EnumValue
    private final Integer code;

    /**
     * 中文名称
     */
    private final String label;

    @JsonCreator
    public static BudgetExecStatusEnum fromValue(Integer code) {
        for (BudgetExecStatusEnum status : values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        return null;
    }

    /**
     * 按预算数与已执行数推算执行状态
     *
     * @param amount     预算数
     * @param execAmount 已执行数
     * @return 执行状态
     */
    public static BudgetExecStatusEnum of(BigDecimal amount, BigDecimal execAmount) {
        BigDecimal budget = BudgetAmountUtil.nullToZero(amount);
        BigDecimal exec = BudgetAmountUtil.nullToZero(execAmount);
        if (budget.signum() <= 0) {
            return NOT_STARTED;
        }
        if (exec.signum() <= 0) {
            return NOT_EXECUTED;
        }
        if (exec.compareTo(budget) >= 0) {
            return FINISHED;
        }
        return IN_PROGRESS;
    }
}
