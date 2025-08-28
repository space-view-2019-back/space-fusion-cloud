package com.ht.cloud.model.dto;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ht.cloud.model.entity.BInstructionApplication;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class QueryInsAppDto extends Page<BInstructionApplication> {

    /**
     * 卫星ID
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotNull
    private Long satelliteId;

    /**
     * 模板ID
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long templateId;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotNull
    private Integer timeType;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotNull
    private Integer handleType;

    /**
     * 查询时间段-开始
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    @NotNull
    private LocalDateTime startTime;

    /**
     * 查询时间段-结束
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    @NotNull
    private LocalDateTime endTime;

}
