package com.ht.cloud.utils;

import com.sf.core.utils.DateUtil;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoField;
import java.time.temporal.JulianFields;

/**
 * @program: sat-manager-cloud
 * @description: 星上时间计算工具
 * @author: JiachengLai
 * @create: 2022-04-26
 **/

public class OrbitDateUtil {

    private static final double DAY_MS = Duration.ofDays(1).toMillis();

    /**
     * 计算UTC儒略日
     */
    public static double toJDUTC(LocalDateTime date) {
        LocalTime timeOfDay = date.toLocalTime();
        double result = date.getLong(JulianFields.JULIAN_DAY);
        result += timeOfDay.get(ChronoField.MILLI_OF_DAY) / DAY_MS - 0.5;
        return result;
    }

    /**
     * 计算TDB儒略日
     *
     * @param jd_UTC    UTC儒略日
     * @param dT_UTCTAI UTC和TAI之间的跳秒
     */
    public static double toJDTDB(double jd_UTC, Double dT_UTCTAI) {
        return jd_UTC + (dT_UTCTAI + 32.184) / 86400.0;
    }

    /**
     * 计算TDB儒略日
     *
     * @param date      时间
     * @param dT_UTCTAI UTC和TAI之间的跳秒
     */
    public static double toJDTDB(LocalDateTime date, Double dT_UTCTAI) {
        double jd_UTC = toJDUTC(date);
        return jd_UTC + (dT_UTCTAI + 32.184) / 86400.0;
    }

    /**
     * 计算UT1儒略日
     *
     * @param date 时间
     * @param dT   为UT1-UTC，为上注参数（上注频次可能几天或十几天一次），2017年1月1日时，dT=0.591162s
     */
    public static double toJDUT1(LocalDateTime date, Double dT) {
        double jd_UTC = toJDUTC(date);
        return jd_UTC + dT / 86400.0;
    }

    /**
     * 获取儒略世纪数
     *
     * @param date 时间
     */
    public static double getJC(LocalDateTime date, Double dT_UTCTAI) {
        // 36525为一百个儒略年，一百个儒略年为儒略世纪
        return (toJDTDB(date, dT_UTCTAI) - 2451545.0) / 36525.0;
    }

    public static void main(String[] args) {
        toJDUTC(DateUtil.toLocalDateTime("2017-01-01 00:00:00"));
    }
}
