package com.wfms.dto.work;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class QueryUserWorkReportDTO {

    @ApiModelProperty(value = "开始时间（YYYY-MM-DD）")
    @NotNull(message = "开始结束")
    private LocalDate startDate;

    @ApiModelProperty(value = "结束时间（YYYY-MM-DD）")
    @NotNull(message = "结束时间")
    private LocalDate endDate;

    @ApiModelProperty(value = "用户列表")
    @NotEmpty(message = "用户列表")
    private List<Long> userIds;

}
