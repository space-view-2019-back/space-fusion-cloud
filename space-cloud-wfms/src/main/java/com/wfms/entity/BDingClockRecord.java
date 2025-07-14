package com.wfms.entity;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2024-06-28
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BDingClockRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 钉钉ID
     */
    private String dingId;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 上班打卡时间
     */
    private LocalDateTime onWorkTime;

    /**
     * 下班打卡时间
     */
    private LocalDateTime offWorkTime;

    /**
     * 时长(H)
     */
    private Integer workTime;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 创建时间
     */
    private LocalDateTime updateTime;

    /**
     * 工作日期
     */
    private LocalDate workDate;

    public String userDayKey() {
        return String.format("%s_%s", userId, LocalDateTimeUtil.format(workDate, DatePattern.PURE_DATE_PATTERN));
    }

    public boolean decrOneHour() {
        // 需要-1个小时的情况
        // 12点之前上班.A：12点以后下班，B:加班到凌晨
        return ObjectUtil.isNotNull(getOnWorkTime()) && getOnWorkTime().getHour() < 12
                && ObjectUtil.isNotNull(getOffWorkTime())
                && (getOffWorkTime().getHour() > 12
                || getOnWorkTime().getDayOfMonth() != getOffWorkTime().getDayOfMonth());
    }
}
