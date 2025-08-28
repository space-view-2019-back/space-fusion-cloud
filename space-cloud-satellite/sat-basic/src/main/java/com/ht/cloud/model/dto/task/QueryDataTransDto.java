package com.ht.cloud.model.dto.task;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ht.cloud.model.entity.BDataTransmissionTask;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class QueryDataTransDto extends Page<BDataTransmissionTask> {

    private static final long serialVersionUID = 1L;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotEmpty(message = "卫星ID必填")
    private List<Long> satelliteIdList;

    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotNull(message = "开始时间必填")
    private LocalDateTime startTime;

    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotNull(message = "结束时间必填")
    private LocalDateTime endTime;

}
