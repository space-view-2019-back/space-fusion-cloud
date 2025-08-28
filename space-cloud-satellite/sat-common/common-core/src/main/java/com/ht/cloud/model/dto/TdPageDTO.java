package com.ht.cloud.model.dto;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class TdPageDTO<T> extends Page<T> {

    private static final long serialVersionUID = 1L;


    /**
     * 时间类型
     */
    private TimeTypeEnum timeType;

    /**
     * 开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime endTime;


    /**
     * (入库) 开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private Long insertStartTime;

    /**
     * (入库) 结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private Long insertEndTime;

    /**
     * (星上) 开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private Long satStartTime;

    /**
     * (星上) 结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private Long satEndTime;


    public void initQuery() {
        initQuery(TimeTypeEnum.INSERT_TIME, 72);
    }

    public void initQuery24() {
        initQuery(TimeTypeEnum.INSERT_TIME, 24);
    }

    public void initQuery(TimeTypeEnum timeTypeEnum) {
        initQuery(timeTypeEnum, 72);
    }

    public void initQuery(TimeTypeEnum timeTypeEnum, long maxHour) {
        // 初始化时间格式
        if (ObjectUtil.isNull(getEndTime())) {
            setEndTime(LocalDateTime.now());
        }
        if (ObjectUtil.isNull(getStartTime())) {
            setStartTime(getEndTime().minusDays(3));
        }
        long betweenHour = LocalDateTimeUtil.between(getStartTime(), getEndTime(), ChronoUnit.HOURS);
        if (betweenHour > maxHour) {
            throw new InvalidParamException("查询周期不能超过" + maxHour + "小时");
        }
        if (ObjectUtil.isNull(getSize())
                || getSize() > 50) {
            setSize(50);
        }
        // 按插入时间，特殊处理
        if (timeTypeEnum.equals(timeType)) {
            setInsertStartTime(DateUtil.getUnixTime(getStartTime()));
            setInsertEndTime(DateUtil.getUnixTime(getEndTime()));

            setStartTime(getStartTime().minusHours(1));
            setEndTime(getEndTime().plusHours(1));
        }
        setSatStartTime(DateUtil.getUnixTime(getStartTime()));
        setSatEndTime(DateUtil.getUnixTime(getEndTime()));
    }

}
