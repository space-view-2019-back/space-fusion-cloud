package com.ht.cloud.utils;

import java.util.Arrays;
import java.util.stream.Collectors;

public class ValidateUtil {

    public static Boolean gt(Number v1, Number v2) {
        return v1.doubleValue() > v2.doubleValue();
    }

    public static Boolean ge(Number v1, Number v2) {
        return v1.doubleValue() >= v2.doubleValue();
    }

    public static Boolean lt(Number v1, Number v2) {
        return !ge(v1, v2);
    }

    public static Boolean le(Number v1, Number v2) {
        return !gt(v1, v2);
    }

    public static Boolean eq(Number v1, Number v2) {
        return v1.doubleValue() == v2.doubleValue();
    }

    public static Boolean ne(Number v1, Number v2) {
        return !eq(v1, v2);
    }

    public static Boolean between(Number v1, Number min, Number max) {
        return ge(v1, min) && le(v1, max);
    }

    public static Boolean notBetween(Number v1, Number min, Number max) {
        return !between(v1, min, max);
    }

    public static Boolean in(Number v1, Number... values) {
        return Arrays.stream(values)
                .map(Number::doubleValue)
                .collect(Collectors.toSet())
                .contains(v1.doubleValue());
    }

    public static Boolean notIn(Number v1, Number... values) {
        return !in(v1, values);
    }

    /**
     * 校验随时间递增
     *
     * @param pre      之前值
     * @param cur      当前值
     * @param carryVal 进位值
     */
    public static Boolean incr(Number pre, Number cur, Number carryVal) {
        double dPre = pre.doubleValue();
        double dCur = cur.doubleValue();
        double dCarryVal = carryVal.doubleValue();
        /* 如果当前值小于之前值，考虑是否进位了 */
        double halfCarryVal = dCarryVal / 2.0;
        if (le(dCur, dPre)) {
            return le((dCur + dCarryVal - dPre), halfCarryVal);
        }
        /* 如果当前值大于之前值，则为递增 */
        return gt(dCur, dPre);
    }

    /**
     * 校验随时间递减
     *
     * @param pre      之前值
     * @param cur      当前值
     * @param carryVal 进位值
     */
    public static Boolean decr(Number pre, Number cur, Number carryVal) {
        double dPre = pre.doubleValue();
        double dCur = cur.doubleValue();
        double dCarryVal = carryVal.doubleValue();
        /* 如果当前值大于之前值，考虑是否退位了 */
        double halfCarryVal = dCarryVal / 2.0;
        if (ge(dCur, dPre)) {
            return le((dPre + dCarryVal - dCur), halfCarryVal);
        }
        /* 如果当前值小于之前值，则为递减 */
        return lt(dCur, dPre);
    }

    public static Boolean remain(Number v1, Number v2) {
        return eq(v1, v2);
    }

    public static Boolean upward(Number v1, Number v2, Number carryVal) {
        throw new RuntimeException("暂未适配上升趋势判断！");
    }

    public static Boolean downward(Number v1, Number v2) {
        throw new RuntimeException("暂未适配下降趋势判断！");
    }

    /**
     * 校验模加
     *
     * @param pre      之前值
     * @param cur      当前值
     * @param addVal   模加值
     * @param carryVal 最大值
     */
    public static Boolean modularAdd(Number pre, Number cur, Number addVal, Number carryVal) {
        long lPre = pre.longValue();
        long lCur = cur.longValue();

        /* 先校验当前值是否在阈值范围内 */
        if (notBetween(cur, 0, carryVal)) {
            return false;
        }

        /* 判断值是否模加 */
        return eq(lCur, CalculateUtil.circleAdd(lPre, addVal.longValue(), carryVal.longValue()));
    }

    /**
     * 范围变化校验
     *
     * @return true-状态正常 false-状态异常
     */
    public static Boolean rangeChange(Number pre, Number cur, Number negativeThreshold, Number positiveThreshold, Number carryVal) {
        /* 如果当前值=之前值 */
        if (remain(pre, cur)) {
            return true;
        }
        double dPre = pre.doubleValue();
        double dCur = cur.doubleValue();
        double dCarryVal = carryVal.doubleValue();
        /* 如果当前值>之前值 */
        if (gt(cur, pre)) {
            /* 需要考虑是否递减值进位 */
            double minDValue = Math.min((dCur - dPre - dCarryVal), (dCur - dPre));
            return between(minDValue, negativeThreshold, positiveThreshold);
        }

        /* 如果当前值<之前值 */
        if (lt(cur, pre)) {
            /* 需要考虑是否递增进位 */
            double minDValue = Math.min((dCur - dPre + dCarryVal), (dPre - dCur));
            return between(minDValue, negativeThreshold, positiveThreshold);
        }

        return false;
    }

}

