package com.sf.biz.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.List;

public class CalcUtil {

    public static final int  CALC_SCALE_6= 6;
    public static final int  CALC_SCALE_4 = 4;



    private static final ThreadLocal<DecimalFormat> DECIMAL_FORMAT =
            ThreadLocal.withInitial(() -> new DecimalFormat("#,##0.000000"));



    public static final  BigDecimal BIG_DEC_100 =  new BigDecimal(100);
    public static final  BigDecimal BIG_DEC_10000 =  new BigDecimal(10000);

    public static BigDecimal saveScale6(BigDecimal value) {
       return value.setScale(CALC_SCALE_6, RoundingMode.HALF_UP);
    }
    public static BigDecimal saveScale6(List<BigDecimal> values) {
       return saveScale6(values.stream().reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    public static BigDecimal saveScale4(BigDecimal value) {
        return value.setScale(CALC_SCALE_4, RoundingMode.HALF_UP);
    }

    public static BigDecimal saveScale0(BigDecimal value) {
        return value.setScale(0, RoundingMode.HALF_UP);
    }

    public static BigDecimal saveScale4(List<BigDecimal> values) {
        return saveScale4(values.stream().reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    /**
     * 自定义一个静态方法，用于判断一个 BigDecimal 是否大于另一个。
     * 这是一个推荐的封装方式，可以让代码更具可读性。
     *
     * @param a 第一个数字
     * @param b 第二个数字
     * @return 如果 a 大于 b，返回 true，否则返回 false
     */
    public static boolean isGreaterThan(BigDecimal a, BigDecimal b) {
        if (a == null || b == null) {
            // 根据业务需求处理 null 值，这里假设 null 不大于任何数
            return false;
        }
        return a.compareTo(b) > 0;
    }


    /**
     * 自定义一个静态方法，用于判断一个 BigDecimal 是否大于另一个。
     * 这是一个推荐的封装方式，可以让代码更具可读性。
     *
     * @param a 第一个数字
     * @param b 第二个数字
     * @return 如果 a 大于等于 b，返回 true，否则返回 false
     */
    public static boolean isGreaterEqThan(BigDecimal a, BigDecimal b) {
        if (a == null || b == null) {
            // 根据业务需求处理 null 值，这里假设 null 不大于任何数
            return false;
        }
        return a.compareTo(b) >= 0;
    }

    /**
     * 自定义一个静态方法，用于判断一个 BigDecimal 是否大于另一个。
     * 这是一个推荐的封装方式，可以让代码更具可读性。
     *
     * @param a 第一个数字
     * @param b 第二个数字
     * @return 如果 a 大于等于 b，返回 true，否则返回 false
     */
    public static boolean isEqThan(BigDecimal a, BigDecimal b) {
        if (a == null || b == null) {
            // 根据业务需求处理 null 值，这里假设 null 不大于任何数
            return false;
        }
        return a.compareTo(b) == 0;
    }

    public static String amountFmt(BigDecimal amount){
        return DECIMAL_FORMAT.get().format(amount);
    }

    /**
     * 计算未税金额
     * @param includingTax 含税金额
     * @param taxRate 税率
     * @return 未税金额
     */
    public static BigDecimal calculateTax(BigDecimal includingTax, BigDecimal taxRate) {
        if (includingTax == null || taxRate == null) {
            return BigDecimal.ZERO;
        }
        // 未税金额 = 含税金额 / (1 + 税率)
        BigDecimal divisor = BigDecimal.ONE.add(taxRate.divide(CalcUtil.BIG_DEC_100));
        return CalcUtil.saveScale6(divisor);
    }

}