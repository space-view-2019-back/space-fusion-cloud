package com.ht.cloud.utils;

import java.math.BigDecimal;

public class NumberUtil extends cn.hutool.core.util.NumberUtil {

    private static final String PERCENTAGE = " %s (%s%%)";

    public static String percentage(Number calc, Number total) {
        BigDecimal calcRet = div(calc, total).multiply(new BigDecimal(100)).setScale(2, BigDecimal.ROUND_DOWN);
        return String.format(PERCENTAGE, calc, calcRet);
    }

    public static void main(String[] args) {
        System.out.println(percentage(1, 20));
    }
}