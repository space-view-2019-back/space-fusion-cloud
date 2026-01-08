package com.sf.core.utils;

import cn.hutool.core.date.DateTime;
import com.sf.core.exception.InvalidParamException;

import java.io.File;
import java.sql.Timestamp;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * @program: sat_manager
 * @description: 时间工具类
 * @author: JiachengLai
 * @create: 2020-06-04
 **/

public class DateUtil extends cn.hutool.core.date.DateUtil {
    // 一秒有1000毫秒
    static final long MILLISECONDS_IN_A_SECOND = 1000L;

    // 一分钟有60 * 1000 = 60000毫秒
    static final long MILLISECONDS_IN_A_MINUTE = 60 * MILLISECONDS_IN_A_SECOND;

    // 一小时有60 * 60 * 1000 = 3600000毫秒
    static final long MILLISECONDS_IN_AN_HOUR = 60 * MILLISECONDS_IN_A_MINUTE;

    // 一天有24 * 60 * 60 * 1000 = 86400000毫秒
    static final long MILLISECONDS_IN_A_DAY = 24 * MILLISECONDS_IN_AN_HOUR;

    // 一周有7 * 24 * 60 * 60 * 1000 = 86400000毫秒
    static final long MILLISECONDS_IN_A_WEEK = 7 * MILLISECONDS_IN_A_DAY;

    /**
     * 根据时间格式获取当前时间，默认pattern为：yyyy-MM-dd HH:mm:ss
     */
    public static String formatByDefault(Date date) {
        return format(date, "yyyy-MM-dd HH:mm:ss");
    }

    /**
     * 根据时间戳，默认pattern为：yyyy-MM-dd HH:mm:ss
     */
    public static String formatByDefault(long timestamp, String format) {
        return format(toLocalDateTime(timestamp), format);
    }

    /**
     * 根据时间戳，默认pattern为：yyyy-MM-dd HH:mm:ss
     */
    public static String formatByDefault(long timestamp) {
        return format(toLocalDateTime(timestamp), "yyyy-MM-dd HH:mm:ss");
    }

    /**
     * 根据时间格式获取当前时间，精确时间
     *
     * @param timestamp 时间戳，以毫秒为单位
     */
    public static String formatAccurately(Timestamp timestamp) {
        return format(timestamp, "yyyy-MM-dd HH:mm:ss.SSS");
    }

    /**
     * 根据时间格式获取当前时间，精确时间
     */
    public static String formatAccurately(LocalDateTime localDateTime) {
        return format(localDateTime, "yyyy-MM-dd HH:mm:ss.SSS");
    }

    /**
     * 根据时间格式获取当前时间，精确时间
     *
     * @param timestamp 时间戳，以毫秒为单位
     */
    public static String formatByDefault(Timestamp timestamp) {
        return format(timestamp, "yyyy-MM-dd HH:mm:ss");
    }

    /**
     * 根据时间格式获取当前时间，默认pattern为：yyyy-MM-dd HH:mm:ss
     */
    public static String formatByDefault(LocalDateTime localDateTime) {
        return format(localDateTime, "yyyy-MM-dd HH:mm:ss");
    }

    /**
     * 根据Date获取Calendar
     */
    public static Calendar toCalendar(Date date) {
        Calendar calendar = Calendar.getInstance();  // 默认是当前日期
        calendar.setTime(date);
        return calendar;
    }

    /**
     * 根据Date字符串获取Calendar
     */
    public static Calendar toCalendar(String dateStr, String pattern) {
        SimpleDateFormat format = new SimpleDateFormat(pattern);
        Date date;
        try {
            date = format.parse(dateStr);
        } catch (ParseException e) {
            return null;
        }
        Calendar calendar = Calendar.getInstance();  // 默认是当前日期
        calendar.setTime(date);
        return calendar;
    }

    /**
     * localDateTime转Date
     */
    public static Date toDate(LocalDateTime localDateTime) {
        ZonedDateTime zonedDateTime = localDateTime.atZone(ZoneId.of("Asia/Shanghai"));
        return Date.from(zonedDateTime.toInstant());
    }

    /**
     * 时间戳转LocalDateTime
     */
    public static LocalDateTime toLocalDateTime(Timestamp timestamp) {
        // 将Timestamp转换为中国时区的ZonedDateTime
        ZonedDateTime zonedDateTime = timestamp.toInstant().atZone(ZoneId.of("Asia/Shanghai"));
        // 从ZonedDateTime中提取出LocalDateTime
        return zonedDateTime.toLocalDateTime();
    }

    /**
     * 时间戳转LocalDateTime
     */
    public static LocalDateTime toLocalDateTime(long timestamp) {
        Instant instant = Instant.ofEpochMilli(timestamp);
        return LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
    }

    /**
     * 字符串按指定格式转LocalDateTime(yyyy-MM-dd HH:mm:ss)
     */
    public static LocalDateTime toLocalDateTime(CharSequence dateStr) {
        DateTimeFormatter df = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        return LocalDateTime.parse(dateStr, df);
    }

    /**
     * 字符串按指定格式转LocalDateTime
     */
    public static LocalDateTime toLocalDateTime(CharSequence dateStr, String format) {
        DateTimeFormatter df = DateTimeFormatter.ofPattern(format);
        return LocalDateTime.parse(dateStr, df);
    }

    /**
     * 字符串按指定格式转Timestamp对象。
     *
     * @param dateStr 要转换的日期字符串
     * @param format  日期字符串的格式
     */
    public static Timestamp toTimestamp(String dateStr, String format) {
        SimpleDateFormat sdf = new SimpleDateFormat(format);
        Date date;
        try {
            date = sdf.parse(dateStr.toString());
        } catch (ParseException e) {
           throw new InvalidParamException(e.getMessage());
        }
        return new Timestamp(date.getTime());
    }

    /**
     * 将LocalDateTime转Timestamp
     */
    public static Timestamp toTimestamp(LocalDateTime localDateTime) {
        return Timestamp.from(localDateTime.atZone(ZoneId.of("Asia/Shanghai")).toInstant());
    }

    /**
     * 根据字符串转成对应的Date，默认pattern为：yyyy-MM-dd HH:mm:ss
     */
    public static Date toDate(String dateStr, String pattern) {
        if (StrUtil.isBlank(pattern)) {
            pattern = "yyyy-MM-dd HH:mm:ss";
        }
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat(pattern);
        try {
            return simpleDateFormat.parse(dateStr);
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * 获得一天的开始时间
     */
    public static LocalDateTime beginOfDay(LocalDateTime localDateTime) {
        DateTime beginOfDay = beginOfDay(toDate(localDateTime));
        return toLocalDateTime(beginOfDay);
    }

    /**
     * 获得一月的开始时间
     */
    public static LocalDateTime beginOfMonth(LocalDateTime localDateTime) {
        DateTime beginOfMonth = beginOfMonth(toDate(localDateTime));
        return toLocalDateTime(beginOfMonth);
    }

    /**
     * 获得一天的结束时间
     */
    public static LocalDateTime endOfDay(LocalDateTime localDateTime) {
        DateTime endOfDay = endOfDay(toDate(localDateTime));
        return toLocalDateTime(endOfDay);
    }

    /**
     * 清除LocalDateTime的毫秒值
     */
    public static LocalDateTime emptyMillisecond(LocalDateTime localDateTime) {
        String format = DateUtil.formatByDefault(localDateTime);
        return DateUtil.toLocalDateTime(format, "yyyy-MM-dd HH:mm:ss");
    }

    /**
     * LocalDateTime转Corn
     */
    public static String toCorn(LocalDateTime localDateTime) {
        String dateFormat = "ss mm HH dd MM ? yyyy";
        return DateUtil.format(localDateTime, dateFormat);
    }

    /**
     * 获取当前时间（无毫秒值）
     */
    public static LocalDateTime nowWithoutMillisecond() {
        LocalDateTime now = LocalDateTime.now();
        return emptyMillisecond(now);
    }

    /**
     * 判断一个时间是否在一个时间段内（支持start、end时间顺序互换）
     */
    public static boolean isIn(LocalDateTime time, LocalDateTime start, LocalDateTime end) {
        /* 若start、end顺序错乱，调换顺序 */
        if (start.isAfter(end)) {
            LocalDateTime temp = start;
            start = end;
            end = temp;
        }

        return time.toEpochSecond(ZoneOffset.of("+8")) >= start.toEpochSecond(ZoneOffset.of("+8"))
                && time.toEpochSecond(ZoneOffset.of("+8")) <= end.toEpochSecond(ZoneOffset.of("+8"));
    }

    /**
     * 根据GPS周、GPS秒获取当前时间
     */
    public static LocalDateTime getGPSTime(int week, long second) {
        LocalDateTime init = toLocalDateTime("1980-01-06 00:00:00");
        return init.plusWeeks(week).plusSeconds(second).plusHours(8);
    }

    public static LocalDateTime getPointTime(LocalDateTime init, int week, long second) {
        return init.plusWeeks(week).plusSeconds(second).plusHours(8);
    }

    /**
     * 比较两个LocalDateTime
     * date1 <  date2 -1
     * date1 == date2  0
     * date1 >  date2  1
     */
    public static int compare(LocalDateTime date1, LocalDateTime date2) {
        if (date1.isBefore(date2)) {
            return -1;
        } else if (date1.isAfter(date2)) {
            return 1;
        } else {
            return 0;
        }
    }

    /**
     * 分割一段时间，每n月分割一次
     */
    public static List<LocalDateTime[]> splitByMonth(LocalDateTime startTime, LocalDateTime endTime, int monthInteval) {
        List<LocalDateTime[]> result = new ArrayList<>();
        LocalDateTime tempTime = startTime;
        while (true) {
            tempTime = tempTime.plusMonths(monthInteval);
            if (tempTime.isAfter(endTime)) {
                result.add(new LocalDateTime[]{tempTime.minusMonths(monthInteval), endTime});
                break;
            } else {
                result.add(new LocalDateTime[]{tempTime.minusMonths(monthInteval), tempTime});
                if (DateUtil.compare(tempTime, endTime) == 0) {
                    break;
                }
            }
        }
        return result;
    }

    /**
     * 分割一段时间，每n天分割一次
     */
    public static List<LocalDateTime[]> splitByDay(LocalDateTime startTime, LocalDateTime endTime, int dayInterval) {
        List<LocalDateTime[]> result = new ArrayList<>();
        LocalDateTime tempTime = startTime;
        while (true) {
            tempTime = tempTime.plusDays(dayInterval);
            if (tempTime.isAfter(endTime)) {
                result.add(new LocalDateTime[]{tempTime.minusDays(dayInterval), endTime});
                break;
            } else {
                result.add(new LocalDateTime[]{tempTime.minusDays(dayInterval), tempTime});
                if (DateUtil.compare(tempTime, endTime) == 0) {
                    break;
                }
            }
        }
        return result;
    }

    /**
     * 分割一段时间，每n小时分割一次
     */
    public static List<LocalDateTime[]> splitByHour(LocalDateTime startTime, LocalDateTime endTime, int hourInterval) {
        List<LocalDateTime[]> result = new ArrayList<>();
        LocalDateTime tempTime = startTime;
        while (true) {
            tempTime = tempTime.plusHours(hourInterval);
            if (tempTime.isAfter(endTime)) {
                result.add(new LocalDateTime[]{tempTime.minusHours(hourInterval), endTime});
                break;
            } else {
                result.add(new LocalDateTime[]{tempTime.minusHours(hourInterval), tempTime});
                if (DateUtil.compare(tempTime, endTime) == 0) {
                    break;
                }
            }
        }
        return result;
    }

    /**
     * 分割一段时间，每n秒分割一次
     */
    public static List<LocalDateTime[]> splitBySecond(LocalDateTime startTime, LocalDateTime endTime, int secInterval) {
        List<LocalDateTime[]> result = new ArrayList<>();
        LocalDateTime tempTime = startTime;
        while (true) {
            tempTime = tempTime.plusSeconds(secInterval);
            if (tempTime.isAfter(endTime)) {
                result.add(new LocalDateTime[]{tempTime.minusSeconds(secInterval), endTime});
                break;
            } else {
                result.add(new LocalDateTime[]{tempTime.minusSeconds(secInterval), tempTime});
                if (DateUtil.compare(tempTime, endTime) == 0) {
                    break;
                }
            }
        }
        return result;
    }

    /**
     * utc时间转北京时间
     */
    public static LocalDateTime utcTimeToBeijingTime(LocalDateTime utcTime) {
        return utcTime.plusHours(8);
    }

    /**
     * 北京时间转UTC时间
     */
    public static LocalDateTime beijingTimeToUtcTime(LocalDateTime beijingTime) {
        return beijingTime.minusHours(8);
    }

    /**
     * 纳秒转毫秒
     */
    public static Double nano2ms(Long nano) {
        return nano * 1.0 / 1000000;
    }

    /**
     * 将LocalDateTime转UnixTimestamp
     */
    public static Long getUnixTime(LocalDateTime dateTime) {
        if (dateTime == null) {
            return 0L;
        }
        return dateTime.toInstant(ZoneOffset.of("+8")).toEpochMilli();
    }

    /**
     * 将LocalDateTime转UnixTimestamp
     */
    public static Long getUnixSecTime(LocalDateTime dateTime) {
        return getUnixTime(dateTime)/1000;
    }

    /**
     * 累加指定毫秒值到给定的Timestamp对象。
     *
     * @param timestamp    要累加的Timestamp对象
     * @param milliSeconds 要累加的毫秒值
     * @return 累加指定毫秒值后的Timestamp对象
     */
    public static Timestamp plusMilliseconds(Timestamp timestamp, long milliSeconds) {
        if (milliSeconds == 0) {
            return timestamp;
        }
        return new Timestamp(timestamp.getTime() + milliSeconds);
    }

    /**
     * 累加指定秒值到给定的Timestamp对象。
     *
     * @param timestamp 要累加的Timestamp对象
     * @param seconds   要累加的秒值
     * @return 累加指定秒值后的Timestamp对象
     */
    public static Timestamp plusSeconds(Timestamp timestamp, long seconds) {
        if (seconds == 0) {
            return timestamp;
        }
        return new Timestamp(timestamp.getTime() + seconds * MILLISECONDS_IN_A_SECOND);
    }

    /**
     * 累加指定分钟数到给定的Timestamp对象。
     *
     * @param timestamp 要累加的Timestamp对象
     * @param minutes   要累加的分钟数
     * @return 累加指定分钟数后的Timestamp对象
     */
    public static Timestamp plusMinutes(Timestamp timestamp, int minutes) {
        if (minutes == 0) {
            return timestamp;
        }
        return new Timestamp(timestamp.getTime() + minutes * MILLISECONDS_IN_A_MINUTE);
    }

    /**
     * 累加指定天数到给定的Timestamp对象。
     *
     * @param timestamp 要累加的Timestamp对象
     * @param days      要累加的天数
     * @return 累加指定天数后的Timestamp对象
     */
    public static Timestamp plusDays(Timestamp timestamp, int days) {
        if (days == 0) {
            return timestamp;
        }
        return new Timestamp(timestamp.getTime() + days * MILLISECONDS_IN_A_DAY);
    }

    /**
     * 将给定的Timestamp对象累加指定的周数。
     *
     * @param timestamp 要累加的Timestamp对象
     * @param weeks     要累加的周数
     * @return 累加指定周数后的Timestamp对象
     */
    public static Timestamp plusWeeks(Timestamp timestamp, int weeks) {
        if (weeks == 0) {
            return timestamp;
        }
        return new Timestamp(timestamp.getTime() + weeks * MILLISECONDS_IN_A_WEEK);
    }

    /**
     * 累加指定月数到给定的Timestamp对象。
     *
     * @param timestamp 要累加的Timestamp对象
     * @param months    要累加的月数
     * @return 累加指定月数后的Timestamp对象
     */
    public static Timestamp plusMonths(Timestamp timestamp, int months) {
        if (months == 0) {
            return timestamp;
        }
        return Timestamp.valueOf(timestamp.toLocalDateTime().plusMonths(months));
    }

    /**
     * 计算两个Timestamp之间的间隔秒值。
     *
     * @param start 开始时间戳
     * @param end   结束时间戳
     * @return 秒数差值
     */
    public static long durationSeconds(Timestamp start, Timestamp end) {
        long startMillis = start.getTime();

        return durationSeconds(startMillis, end);
    }

    /**
     * 计算两个Timestamp之间的间隔秒值。
     *
     * @param startMillis 开始时间(毫秒)
     * @param end         结束时间戳
     * @return 秒数差值
     */
    public static long durationSeconds(long startMillis, Timestamp end) {
        long endMillis = end.getTime();
        long differenceMillis = endMillis - startMillis;
        return differenceMillis / MILLISECONDS_IN_A_SECOND;
    }

    /**
     * 计算两个Timestamp之间的天数差值。
     *
     * @param start 开始时间戳
     * @param end   结束时间戳
     * @return 天数差值
     */
    public static long durationDays(Timestamp start, Timestamp end) {
        long startMillis = start.getTime();
        long endMillis = end.getTime();
        long differenceMillis = endMillis - startMillis;
        return differenceMillis / MILLISECONDS_IN_A_DAY;
    }

    /**
     * 获取两个时间的中间时刻。
     *
     * @param startTime 开始时间，类型为LocalDateTime
     * @param endTime   结束时间，类型为LocalDateTime
     * @return 两个时间的中间时刻，类型为LocalDateTime
     */
    public static LocalDateTime getMiddleTime(LocalDateTime startTime, LocalDateTime endTime) {
        // 计算开始时间和结束时间之间的总持续时间
        long totalDurationSeconds = startTime.until(endTime, ChronoUnit.SECONDS);

        // 将一半的持续时间加到开始时间上以找到中间时刻
        return startTime.plusSeconds(totalDurationSeconds / 2);
    }

    public static void main(String[] args) {
        String data = "综合题库\n" +
                "6月质量应知应会考试试卷\n" +
                "题库导入题目模板.xlsx\n" +
                "2025年5月质量应知应会考试\n" +
                "题库导入题目模板1\n" +
                "题库导入题目模板0\n" +
                "2025年4月质量应知应会考试\n" +
                "有限空间考试\n" +
                "危化品考题\n" +
                "静电防护考题\n" +
                "1-3月质量应知应会题库-通用\n" +
                "1-3月质量应知应会考试题库-AIT\n" +
                "2024年10月质量应知应会考试（通用）\n" +
                "2024年10月质量应知应会考试（设计人员、管理）\n" +
                "2024年9月质量应知应会考试\n" +
                "型号两总安全考试\n" +
                "2024年安全标准化-安全管理知识题库\n" +
                "2024年安全标准化-基础安全知识题库\n" +
                "8月质量应知应会考试\n" +
                "2024年8月安全保密考试题库\n" +
                "6月质量应知应会考试-总体、系统\n" +
                "6月质量应知应会考试-AIT、科质\n" +
                "2024年7月安全保密考试题库\n" +
                "质量应知应会5月专题考试-三部\n" +
                "质量应知应会5月专题考试-二部\n" +
                "质量应知应会5月专题考试-检验\n" +
                "质量应知应会5月专题考试-科\n" +
                "质量应知应会5月专题考试-一部\n" +
                "2024年05月安全保密考试题库-技术类\n" +
                "2024年05月安全保密考试题库-管理类\n" +
                "职业健康\n" +
                "质量培训专题-技术风险分析\n" +
                "质量应知应会4月专项考试——科\n" +
                "质量应知应会4月专项考试——检验\n" +
                "质量应知应会4月专项考试-三部\n" +
                "质量应知应会4月专项考试-二部\n" +
                "质量应知应会4月专项考试——一部\n" +
                "质量培训专题考试-持续改进、追求精益\n" +
                "2024年04月安全保密考试题库-管理类\n" +
                "2024年04月安全保密考试题库-技术类\n" +
                "2024年3月质量应知应会考试——“22条”专项\n" +
                "2024年1-2月质量应知应会考试试卷\n" +
                "2024年01月安全保密考试题库-管理类\n" +
                "2024年01月安全保密考试题库-技术类\n" +
                "型号发射场参试人员安全考试题库\n" +
                "质量应知应会考试10-12月\n" +
                "新员工静电防护管理体系考题\n" +
                "2023年12月安全保密考试题库-技术类\n" +
                "2023年12月安全保密考试题库-管理类\n" +
                "2023年11月安全保密考试题库-管理类\n" +
                "2023年11月安全保密考试题库-技术类\n" +
                "2023年10月安全保密考试题库-技术类\n" +
                "2023年10月安全保密考试题库-管理类\n" +
                "2023年9月安全保密考试题库-管理类\n" +
                "2023年9月安全保密考试题库-技术类\n" +
                "2023年安全保密考试题库-技术类\n" +
                "2023年安全保密考试题库-管理类\n" +
                "2023年07月保密考试\n" +
                "2023年7月安全生产考试\n" +
                "2023年6月保密考试\n" +
                "2023年6月安全考试\n" +
                "2023年5月保密考试\n" +
                "2023年5月质量应知应会考试\n" +
                "2023年5月安全考试\n" +
                "2023年4月质量应知应会题库\n" +
                "2023年4月保密考试\n" +
                "2023年4月安全考试\n" +
                "2023年3月保密考试\n" +
                "2023年3月安全考试\n" +
                "《宇航产品装配控制程序》考核题库\n" +
                "科研质量部检验室质量专题周暨检验能力提升考试 2023年第一期（总第四期）\n" +
                "2023年2月安全生产全员考试\n" +
                "2023年2月质量应知应会考试题库\n" +
                "EPA管理员考试题库\n" +
                "2023年1月安全生产考试\n" +
                "2023年1月质量应知应会题库\n" +
                "（必考）2022年12月安全生产考试\n" +
                "（非必考）题库--2022年12月安全生产考试\n" +
                "特种设备安全管理员\n" +
                "2022年12月质量应知应会题库\n" +
                "静电防护管理体系标准培训\n" +
                "（非必考）题库--11月安全生产考试\n" +
                "（非必考）题库--10月安全生产考试\n" +
                "2022年10月质量应知应会考试\n" +
                "第三期 2022科研质量部检验室质量专题周暨检验能力提升考试 多层制作及安装0\n" +
                "第三期 2022科研质量部检验室质量专题周暨检验能力提升考试 多层制作及安装\n" +
                "（非必考）题库--9月安全生产考试\n" +
                "党风廉政建设知识题\n" +
                "（非必考）题库--8月安全生产考试\n" +
                "第二期 2022科研质量部检验室质量专题周暨检验能力提升考试（公开）\n" +
                "2022年8月质量应知应会考试\n" +
                "题库-2022科研质量部检验室质量专题周暨检验能力提升考试（公开） 0\n" +
                "题库-2022科研质量部检验室质量专题周暨检验能力提升考试（公开）\n" +
                "（非必考）题库--7月安全生产考试\n" +
                "2022年7月质量应知应会考试\n" +
                "2022年6月安全生产考试\n" +
                "2022年6月质量应知应会考试题库\n" +
                "2022年5月质量应知应会题库\n" +
                "2022年4月质量应知应会考试题库\n" +
                "AIT现场安全保密要求题库\n" +
                "2022年3月安全生产题库\n" +
                "2022年3月质量应知应会考试\n" +
                "危险化学品暂存柜管理员\n" +
                "安全生产考试题库-2022年2月\n" +
                "2022年2月质量应知应会考试题库\n" +
                "静电防护考试\n" +
                "有限空间安全操作\n" +
                "安全生产考试-2022年1月\n" +
                "2022年1月质量应知应会考试题库\n" +
                "遥控起重机操作\n" +
                "2021年12月质量应知应会考试题库\n" +
                "2021年11月质量应知应会考试题库\n" +
                "2021年11月安全生产考试题库\n" +
                "质量应知应会考试题库\n" +
                "危化品考核\n" +
                "AIT现场安全保密要求\n" +
                "202109安全生产考试题库-设计、工艺\n" +
                "202109安全生产考试题库-综合\n" +
                "202109安全生产考试题库-总装总测\n" +
                "2021年9月安全生产考试-AIT工程部\n" +
                "题库导入题目模板";

        String path = "D:\\upload\\audio\\考试试卷导出";
        Arrays.stream(data.split("\n")).forEach(item->{
            FileUtil.mkdir(new File(path,item));
        });
    }

}