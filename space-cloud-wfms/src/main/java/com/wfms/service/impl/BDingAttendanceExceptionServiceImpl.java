package com.wfms.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.wfms.dao.mapper.BDingAttendanceExceptionMapper;
import com.wfms.entity.BDate;
import com.wfms.entity.BDingAttendanceException;
import com.wfms.entity.BDingAttendanceRecord;
import com.wfms.enums.HolidayType;
import com.wfms.service.IBDingAttendanceExceptionService;
import com.wfms.service.IBDingAttendanceRecordService;
import com.wfms.util.CacheUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 钉钉考勤异常记录表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-02-05
 */
@Slf4j
@Service
public class BDingAttendanceExceptionServiceImpl extends ServiceImpl<BDingAttendanceExceptionMapper, BDingAttendanceException> implements IBDingAttendanceExceptionService {

    /** 午休开始时间 12:00 */
    private static final LocalTime LUNCH_START = LocalTime.of(12, 0);
    /** 午休结束时间 13:30 */
    private static final LocalTime LUNCH_END = LocalTime.of(13, 30);
    /** 午休时长（分钟） */
    private static final long LUNCH_MINUTES = 90L;

    @Autowired
    private IBDingAttendanceRecordService dingAttendanceRecordService;

    // ==================== 对外接口 ====================

    /**
     * 计算指定日期所有用户的实际工时。
     *
     * @param date 工作日期
     * @return Map&lt;userId, 实际工时(小时)&gt;
     */
    @Override
    public Map<Long, BigDecimal> calculateWorkHoursForDate(LocalDate date) {
        Map<String, BigDecimal> rangeResult = calculateWorkHoursForRange(date, date, null);
        Map<Long, BigDecimal> result = new HashMap<>(rangeResult.size());
        for (Map.Entry<String, BigDecimal> entry : rangeResult.entrySet()) {
            // key 格式：userId_yyyyMMdd
            String userId = entry.getKey().split("_")[0];
            result.put(Long.valueOf(userId), entry.getValue());
        }
        return result;
    }

    /**
     * 计算指定日期指定用户的实际工时。
     *
     * @param date   工作日期
     * @param userId 用户 ID
     * @return 实际工时（小时）
     */
    @Override
    public BigDecimal calculateWorkHoursForDate(LocalDate date, Long userId) {
        Map<String, BigDecimal> rangeResult = calculateWorkHoursForRange(
                date, date, Collections.singletonList(userId));
        return rangeResult.getOrDefault(userId + "_" + LocalDateTimeUtil.format(date, DatePattern.PURE_DATE_PATTERN), BigDecimal.ZERO);
    }

    /**
     * 计算指定日期范围内所有用户的实际工时。
     *
     * @param startDate 开始日期（含）
     * @param endDate   结束日期（含）
     * @return Map，key = "userId_yyyyMMdd"，value = 实际工时(小时)
     */
    @Override
    public Map<String, BigDecimal> calculateWorkHoursForRange(LocalDate startDate, LocalDate endDate) {
        return calculateWorkHoursForRange(startDate, endDate, null);
    }

    /**
     * 计算指定日期范围内指定用户列表的实际工时。
     *
     * <p>计算规则：
     * <ul>
     *   <li><b>工作日-正常打卡</b>：上下班打卡时差 - 1.5h = 实际工时；
     *       若当天有部分请假，再扣除请假与打卡区间的重叠时长。</li>
     *   <li><b>工作日-全天请假</b>：实际工时 = 0。</li>
     *   <li><b>工作日-全天出差</b>：实际工时 = 8h（标准工作日）。</li>
     *   <li><b>工作日-无打卡但有公出/出差异常</b>：将异常时段截取到当天，
     *       如包含 12:00-13:30 则扣除 1.5h，结果即为当天工时。</li>
     *   <li><b>非工作日加班</b>：加班审批单与实际打卡取交集；交集如包含 12:00-13:30
     *       则扣除 1.5h；无打卡则不算加班。</li>
     * </ul>
     *
     * @param startDate  开始日期（含）
     * @param endDate    结束日期（含）
     * @param userIdList 用户 ID 列表；为 null 或空时查询全部用户
     * @return Map，key = "userId_yyyyMMdd"，value = 实际工时(小时)
     */
    @Override
    public Map<String, BigDecimal> calculateWorkHoursForRange(
            LocalDate startDate, LocalDate endDate, List<Long> userIdList) {

        boolean filterByUser = CollectionUtil.isNotEmpty(userIdList);
        Map<String, BigDecimal> result = new HashMap<>();

        // ---- 1. 查询范围内打卡记录（按需过滤用户）----
        var recordQuery = dingAttendanceRecordService.lambdaQuery()
                .ge(BDingAttendanceRecord::getWorkDate, startDate)
                .le(BDingAttendanceRecord::getWorkDate, endDate);
        if (filterByUser) {
            recordQuery.in(BDingAttendanceRecord::getUserId, userIdList);
        }
        List<BDingAttendanceRecord> allRecords = recordQuery.list();

        // userId -> workDate -> records
        Map<Long, Map<LocalDate, List<BDingAttendanceRecord>>> recordsByUserDate = allRecords.stream()
                .collect(Collectors.groupingBy(
                        BDingAttendanceRecord::getUserId,
                        Collectors.groupingBy(BDingAttendanceRecord::getWorkDate)));

        // ---- 2. 查询范围内所有已通过的异常审批（按需过滤用户）----
        // 4 种类型：LEAVE / BUSINESS_TRIP / FIELD_WORK / OVERTIME
        var exceptionQuery = this.lambdaQuery()
                .le(BDingAttendanceException::getStartTime, endDate.atTime(23, 59, 59, 999999999))
                .ge(BDingAttendanceException::getEndTime, startDate.atStartOfDay())
                .eq(BDingAttendanceException::getApproveStatus, "APPROVED");
        if (filterByUser) {
            exceptionQuery.in(BDingAttendanceException::getUserId, userIdList);
        }
        List<BDingAttendanceException> allExceptions = exceptionQuery.list();

        // userId -> exceptions
        Map<Long, List<BDingAttendanceException>> exceptionsByUser = allExceptions.stream()
                .collect(Collectors.groupingBy(BDingAttendanceException::getUserId));

        // ---- 3. 汇总所有涉及的 userId ----
        Set<Long> allUserIds;
        if (filterByUser) {
            allUserIds = new HashSet<>(userIdList);
        } else {
            allUserIds = new HashSet<>();
            allUserIds.addAll(recordsByUserDate.keySet());
            allUserIds.addAll(exceptionsByUser.keySet());
        }

        // ---- 4. 逐日逐人计算 ----
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            BDate bDate = (CacheUtil.instance.getDateCacheMap() != null)
                    ? CacheUtil.instance.getDateCacheMap().get(date)
                    : null;
            if (bDate == null) {
                log.warn("【工时计算】未找到日期配置: {}", date);
                continue;
            }

            boolean isWorkday = (bDate.getIsNotWork() == 0) || (bDate.getDayCode() == HolidayType.COM_DAY_OFF);
            final LocalDate currentDate = date;

            for (Long userId : allUserIds) {
                List<BDingAttendanceRecord> dayRecords = recordsByUserDate
                        .getOrDefault(userId, Collections.emptyMap())
                        .getOrDefault(currentDate, Collections.emptyList());

                List<BDingAttendanceException> userExceptions =
                        exceptionsByUser.getOrDefault(userId, Collections.emptyList());

                BigDecimal workHours = computeUserDayWorkHours(
                        userId, currentDate, isWorkday, dayRecords, userExceptions);

                result.put(userId + "_" + LocalDateTimeUtil.format(currentDate, DatePattern.PURE_DATE_PATTERN), workHours);
            }
        }

        return result;
    }

    // ==================== 核心计算逻辑 ====================

    /**
     * 计算单个用户在指定日期的实际工时（小时）。
     */
    private BigDecimal computeUserDayWorkHours(
            Long userId,
            LocalDate date,
            boolean isWorkday,
            List<BDingAttendanceRecord> dayRecords,
            List<BDingAttendanceException> userExceptions) {

        // 过滤出与当天有时间重叠的异常记录
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.atTime(23, 59, 59, 999999999);
        List<BDingAttendanceException> todayExceptions = userExceptions.stream()
                .filter(e -> !e.getStartTime().isAfter(dayEnd) && !e.getEndTime().isBefore(dayStart))
                .collect(Collectors.toList());

        // 获取上下班打卡：多次打卡时，上班取最早一条，下班取最晚一条
        BDingAttendanceRecord onDuty = dayRecords.stream()
                .filter(r -> "OnDuty".equals(r.getCheckType()))
                .min(Comparator.comparing(BDingAttendanceRecord::getUserCheckTime))
                .orElse(null);
        BDingAttendanceRecord offDuty = dayRecords.stream()
                .filter(r -> "OffDuty".equals(r.getCheckType()))
                .max(Comparator.comparing(BDingAttendanceRecord::getUserCheckTime))
                .orElse(null);

        if (!isWorkday) {
            return computeOvertimeHours(date, onDuty, offDuty, todayExceptions);
        }
        return computeWorkdayHours(date, onDuty, offDuty, todayExceptions);
    }

    // ---- 非工作日：加班计算 ----

    /**
     * 非工作日加班工时计算。
     *
     * <p>规则：加班审批单与实际打卡时间取交集。
     * <ul>
     *   <li>打卡覆盖审批单时间 → 以审批单时间为准</li>
     *   <li>审批单覆盖打卡时间 → 以打卡时间为准</li>
     *   <li>部分重叠 → 以交集为准</li>
     *   <li>未打卡 → 不算加班（返回 0）</li>
     * </ul>
     * 交集时段若包含完整午休区间 [12:00, 13:30]，则扣除 1.5h。
     */
    private BigDecimal computeOvertimeHours(
            LocalDate date,
            BDingAttendanceRecord onDuty,
            BDingAttendanceRecord offDuty,
            List<BDingAttendanceException> todayExceptions) {

        List<BDingAttendanceException> overtimeList = todayExceptions.stream()
                .filter(e -> "OVERTIME".equals(e.getExceptionType()))
                .collect(Collectors.toList());

        if (CollectionUtil.isEmpty(overtimeList)) {
            return BigDecimal.ZERO;
        }
        // 未打卡不算加班
        if (onDuty == null || offDuty == null) {
            return BigDecimal.ZERO;
        }

        LocalDateTime clockIn = onDuty.getUserCheckTime();
        LocalDateTime clockOut = offDuty.getUserCheckTime();
        if (clockOut.isBefore(clockIn)) {
            clockOut = clockOut.plusDays(1);
        }

        long totalOvertimeMinutes = 0L;
        for (BDingAttendanceException overtime : overtimeList) {
            // 审批单时间裁剪到当天
            LocalDateTime approvalStart = clampToDayStart(overtime.getStartTime(), date);
            LocalDateTime approvalEnd = clampToDayEnd(overtime.getEndTime(), date);

            // 与打卡时间取交集
            LocalDateTime effectiveStart = clockIn.isAfter(approvalStart) ? clockIn : approvalStart;
            LocalDateTime effectiveEnd = clockOut.isBefore(approvalEnd) ? clockOut : approvalEnd;

            if (!effectiveStart.isBefore(effectiveEnd)) {
                continue; // 无交集
            }

            long minutes = ChronoUnit.MINUTES.between(effectiveStart, effectiveEnd);
            // 非工作日加班的午休的也是加班，所以不需要减去1.5小时
/*            if (containsFullLunchBreak(effectiveStart, effectiveEnd)) {
                minutes = Math.max(0L, minutes - LUNCH_MINUTES);
            }*/
            totalOvertimeMinutes += minutes;
        }

        return minutesToHours(totalOvertimeMinutes);
    }

    // ---- 工作日：正常工时计算 ----

    /**
     * 工作日实际工时计算。
     *
     * <p>优先级：
     * <ol>
     *   <li>全天请假 → 0h</li>
     *   <li>全天出差 → 8h</li>
     *   <li>上下班均已打卡 → 打卡时差 - 1.5h，再扣除打卡区间内的请假时长</li>
     *   <li>未打卡但有公出异常 → 公出时段（裁剪到当天，含午休扣除）</li>
     *   <li>未打卡但有出差异常（非全天）→ 出差时段（裁剪到当天，含午休扣除）</li>
     *   <li>其他 → 0h（缺勤）</li>
     * </ol>
     */
    private BigDecimal computeWorkdayHours(
            LocalDate date,
            BDingAttendanceRecord onDuty,
            BDingAttendanceRecord offDuty,
            List<BDingAttendanceException> todayExceptions) {

        // 全天请假
        if (findFullDayException(todayExceptions, date, "LEAVE") != null) {
            return BigDecimal.ZERO;
        }

        // 全天出差
        if (findFullDayException(todayExceptions, date, "BUSINESS_TRIP") != null) {
            return new BigDecimal("8.00");
        }

        // 完整打卡
        if (onDuty != null && offDuty != null) {
            LocalDateTime onTime = onDuty.getUserCheckTime();
            LocalDateTime offTime = offDuty.getUserCheckTime();
            if (offTime.isBefore(onTime)) {
                offTime = offTime.plusDays(1);
            }

            // 打卡时差 - 1.5h（标准午休扣除）
            long clockMinutes = ChronoUnit.MINUTES.between(onTime, offTime);
            long effectiveMinutes = Math.max(0L, clockMinutes - LUNCH_MINUTES);

            // 扣除打卡区间内的请假时长
            long leaveMinutes = sumLeaveMinutesInClockWindow(todayExceptions, date, onTime, offTime);
            effectiveMinutes = Math.max(0L, effectiveMinutes - leaveMinutes);

            return minutesToHours(effectiveMinutes);
        }

        // 无打卡：公出异常
        List<BDingAttendanceException> fieldWorkList = todayExceptions.stream()
                .filter(e -> "FIELD_WORK".equals(e.getExceptionType()))
                .collect(Collectors.toList());
        if (CollectionUtil.isNotEmpty(fieldWorkList)) {
            long totalMinutes = fieldWorkList.stream()
                    .mapToLong(e -> computeExceptionMinutesForDay(e, date))
                    .sum();
            return minutesToHours(totalMinutes);
        }

        // 无打卡：出差异常（非全天时走到这里）
        List<BDingAttendanceException> tripList = todayExceptions.stream()
                .filter(e -> "BUSINESS_TRIP".equals(e.getExceptionType()))
                .collect(Collectors.toList());
        if (CollectionUtil.isNotEmpty(tripList)) {
            long totalMinutes = tripList.stream()
                    .mapToLong(e -> computeExceptionMinutesForDay(e, date))
                    .sum();
            return minutesToHours(totalMinutes);
        }

        // 缺勤
        return BigDecimal.ZERO;
    }

    // ==================== 辅助方法 ====================

    /**
     * 计算一条异常记录在指定日期内的有效分钟数。
     *
     * <p>将异常的 [startTime, endTime] 裁剪到当天 [00:00, 23:59:59]，
     * 若裁剪后的时段完整包含午休区间 [12:00, 13:30] 则扣除 90 分钟。
     */
    private long computeExceptionMinutesForDay(BDingAttendanceException exception, LocalDate date) {
        LocalDateTime effectiveStart = clampToDayStart(exception.getStartTime(), date);
        LocalDateTime effectiveEnd = clampToDayEnd(exception.getEndTime(), date);

        if (!effectiveStart.isBefore(effectiveEnd)) {
            return 0L;
        }

        long minutes = ChronoUnit.MINUTES.between(effectiveStart, effectiveEnd);
        if (containsFullLunchBreak(effectiveStart, effectiveEnd)) {
            minutes = Math.max(0L, minutes - LUNCH_MINUTES);
        }
        return minutes;
    }

    /**
     * 计算打卡区间内所有请假记录的重叠时长（分钟）。
     *
     * <p>仅扣除与 [clockIn, clockOut] 重叠的部分，避免双重扣除。
     */
    private long sumLeaveMinutesInClockWindow(
            List<BDingAttendanceException> exceptions,
            LocalDate date,
            LocalDateTime clockIn,
            LocalDateTime clockOut) {

        long total = 0L;
        for (BDingAttendanceException e : exceptions) {
            if (!"LEAVE".equals(e.getExceptionType())) {
                continue;
            }
            // 先裁剪到当天
            LocalDateTime effectiveStart = clampToDayStart(e.getStartTime(), date);
            LocalDateTime effectiveEnd = clampToDayEnd(e.getEndTime(), date);

            // 再与打卡区间取交集
            LocalDateTime overlapStart = clockIn.isAfter(effectiveStart) ? clockIn : effectiveStart;
            LocalDateTime overlapEnd = clockOut.isBefore(effectiveEnd) ? clockOut : effectiveEnd;

            if (overlapStart.isBefore(overlapEnd)) {
                total += ChronoUnit.MINUTES.between(overlapStart, overlapEnd);
            }
        }
        return total;
    }

    /**
     * 查找完整覆盖当天的异常记录（startTime &le; 当天 00:00 且 endTime &ge; 当天 23:59:59）。
     */
    private BDingAttendanceException findFullDayException(
            List<BDingAttendanceException> exceptions,
            LocalDate date,
            String exceptionType) {

        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.atTime(23, 59, 59);

        return exceptions.stream()
                .filter(e -> exceptionType.equals(e.getExceptionType()))
                .filter(e -> !e.getStartTime().isAfter(dayStart) && !e.getEndTime().isBefore(dayEnd))
                .findFirst()
                .orElse(null);
    }

    /**
     * 判断时段 [start, end] 是否完整包含午休区间 [12:00, 13:30]。
     *
     * <p>即要求：start &le; 12:00 且 end &ge; 13:30（日期内比较）。
     */
    private boolean containsFullLunchBreak(LocalDateTime start, LocalDateTime end) {
        LocalDate date = start.toLocalDate();
        LocalDateTime lunchStart = date.atTime(LUNCH_START);
        LocalDateTime lunchEnd = date.atTime(LUNCH_END);
        return !start.isAfter(lunchStart) && !end.isBefore(lunchEnd);
    }

    /**
     * 将时间截断到指定日期的开始（若 time 早于当天 00:00 则返回当天 00:00）。
     */
    private LocalDateTime clampToDayStart(LocalDateTime time, LocalDate date) {
        LocalDateTime dayStart = date.atStartOfDay();
        return time.isBefore(dayStart) ? dayStart : time;
    }

    /**
     * 将时间截断到指定日期的结束（若 time 晚于当天 23:59:59 则返回当天 23:59:59）。
     */
    private LocalDateTime clampToDayEnd(LocalDateTime time, LocalDate date) {
        LocalDateTime dayEnd = date.atTime(23, 59, 59);
        return time.isAfter(dayEnd) ? dayEnd : time;
    }

    /**
     * 将分钟数转换为小时，保留 2 位小数。
     */
    private BigDecimal minutesToHours(long minutes) {
        if (minutes <= 0L) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(minutes)
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }
}
