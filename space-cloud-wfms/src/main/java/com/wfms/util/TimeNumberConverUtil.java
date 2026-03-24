package com.wfms.util;

import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

@Slf4j
public class TimeNumberConverUtil {
    public static BigDecimal minutesConvertToHours(Integer minutes) {
        if (Objects.isNull(minutes)) {
            return BigDecimal.ZERO;
        }
        // 将分钟转为 BigDecimal
        BigDecimal decimalMinutes = new BigDecimal(minutes);
        // 定义 60 的 BigDecimal 表示
        BigDecimal sixty = new BigDecimal(60);
        // 执行除法并直接四舍五入到一位小数
        BigDecimal hours = decimalMinutes.divide(sixty, 1, RoundingMode.HALF_UP);
        return hours;
    }

    public static BigDecimal hoursConvertToMinutes(BigDecimal decimalHours) {
        if (Objects.isNull(decimalHours)) {
            return BigDecimal.ZERO;
        }
        // 定义 60 的 BigDecimal 表示
        BigDecimal sixty = new BigDecimal(60);

        BigDecimal minutes = decimalHours.multiply(sixty);
        return minutes;
    }

    public static BigDecimal minutesConvertToHours(BigDecimal decimalMinutes) {
        if (Objects.isNull(decimalMinutes)) {
            return BigDecimal.ZERO;
        }
        // 定义 60 的 BigDecimal 表示
        BigDecimal sixty = new BigDecimal(60);
        // 执行除法并直接四舍五入到一位小数
        BigDecimal hours = decimalMinutes.divide(sixty, 1, RoundingMode.HALF_UP);
        return hours;
    }

    public static BigDecimal minutesConvertToDays(Integer minutes) {
        if (Objects.isNull(minutes)) {
            return BigDecimal.ZERO;
        }
        // 1天 = 24小时 * 60分钟 = 1440分钟
        BigDecimal minutesPerDay = new BigDecimal(1440);
        BigDecimal decimalMinutes = new BigDecimal(minutes);
        return decimalMinutes.divide(minutesPerDay, 1, RoundingMode.HALF_UP);
    }
}
