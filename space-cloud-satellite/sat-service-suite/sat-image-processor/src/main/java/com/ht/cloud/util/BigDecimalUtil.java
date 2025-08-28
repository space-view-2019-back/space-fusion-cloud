package com.ht.cloud.util;

import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;

@Slf4j
public class BigDecimalUtil {

    static int SAVE_POINT = 32;

    /**
     * b1 == b2
     *
     * @param b1
     * @param b2
     * @return
     */
    public static boolean eq(BigDecimal b1, BigDecimal b2) {
        return b1.compareTo(b2) == 0;
    }

    /**
     * b1 '<=' b2
     *
     * @param b1
     * @param b2
     * @return
     */
    public static boolean le(BigDecimal b1, BigDecimal b2) {
        return b1.compareTo(b2) < 1;
    }

    /**
     * b1 '<' b2
     *
     * @param b1
     * @param b2
     * @return
     */
    public static boolean lt(BigDecimal b1, BigDecimal b2) {
        return b1.compareTo(b2) == -1;
    }

    /**
     * b1 '>' b2
     *
     * @param b1
     * @param b2
     * @return
     */
    public static boolean gt(BigDecimal b1, BigDecimal b2) {
        return b1.compareTo(b2) == 1;
    }

    /**
     * b1 '>=' b2
     *
     * @param b1
     * @param b2
     * @return
     */
    public static boolean ge(BigDecimal b1, BigDecimal b2) {
        return b1.compareTo(b2) > -1;
    }

    public static BigDecimal pow(BigDecimal num, int pow) {
        return BigDecimal.valueOf(Math.pow(num.doubleValue(), pow)).setScale(SAVE_POINT, BigDecimal.ROUND_HALF_UP);
    }

    public static BigDecimal sqrt(BigDecimal num) {
        return BigDecimal.valueOf(Math.sqrt(num.doubleValue())).setScale(SAVE_POINT, BigDecimal.ROUND_HALF_UP);
    }


    public static BigDecimal acos(BigDecimal num) {
        return BigDecimal.valueOf(Math.acos(num.doubleValue())).setScale(SAVE_POINT, BigDecimal.ROUND_HALF_UP);
    }

    public static BigDecimal sin(BigDecimal num) {
        return BigDecimal.valueOf(Math.sin(num.doubleValue())).setScale(SAVE_POINT, BigDecimal.ROUND_HALF_UP);
    }

    public static BigDecimal cos(BigDecimal num) {
        return BigDecimal.valueOf(Math.cos(num.doubleValue())).setScale(SAVE_POINT, BigDecimal.ROUND_HALF_UP);
    }

    public static BigDecimal add(BigDecimal... nums) {
        BigDecimal sum = BigDecimal.ZERO;
        for (BigDecimal num : nums) {
            sum = sum.add(num);
        }
        return sum;
    }

    public static BigDecimal add(BigDecimal b1, Number b2) {
        if (b2 instanceof Integer) {
            return b1.add(BigDecimal.valueOf(b2.intValue()));
        }
        return b1.add(BigDecimal.valueOf(b2.doubleValue()));
    }

    public static BigDecimal subtract(BigDecimal b1, BigDecimal b2) {
        return b1.subtract(b2);
    }

    public static BigDecimal divide(BigDecimal b1, BigDecimal b2) {
        try {
            return b1.divide(b2, SAVE_POINT, BigDecimal.ROUND_HALF_UP);
        } catch (Exception e) {
            log.error("参数错误，请留意 {}  {}", b1.toString(), b2.toString());
            return b1;
        }
    }

    public static BigDecimal divide(Number b1, Number b2) {
        return divide(BigDecimal.valueOf(b1.doubleValue()), BigDecimal.valueOf(b2.doubleValue()));
    }

    public static BigDecimal multiply(BigDecimal... nums) {
        BigDecimal sum = BigDecimal.ONE;
        for (BigDecimal num : nums) {
            sum = sum.multiply(num).setScale(SAVE_POINT, BigDecimal.ROUND_HALF_UP);
        }
        return sum.setScale(SAVE_POINT, BigDecimal.ROUND_HALF_UP);
    }

    public static BigDecimal multiply(Number... nums) {
        BigDecimal sum = BigDecimal.ONE;
        for (Number num : nums) {
            sum = sum.multiply(BigDecimal.valueOf(num.doubleValue())).setScale(SAVE_POINT, BigDecimal.ROUND_HALF_UP);
        }
        return sum.setScale(SAVE_POINT, BigDecimal.ROUND_HALF_UP);
    }

}
