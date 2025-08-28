package com.ht.cloud.utils;

import cn.hutool.core.date.DateUtil;

import java.sql.Timestamp;
import java.util.Calendar;
import java.util.TimeZone;


/**
 * @program: sat-manager-cloud
 * @description: 卫星相关时间计算
 * @author: JiachengLai
 * @create: 2023-12-06
 **/
public class SatelliteTimeUtil {

    /**
     * 计算GPS类型时间并返回Timestamp。
     *
     * @param gpsWeek   GPS时间周
     * @param gpsSecond GPS时间秒
     * @return 计算后的GPS时间，以Timestamp类型表示
     */
    public static Timestamp calculateGpsTime(long gpsWeek, double gpsSecond) {
        // 定义GPS周的秒数
        final double secondsPerWeek = 604800.0; // 一周有604800秒

        // 计算GPS时间的总秒数
        double totalSeconds = (gpsWeek * secondsPerWeek) + gpsSecond;

        // GPS起始时间是1980年1月6日，将其转换为毫秒
        long gpsEpochMillis = 315964800000L; // 1980年1月6日的毫秒数

        // 计算GPS类型时间的毫秒值
        long gpsTimeMillis = (long) (gpsEpochMillis + (totalSeconds * 1000.0));

        // 转换为北京时间，增加8小时
        return new Timestamp(gpsTimeMillis + 28800000);
    }

    /**
     * 计算GLONASS时间对应的Timestamp。
     *
     * @param glonassDays    自最近一次闰年至今的GLONASS累积日数
     * @param glonassSeconds GLONASS日内累积秒数
     * @return 对应的Timestamp
     */
    public static Timestamp calculateGlonassTime(int glonassDays, int glonassSeconds) {
        // 获取当前年份
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);

        // 寻找最近的闰年
        int leapYear = findRecentLeapYear(currentYear);

        // 设置Calendar为最近的闰年的1月1日
        Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        calendar.set(leapYear, Calendar.JANUARY, 1, 0, 0, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        // 增加GLONASS累积日数
        calendar.add(Calendar.DAY_OF_YEAR, glonassDays - 1); // 减1因为GLONASS日是从0开始计数的

        // 增加GLONASS累积秒数
        calendar.add(Calendar.SECOND, glonassSeconds);

        // 转换为北京时间，增加8小时
        return new Timestamp(calendar.getTimeInMillis() + 28800000);
    }

    /**
     * 计算BDT（BeiDou Time）类型时间并返回Timestamp对象。
     *
     * @param bdsWeek    BDS时间周
     * @param bdsSeconds BDS时间秒
     * @return Timestamp对象表示的BDT时间
     */
    public static Timestamp calculateBDTTime(int bdsWeek, double bdsSeconds) {
        // BDT时间基准日期（1980-01-06）的毫秒表示
        long bdtBaseMillis = Timestamp.valueOf("1980-01-06 00:00:00").getTime();

        // 计算总毫秒数
        long totalMillis = ((long) bdsWeek * 7 * 24 * 60 * 60 * 1000) + (long) (bdsSeconds * 1000);

        // 计算BDT时间的毫秒表示
        long bdtMillis = bdtBaseMillis + totalMillis;

        // 转换为北京时间，增加8小时
        return new Timestamp(bdtMillis + 28800000);
    }

    /**
     * 将UTC累计时间转换为北京时间的Timestamp。
     *
     * @param sec UTC累计秒，以2020年1月1日0时0分0秒作为起点
     * @param us  累计微秒
     * @return 对应的北京时间Timestamp
     */
    private static Timestamp calcStarAttitudeDataTime(int sec, int us) {
        // 定义基准时间：2020年1月1日0时0分0秒
        Calendar baseTime = Calendar.getInstance();
        baseTime.set(2020, Calendar.JANUARY, 1, 0, 0, 0);
        baseTime.set(Calendar.MILLISECOND, 0);

        // 将累计秒和微秒加到基准时间上
        long timeInMillis = baseTime.getTimeInMillis() + sec * 1000L + us / 1000;

        // 转换为北京时间，增加8小时
        return new Timestamp(timeInMillis + 28800000);
    }

    /**
     * 寻找最近的闰年。
     *
     * @param year 当前年份
     * @return 最近的闰年
     */
    private static int findRecentLeapYear(int year) {
        while (year >= 1980) {
            if (DateUtil.isLeapYear(year)) {
                return year;
            }
            year--;
        }
        return 1980; // GLONASS时间的起始年份
    }
}
