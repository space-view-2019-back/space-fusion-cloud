package com.ht.cloud.utils;

import com.sf.core.utils.StrUtil;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;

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
        // 1. 处理特殊值
        if (Double.isNaN(paramVal) || Double.isInfinite(paramVal)) {
            return paramVal + unit;
        }

        // 2. 符号处理与绝对值提取
        boolean isNegative = paramVal < 0.0 || Double.doubleToRawLongBits(paramVal) == 0x8000000000000000L; // 严谨处理 -0.0
        double absVal = Math.abs(paramVal);

        // 3. 整体放大并安全四舍五入（完美避开 paramVal - intPart 的精度陷阱）
        // 10000.0d 确保编译期优化
        long scaled = Math.round(absVal * 10000.0d);

        // 4. 分离整数和小数部分
        long intPart = scaled / 10000L;
        int fracPart = (int) (scaled % 10000L);

        String sign = isNegative && scaled > 0 ? "-" : "";

        // 5. 格式化逻辑：
        // 如果小数部分全是 0，直接返回整数（与原版初衷保持一致）
        if (fracPart == 0) {
            return sign + intPart + unit;
        }

        // 6. 如果你想去掉类似 0.1000 后面的 0 (变成 0.1)，你需要在这里做除法精简。
        // 但如果你的业务强制要求保留 4 位小数（例如金额 1.2340），请保留以下原版快速拼接逻辑：
        if (fracPart < 10) {
            return sign + intPart + ".000" + fracPart + unit;
        } else if (fracPart < 100) {
            return sign + intPart + ".00" + fracPart + unit;
        } else if (fracPart < 1000) {
            return sign + intPart + ".0" + fracPart + unit;
        }

        return sign + intPart + "." + fracPart + unit;
    }


    public static String formatToFourDecimalWithUnit(double paramVal) {
        return formatToFourDecimalWithUnit(paramVal, StrUtil.EMPTY);
    }

}
