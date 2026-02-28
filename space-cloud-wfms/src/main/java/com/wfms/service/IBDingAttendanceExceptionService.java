package com.wfms.service;

import com.wfms.entity.BDingAttendanceException;
import com.baomidou.mybatisplus.extension.service.IService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 钉钉考勤异常记录表 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-02-05
 */
public interface IBDingAttendanceExceptionService extends IService<BDingAttendanceException> {

    /**
     * 计算指定日期所有用户的实际工时（实时计算，不落库）
     *
     * @param date 工作日期
     * @return Map&lt;userId, 实际工时(小时)&gt;
     */
    Map<Long, BigDecimal> calculateWorkHoursForDate(LocalDate date);

    /**
     * 计算指定日期指定用户的实际工时（实时计算，不落库）
     *
     * @param date   工作日期
     * @param userId 用户 ID
     * @return 实际工时（小时）
     */
    BigDecimal calculateWorkHoursForDate(LocalDate date, Long userId);

    /**
     * 计算指定日期范围内所有用户的实际工时（实时计算，不落库）
     *
     * @param startDate 开始日期（含）
     * @param endDate   结束日期（含）
     * @return Map，key = "userId_yyyy-MM-dd"，value = 实际工时(小时)
     */
    Map<String, BigDecimal> calculateWorkHoursForRange(LocalDate startDate, LocalDate endDate);

    /**
     * 计算指定日期范围内指定用户列表的实际工时（实时计算，不落库）
     *
     * @param startDate  开始日期（含）
     * @param endDate    结束日期（含）
     * @param userIdList 用户 ID 列表；为空时等同于查询全部用户
     * @return Map，key = "userId_yyyy-MM-dd"，value = 实际工时(小时)
     */
    Map<String, BigDecimal> calculateWorkHoursForRange(LocalDate startDate, LocalDate endDate, List<Long> userIdList);
}
