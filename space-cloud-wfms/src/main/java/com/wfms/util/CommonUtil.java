package com.wfms.util;

import cn.hutool.core.date.LocalDateTimeUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wfms.entity.BDate;
import com.wfms.enums.HolidayType;
import com.wfms.vo.process.ProcessNodeVo;
import io.swagger.models.auth.In;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Getter
@Component
public class CommonUtil {

    public static <T> List<T> newArrayList(int size, T data) {
        List<T> list = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            list.add(data);
        }
        return list;
    }

    public static Integer ACCESS_CODE = 1;
    public static Integer UN_ACCESS_CODE = 0;

    public static boolean isAccess(Integer accessStatus) {
        return accessStatus.equals(ACCESS_CODE);
    }

    public static Integer calcBetweenHour(LocalDateTime startTime, LocalDateTime endTime) {
        return calcBetweenHour(startTime, endTime, Arrays.asList(HolidayType.WEEK_END, HolidayType.HOLIDAY));
    }

    /**
     * 根据节假日设置，计算起始时间点
     *
     * @param dateTime   开始时间
     * @param calcHour   工时
     * @param holidayCfg 假日配置
     * @param isPlus     ture: 往后找 || false: 往前找
     * @return
     */
    public static LocalDateTime calcTime(LocalDateTime dateTime, Integer calcHour, List<HolidayType> holidayCfg, boolean isPlus) {
        if (calcHour == 0) {
            return dateTime;
        }
        //包含节假日和双休
        LocalDateTime calcTime = isPlus ? dateTime.plusMinutes(calcHour) : dateTime.minusMinutes(calcHour);
        if (holidayCfg.contains(HolidayType.HOLIDAY)
                && holidayCfg.contains(HolidayType.WEEK_END)) {
            return calcTime;
        }
        //包含节假日，但是不包含双休
        if (holidayCfg.contains(HolidayType.HOLIDAY)) {
            return calcStartTime(dateTime, calcHour, isPlus, HolidayType.WEEK_END);
        }
        if (holidayCfg.contains(HolidayType.WEEK_END)) {
            return calcStartTime(dateTime, calcHour, isPlus, HolidayType.HOLIDAY);
        }
        return calcStartTime(dateTime, calcHour, isPlus, HolidayType.WEEK_END, HolidayType.HOLIDAY);
    }

    public static int HOUR_UNIT = 1;
    public static int DAY_UNIT = 1;
    public static int MINUTE_UNIT = 1;

    private static LocalDateTime calcStartTime(LocalDateTime startTime, Integer checkHour, boolean isPlus, HolidayType... holidayType) {
//        AtomicInteger dayAtomic = new AtomicInteger(0);
//        LocalDateTime checkTime = startTime;
//        List<HolidayType> holidayTypeList = Arrays.asList(holidayType);
//        while (dayAtomic.get() != checkHour) {
//            if (!isPlus) {
//                checkTime = checkTime.minusHours(HOUR_UNIT);
//            }
//            BDate bDate = CacheUtil.instance.getDateCacheMap().get(checkTime.toLocalDate());
//            if (!holidayTypeList.contains(bDate.getDayCode())) {
//                dayAtomic.getAndAdd(HOUR_UNIT);
//            }
//            if (isPlus) {
//                checkTime = checkTime.plusHours(HOUR_UNIT);
//            }
//        }
        List<HolidayType> holidayTypeList = Arrays.asList(holidayType);
        LocalDateTime checkTime = calcMinutesSkippingNonWorkingDays(startTime, checkHour, holidayTypeList, isPlus);
        return checkTime;
    }


    public static int calcBetweenHour(LocalDateTime startTime, LocalDateTime endTime, List<HolidayType> holidayCfg) {
        if (startTime.equals(endTime)) {
            return 0;
        }
        //包含节假日和双休
        if (holidayCfg.contains(HolidayType.HOLIDAY) && holidayCfg.contains(HolidayType.WEEK_END)) {
            return (int) LocalDateTimeUtil.between(startTime, endTime, ChronoUnit.MINUTES);
        }
        //包含节假日，但是不包含双休
        if (holidayCfg.contains(HolidayType.HOLIDAY)) {
            return calcBetweenMinutes(startTime, endTime, HolidayType.WEEK_END);
        }
        if (holidayCfg.contains(HolidayType.WEEK_END)) {
            return calcBetweenMinutes(startTime, endTime, HolidayType.HOLIDAY);
        }
        return calcBetweenMinutes(startTime, endTime, HolidayType.HOLIDAY, HolidayType.WEEK_END);
    }

/*    private static int calcBetweenMinutes(LocalDateTime startTime, LocalDateTime endTime, HolidayType... holidayTypes) {
        List<HolidayType> holidayTypeList = Arrays.asList(holidayTypes);
        LocalDateTime maxTime = startTime.isAfter(endTime) ? startTime : endTime;
        LocalDateTime minTime = startTime.isAfter(endTime) ? endTime : startTime;
        AtomicInteger dayAtomic = new AtomicInteger(0);
        LocalDateTime checkTime = minTime;
        while (!checkTime.equals(maxTime)) {
            BDate bDate = CacheUtil.instance.getDateCacheMap().get(checkTime.toLocalDate());
            if (!holidayTypeList.contains(bDate.getDayCode())) {
                dayAtomic.incrementAndGet();
            }
            checkTime = checkTime.plusMinutes(1);
        }
        int calcHour = dayAtomic.get();
        if (maxTime.equals(startTime)) {
            return -calcHour;
        }
        return calcHour;
    }*/

    public static String betweenTimeDesc(LocalDateTime start, LocalDateTime end) {
        long day = 60 * 60 * 24, hour = 60 * 60, minutes = 60;
        long betweenSeconds = Math.abs(LocalDateTimeUtil.between(start, end, ChronoUnit.SECONDS));

        long subDay = betweenSeconds / day;
        betweenSeconds = betweenSeconds - subDay * day;

        long subHour = betweenSeconds / hour;
        betweenSeconds = betweenSeconds - subHour * hour;

        long subMinutes = betweenSeconds / minutes;
        betweenSeconds = betweenSeconds - subMinutes * minutes;

        if (subDay > 0) {
            return String.format("%s天%s时%s分%s秒", subDay, subHour, subMinutes, betweenSeconds);
        } else if (subHour > 0) {
            return String.format("%s时%s分%s秒", subHour, subMinutes, betweenSeconds);
        } else if (subMinutes > 0) {
            return String.format("%s分%s秒", subMinutes, betweenSeconds);
        }
        return String.format("%s秒", betweenSeconds);
    }

    /**
     * 返回两个LocalDate之间的所有日期，包括起始日期和结束日期。
     * 如果两个日期相等，也会返回该日期。
     *
     * @param startDate 起始日期
     * @param endDate   结束日期
     * @return 包含所有日期的List
     */
    public static List<LocalDate> getDatesBetween(LocalDate startDate, LocalDate endDate) {
        List<LocalDate> dateList = new ArrayList<>();
        // 如果开始日期和结束日期相等，直接添加
        if (!startDate.isAfter(endDate)) {
            LocalDate currentDate = startDate;
            // 从起始日期到结束日期逐天添加日期到列表
            while (!currentDate.isAfter(endDate)) {
                dateList.add(currentDate);
                currentDate = currentDate.plusDays(1); // 每次加一天
            }
        }
        return dateList;
    }

    public static void putDayTotal(LocalDateTime startDate, LocalDateTime endDate, ProcessNodeVo nodeVo) {
        int betDay = Math.toIntExact(LocalDateTimeUtil.between(startDate, endDate, ChronoUnit.DAYS));
        AtomicInteger dayAtomic = new AtomicInteger(0);
        if (!startDate.isAfter(endDate)) {
            LocalDateTime currentDate = startDate;
            // 从起始日期到结束日期逐天添加日期到列表
            while (currentDate.isBefore(endDate)) {
                BDate bDate = CacheUtil.instance.getDateCacheMap().get(currentDate.toLocalDate());
                if (bDate.getDayCode().isWork()) {
                    dayAtomic.incrementAndGet();
                }
                currentDate = currentDate.plusDays(1); // 每次加一天
            }
        }
        nodeVo.putData(betDay, dayAtomic.get(), betDay - dayAtomic.get());
    }

    /**
     * 返回两个 LocalDateTime 中较大的一个
     *
     * @param dateTime1 第一个 LocalDateTime
     * @param dateTime2 第二个 LocalDateTime
     * @return 较大的 LocalDateTime
     */
    public static LocalDateTime getMaxLocalDateTime(LocalDateTime dateTime1, LocalDateTime dateTime2) {
        return dateTime1.isAfter(dateTime2) ? dateTime1 : dateTime2;
    }

    public static <T> Page<T> copyPage(Page<?> srcPage, List<T> dataList) {
        Page<T> retPage = new Page<>(srcPage.getCurrent(), srcPage.getSize(), srcPage.getTotal());
        retPage.setRecords(dataList);
        return retPage;
    }


    public static LocalDateTime calcMinutesSkippingNonWorkingDays(
            LocalDateTime start,
            long minutesToAdd,
            List<HolidayType> holidayTypeList,
            boolean isPlus) {

        // 拆分分钟为天、小时、分钟，目的是减少循环次数
        long totalDays = minutesToAdd / 1440;   // 总天数（1440分钟=1天）
        long remainingMinutes = minutesToAdd % 1440;    // 减去天数剩余的分钟数
        long hours = remainingMinutes / 60; // 剩余小时
        long mins = remainingMinutes % 60;  // 剩余分钟

        LocalDateTime current = start;

        // 阶段1：处理整日
        current = calcDaysSkipNonWorkingDays(current, totalDays, holidayTypeList, isPlus);

        // 阶段2：处理剩余小时
        current = calcHoursSkipNonWorkingDays(current, hours, holidayTypeList, isPlus);

        // 阶段3：处理剩余分钟
        current = calcMinutesSkipNonWorkingDays(current, mins, holidayTypeList, isPlus);

        return current;
    }


    // 处理整日（跳过非工作日）
    private static LocalDateTime calcDaysSkipNonWorkingDays(
            LocalDateTime current,
            long daysToAdd,
            List<HolidayType> holidayTypeList,
            boolean isPlus) {

        for (long i = 0; i < daysToAdd; i++) {
            if(isPlus) { // isPlus=true 加时间，否则 减时间
                current = current.plusDays(DAY_UNIT);
            } else {
                current = current.minusDays(DAY_UNIT);
            }
            // 工作日
            while (isNonWorkingDay(current.toLocalDate(), holidayTypeList)) {
                if(isPlus) {
                    current = current.plusDays(DAY_UNIT); // 跳过非工作日
                } else {
                    current = current.minusDays(DAY_UNIT); // 跳过非工作日
                }
            }
        }
        return current;
    }

    // 处理小时（处理跨天和非工作日）
    private static LocalDateTime calcHoursSkipNonWorkingDays(
            LocalDateTime current,
            long hoursToAdd,
            List<HolidayType> holidayTypeList,
            boolean isPlus) {

        for (long i = 0; i < hoursToAdd; i++) {
            LocalDateTime next;
            if(isPlus) {
                next = current.plusHours(HOUR_UNIT);
            } else {
                next = current.minusHours(HOUR_UNIT);
            }
            // 工作日
            if (isNonWorkingDay(next.toLocalDate(), holidayTypeList)) {
                // 如果下一小时跨到非工作日，直接跳到下一个工作日的同一时间
                next = adjustToNextWorkingDay(next, holidayTypeList, isPlus);
            }
            current = next;
        }
        return current;
    }

    // 处理分钟（处理跨天和非工作日）
    private static LocalDateTime calcMinutesSkipNonWorkingDays(
            LocalDateTime current,
            long minsToAdd,
            List<HolidayType> holidayTypeList,
            boolean isPlus) {

        for (long i = 0; i < minsToAdd; i++) {
            LocalDateTime next;
            if(isPlus) {
                next = current.plusMinutes(MINUTE_UNIT);
            } else {
                next = current.minusMinutes(MINUTE_UNIT);
            }
            // 工作日
            if (isNonWorkingDay(next.toLocalDate(), holidayTypeList)) {
                // 如果下一分钟跨到非工作日，直接跳到下一个工作日的同一时间
                next = adjustToNextWorkingDay(next, holidayTypeList, isPlus);
            }
            current = next;
        }
        return current;
    }

    // 调整到下一个工作日的同一时间
    private static LocalDateTime adjustToNextWorkingDay(
            LocalDateTime dateTime,
            List<HolidayType> holidayTypeList,
            boolean isPlus) {

        LocalDate date = dateTime.toLocalDate();
        do {
            if(isPlus) {
                date = date.plusDays(DAY_UNIT);
            } else {
                date = date.minusDays(DAY_UNIT);
            }
        } while (isNonWorkingDay(date, holidayTypeList));

        return LocalDateTime.of(date, dateTime.toLocalTime());
    }

    // 检查是否是非工作日
    private static boolean isNonWorkingDay(LocalDate checkTime, List<HolidayType> holidayTypeList) {
        // 是否非工作日按设定的来判断
        BDate bDate = CacheUtil.instance.getDateCacheMap().get(checkTime);
        if (holidayTypeList.contains(bDate.getDayCode())) {
            return true;
        }
        return false;
    }

    /**
     * 计算两个时间之间的分钟数，并跳过非工作日
     * 把分钟转换成处理天的方式，减少循环次数
     * 时间复杂度从 O(n分钟) 降低到 O(n天)
     * @param startTime
     * @param endTime
     * @param holidayTypes
     * @return
     */
    private static int calcBetweenMinutes(LocalDateTime startTime, LocalDateTime endTime, HolidayType... holidayTypes) {
        List<HolidayType> holidayTypeList = Arrays.asList(holidayTypes);
        LocalDateTime minTime = startTime.isBefore(endTime) ? startTime : endTime;
        LocalDateTime maxTime = startTime.isBefore(endTime) ? endTime : startTime;
        boolean isNegative = startTime.isAfter(endTime);

        LocalDate startDate = minTime.toLocalDate();
        LocalDate endDate = maxTime.toLocalDate();

        // 处理同一天的情况
        if (startDate.equals(endDate)) {
            if (isNonWorkingDay(startDate, holidayTypeList)) {
                return 0;
            } else {
                int minutes = (int) Duration.between(minTime, maxTime).toMinutes();
                return isNegative ? -minutes : minutes;
            }
        }

        // 收集分钟数
        long totalMinutes = 0;

        // 计算开始当天的分钟数
        if (!isNonWorkingDay(startDate, holidayTypeList)) {
            LocalDateTime endOfStartDay = startDate.plusDays(DAY_UNIT).atStartOfDay();
            totalMinutes += Duration.between(minTime, endOfStartDay).toMinutes();
        }

        // 计算中间完整天的分钟数
        LocalDate currentDate = startDate.plusDays(DAY_UNIT);
        while (currentDate.isBefore(endDate)) {
            if (!isNonWorkingDay(currentDate, holidayTypeList)) {
                totalMinutes += 1440; // 24*60
            }
            currentDate = currentDate.plusDays(DAY_UNIT);
        }

        // 计算结束当天的分钟数
        if (!isNonWorkingDay(endDate, holidayTypeList)) {
            LocalDateTime startOfEndDay = endDate.atStartOfDay();
            totalMinutes += Duration.between(startOfEndDay, maxTime).toMinutes();
        }

        return isNegative ? (int) -totalMinutes : (int) totalMinutes;
    }


}
