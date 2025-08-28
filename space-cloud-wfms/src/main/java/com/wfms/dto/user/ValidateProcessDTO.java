package com.wfms.dto.user;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class ValidateProcessDTO {


    @ApiModelProperty(value = "流程ID")
    @NotNull(message = "流程ID")
    private Long processId;

    @ApiModelProperty(value = "起始时间", example = "2023-01-01 12:00:00")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    @NotNull(message = "起始时间必填")
    private LocalDateTime processTime;


}
