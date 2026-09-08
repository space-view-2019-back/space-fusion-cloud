package com.ht.cloud.model.dto.task;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ht.cloud.model.entity.BDataTransmissionTask;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "数传任务查询请求参数")
public class QueryDataTransDto extends Page<BDataTransmissionTask> {

    private static final long serialVersionUID = 1L;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotEmpty(message = "卫星ID必填")
    @Schema(description = "卫星ID集合", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> satelliteIdList;

    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotNull(message = "开始时间必填")
    @Schema(description = "查询开始时间", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime startTime;

    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    @NotNull(message = "结束时间必填")
    @Schema(description = "查询结束时间", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime endTime;

}
