package com.ht.cloud.model.dto.htqgkcl;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ht.cloud.model.entity.BHtqgkclParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
@Schema(description = "天气参数查询请求参数")
public class QueryHtqgkclParamDto extends Page<BHtqgkclParam> {
    /**
     * 卫星ID
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "卫星ID")
    private Long satelliteId;

    /**
     * 文件名
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @Schema(description = "文件名")
    private String fileName;

    /**
     * 查询时间段-开始
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    @Schema(description = "查询时间段-开始")
    private LocalDateTime startTime;


    /**
     * 查询时间段-结束
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    @Schema(description = "查询时间段-结束")
    private LocalDateTime endTime;

}
