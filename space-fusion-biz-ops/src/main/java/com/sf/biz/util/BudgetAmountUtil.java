package com.sf.biz.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 预算金额计算：差额、完成率
 * <p>口径与「项目预算完成分析表」一致：差额 = 预算数 - 完成数；完成率 = 完成数 / 预算数。</p>
 *
 * @author Wh
 * @since 2026-11-18
 */
public final class BudgetAmountUtil {

    private static final int RATE_SCALE = 4;

    private BudgetAmountUtil() {
    }

    /**
     * 差额：两边都为空返回 null，否则按 0 参与计算
     */
    public static BigDecimal diff(BigDecimal amount, BigDecimal execAmount) {
        if (amount == null && execAmount == null) {
            return null;
        }
        return nullToZero(amount).subtract(nullToZero(execAmount));
    }

    /**
     * 完成率：预算数为空/0 或完成数为空时返回 null（与 Excel 一致，空不显示 0），保留 4 位小数
     */
    public static BigDecimal rate(BigDecimal amount, BigDecimal execAmount) {
        if (amount == null || amount.signum() == 0 || execAmount == null) {
            return null;
        }
        return execAmount.divide(amount, RATE_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * null 转 0
     */
    public static BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    /**
     * 金额保留 2 位小数
     */
    public static BigDecimal scaleAmount(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }

}
