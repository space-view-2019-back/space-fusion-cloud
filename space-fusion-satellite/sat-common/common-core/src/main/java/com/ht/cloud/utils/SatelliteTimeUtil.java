package com.ht.cloud.utils;

import cn.hutool.core.date.DateUtil;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.TimeZone;


/**
 * @program: sat-manager-cloud
 * @description: 卫星相关时间计算
 * @author: JiachengLai
 * @create: 2023-12-06
 **/
public class SatelliteTimeUtil {

    private static Instant BDS_TIME = Instant.parse("2006-01-01T00:00:00Z");
    private static Instant STAR_TIME = Instant.parse("2020-01-01T00:00:00Z");
    private static Instant GPS_TIME = Instant.parse("1980-01-06T00:00:00Z");
    private static ZoneId UTC_8 = ZoneId.of("Asia/Shanghai");


    /**
     * 计算GPS类型时间并返回Timestamp。
     *
     * @param gpsWeek GPS时间周
     * @param gpsUs   GPS时间微秒(0.1)
     * @return 计算后的GPS时间，以Timestamp类型表示
     */
    public static Timestamp calculateGpsTime(long gpsWeek, long gpsUs) {
        Instant utcTime = GPS_TIME.plusSeconds(gpsWeek * 7 * 24 * 60 * 60 + gpsUs / 10000 / 1000);
        return Timestamp.from(utcTime.atZone(UTC_8).toInstant());
    }


    /**
     * 计算GPS类型时间并返回Timestamp。
     *
     * @param gpsWeek GPS时间周
     * @param gpsSec  GPS周内秒
     * @param gpsUs   GPS时间微秒(0.1)
     * @return 计算后的GPS时间，以Timestamp类型表示
     */
    public static Timestamp calculateGpsTime(long gpsWeek, long gpsSec, long gpsUs) {
        Instant utcTime = GPS_TIME.plusSeconds(gpsWeek * 7 * 24 * 60 * 60 + gpsSec + gpsUs / 10000 / 1000);
        return Timestamp.from(utcTime.atZone(UTC_8).toInstant());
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
     * @param bdsWeek BDS时间周
     * @param bdsUs   BDS时间微秒
     * @return Timestamp对象表示的BDT时间
     */
    public static Timestamp calculateBDTTime(int bdsWeek, long bdsUs) {
        Instant utcTime = BDS_TIME.plusSeconds(bdsWeek * 7 * 24 * 60 * 60 + bdsUs / 10000 / 1000);
        return Timestamp.from(utcTime.atZone(UTC_8).toInstant());
    }

    /**
     * 将UTC累计时间转换为北京时间的Timestamp。
     *
     * @param sec UTC累计秒，以2020年1月1日0时0分0秒作为起点
     * @param us  累计微秒
     * @return 对应的北京时间Timestamp
     */
    public static Timestamp calcStarAttitudeDataTime(int sec, int us) {
        Instant utcTime = STAR_TIME.plusSeconds(sec + us / 1000);
        return Timestamp.from(utcTime.atZone(UTC_8).toInstant());
    }

    /**
     * 将陀螺UTC累计时间转换为北京时间的Timestamp。
     *
     * @param sec  UTC累计秒，以2020年1月1日0时0分0秒作为起点
     * @param secs 秒小数
     * @return 对应的北京时间Timestamp
     */
    public static Timestamp calcStarGyroDataTime(int sec, int secs) {
        Instant utcTime = STAR_TIME.plusSeconds(sec + secs * 1000 / 22118400);
        return Timestamp.from(utcTime.atZone(UTC_8).toInstant());
    }

    /**
     * 将 UTC累计时间转换为北京时间的Timestamp。
     *
     * @param sec    UTC累计秒，以2020年1月1日0时0分0秒作为起点
     * @param millis 毫秒
     * @return 对应的北京时间Timestamp
     */
    public static Timestamp calcUTCTime(int sec, int millis) {
        Instant utcTime = STAR_TIME.plusSeconds(sec).plusMillis(millis);
        return Timestamp.from(utcTime.atZone(UTC_8).toInstant());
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
