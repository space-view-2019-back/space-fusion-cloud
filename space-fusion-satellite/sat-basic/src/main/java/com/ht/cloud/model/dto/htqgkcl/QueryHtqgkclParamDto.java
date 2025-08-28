package com.ht.cloud.model.dto.htqgkcl;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ht.cloud.model.entity.BHtqgkclParam;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class QueryHtqgkclParamDto extends Page<BHtqgkclParam> {
    /**
     * 卫星ID
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long satelliteId;

    /**
     * 文件名
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String fileName;

    /**
     * 查询时间段-开始
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime startTime;


    /**
     * 查询时间段-结束
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime endTime;

}
