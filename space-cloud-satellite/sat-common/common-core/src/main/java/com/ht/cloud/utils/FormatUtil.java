package com.ht.cloud.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * @program: sat-manager-cloud
 * @description: 数据格式化工具类
 * @author: JiachengLai
 * @create: 2023-07-02
 **/

public class FormatUtil {
    /**
     * 数据格式化输出
     *
     * @param val          数据
     * @param scale        小数点后保留位数
     * @param roundingMode 舍入模式
     */
    public static String format(double val, int scale, RoundingMode roundingMode) {
        BigDecimal bigDecimal = new BigDecimal(val);
        return bigDecimal.setScale(scale, roundingMode).toString();
    }
}
