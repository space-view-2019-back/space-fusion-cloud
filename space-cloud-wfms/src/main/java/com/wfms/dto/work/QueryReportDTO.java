package com.wfms.dto.work;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class QueryReportDTO {

    @ApiModelProperty(value = "型号ID")
    @NotNull(message = "型号ID")
    private Long styleId;

    @ApiModelProperty(value = "开始时间（YYYY-MM-DD）")
    @NotNull(message = "开始结束")
    private LocalDate startDate;

    @ApiModelProperty(value = "结束时间（YYYY-MM-DD）")
    @NotNull(message = "结束时间")
    private LocalDate endDate;

}
