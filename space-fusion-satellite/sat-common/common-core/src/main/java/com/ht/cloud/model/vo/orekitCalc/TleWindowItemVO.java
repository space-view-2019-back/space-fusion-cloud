package com.ht.cloud.model.vo.orekitCalc;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * TLE 时间窗口列表单行VO。
 * <p>
 * 表头对应关系：
 *   序号            → index
 *   Start Time (LCLG) → startTime
 *   Stop Time (LCLG)  → stopTime
 *   Duration (min)    → durationMin
 * </p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TleWindowItemVO {

    /**
     * 序号（从 1 开始）
     */
    private Integer index;

    /**
     * 窗口开始时间（UTC+8，本地民用时）
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;

    /**
     * 窗口结束时间（UTC+8，本地民用时）
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime stopTime;

    /**
     * 窗口持续时长（分钟）
     */
    private Double durationMin;
}
