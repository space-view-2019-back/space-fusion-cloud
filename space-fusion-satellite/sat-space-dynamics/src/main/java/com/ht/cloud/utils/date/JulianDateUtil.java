package com.ht.cloud.utils.date;

import cesiumlanguagewriter.JulianDate;
import org.orekit.time.AbsoluteDate;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Date;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-02-11
 **/
public class JulianDateUtil {
    /**
     * 将给定的UTC+8时区的LocalDateTime转换为UTC的JulianDate。
     *
     * @param localDateTime 以UTC+8时区表示的LocalDateTime对象。
     * @return 转换后的JulianDate对象。
     */
    public static JulianDate utc8ToJulianDate(LocalDateTime localDateTime) {
        return new JulianDate(localDateTime.atZone(ZoneId.of("Asia/Shanghai")));
    }

    /**
     * 将给定的UTC+8时区的Date转换为UTC的JulianDate。
     *
     * @param date 以UTC+8时区表示的Date对象。
     * @return 转换后的JulianDate对象。
     */
    public static JulianDate utc8ToJulianDate(Date date) {
        return new JulianDate(ZonedDateTime.ofInstant(date.toInstant(), ZoneId.of("Asia/Shanghai")));
    }

    /**
     * 将Orekit库中的UTC的AbsoluteDate对象转换为UTC的JulianDate
     *
     * @param absoluteDate Orekit库中的AbsoluteDate对象。
     * @return 转换后的JulianDate对象。
     */
    public static JulianDate toJulianDate(AbsoluteDate absoluteDate) {
        return utc8ToJulianDate(AbsoluteDateUtil.toUTC8LocaldateTime(absoluteDate));
    }
}
