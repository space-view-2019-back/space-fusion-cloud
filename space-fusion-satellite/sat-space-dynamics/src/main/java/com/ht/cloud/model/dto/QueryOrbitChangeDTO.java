package com.ht.cloud.model.dto;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.BAlnesOrbitChange;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 轨道变化量（日）分页查询条件
 */
@Data
@NoArgsConstructor
public class QueryOrbitChangeDTO extends Page<BAlnesOrbitChange> {

    /**
     * 卫星ID列表
     */
    private List<Long> satelliteIdList;

    /**
     * 开始时间（按生成日期）"yyyy-MM-dd HH:mm:ss"
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime startTime;

    /**
     * 结束时间（按生成日期）"yyyy-MM-dd HH:mm:ss"
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime endTime;
}
