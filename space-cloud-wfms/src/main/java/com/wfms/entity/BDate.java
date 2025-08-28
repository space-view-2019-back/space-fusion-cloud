package com.wfms.entity;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.wfms.enums.HolidayType;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2023-01-12
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BDate implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN, timezone = "GMT+8")
    private LocalDate date;

    /**
     * 星期（中文）
     */
    private String cnWeekDay;

    /**
     * 日期类型，为0表示工作日、为1节假日、为2双休日、3为调休日（上班）
     */
    private HolidayType dayCode;

    /**
     * 是否需要上班，0为工作日，1为休息日
     */
    private Integer isNotWork;

    /**
     * 节日日期
     */
    private String name;

    /**
     * 文字提示，工作日、节假日、节日、双休日、调休日
     */
    private String info;

}
