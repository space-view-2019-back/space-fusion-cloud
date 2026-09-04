package com.ht.cloud.model.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 卫星数传量统计查询DTO
 */
@Data
public class DataVolumeQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 查询开始时间（含），格式 yyyy-MM-dd HH:mm:ss
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime startTime;

    /**
     * 查询结束时间（含），格式 yyyy-MM-dd HH:mm:ss
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime endTime;

    /**
     * 时间粒度：D-按天（默认） W-按周（周一为一周起点） M-按月
     */
    private String timeGrouping;

    /**
     * 卫星id列表（b_satellite表id），为空时统计全部卫星
     */
    private List<Long> satelliteIds;
}
