package com.ht.cloud.utils;

import com.sf.core.utils.StrUtil;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * @program: sat-manager-cloud-dev
 * @description: 数字格式化工具类，提供数字格式化的通用方法
 * @author: JiachengLai
 * @create: 2024-12-06
 **/
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class NumberFormatUtil {

    /**
     * 格式化数值并附加单位，保留至小数点后四位
     * <p>
     * 该方法根据传入的数值（正数、负数、零）进行格式化，并将指定单位添加到格式化后的结果。
     * 格式化规则：
     * - 对于整数值，直接返回整数+单位
     * - 对于小数，保留最多四位小数，并根据小数部分的大小调整格式。
     * - 特殊处理极小值（如0.0001）确保格式化后更精确。
     *
     * @param paramVal 数值（可以是正数、负数、零）
     * @param unit     单位（如 "kg", "m", "cm" 等）
     * @return 格式化后的字符串，形如 "12345.1234kg"
     */
    public static String formatToFourDecimalWithUnit(double paramVal, String unit) {
        // 快速处理数值为零的情况，直接返回 "0" + 单位
        if (paramVal == 0.0d) {
            return "0" + unit;
        }

        // 处理负数情况
        if (paramVal < 0) {
            paramVal = -paramVal;
            // 整数情况(90%的场景)
            if (paramVal == (long) paramVal) {
                return "-" + (long) paramVal + unit;
            }
            // 小数情况，最多保留四位小数
            long intPart = (long) paramVal;
            int fracPart = (int) ((paramVal - intPart + 0.00005) * 10000);
            if (fracPart < 10) {
                // 处理极小值
                if (intPart == 0 && fracPart == 0) {
                    return "0" + unit;
                } else if (fracPart == 0) {
                    return "-" + (long) paramVal + unit;
                }
                return "-" + intPart + ".000" + fracPart + unit;
            } else if (fracPart < 100) {
                return "-" + intPart + ".00" + fracPart + unit;
            } else if (fracPart < 1000) {
                return "-" + intPart + ".0" + fracPart + unit;
            }
            return "-" + intPart + "." + fracPart + unit;
        }

        // 处理正数情况
        // 整数情况(90%的场景)
        if (paramVal == (long) paramVal) {
            return (long) paramVal + unit;
        }

        // 小数情况
        long intPart = (long) paramVal;
        int fracPart = (int) ((paramVal - intPart + 0.00005) * 10000);
        if (fracPart < 10) {
            // 处理极小值
            if (intPart == 0 && fracPart == 0) {
                return "0" + unit;
            } else if (fracPart == 0) {
                return (long) paramVal + unit;
            }
            return intPart + ".000" + fracPart + unit;
        } else if (fracPart < 100) {
            return intPart + ".00" + fracPart + unit;
        } else if (fracPart < 1000) {
            return intPart + ".0" + fracPart + unit;
        }
        return intPart + "." + fracPart + unit;
    }

    public static String formatToFourDecimalWithUnit(double paramVal) {
        return formatToFourDecimalWithUnit(paramVal, StrUtil.EMPTY);
    }
}
