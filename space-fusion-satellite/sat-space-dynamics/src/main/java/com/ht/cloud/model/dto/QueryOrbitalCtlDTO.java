package com.ht.cloud.model.dto;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.BAlnesOrbitCtl;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
public class QueryOrbitalCtlDTO extends Page<BAlnesOrbitCtl> {

    /**
     * 卫星IDs
     */
    private List<Long> satelliteIdList;

    /**
     * 规划状态  0 规划中 1规划成功  2 规划失败
     */
    private Integer status;

    /**
     * 状态列表
     */
    private List<Integer> statusList;

    /**
     * 是否使用该策略
     */
    private  Boolean useData;

    /**
     *  开始时间("yyyy-MM-dd HH:mm:ss")
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime startTime;

    /**
     *  结束时间(""yyyy-MM-dd HH:mm:ss")
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime endTime;

}