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
public class QueryWorkRecordDTO {

    @ApiModelProperty(value = "用户ID，不传默认查询当前登录用户")
    @NotNull(message = "用户ID")
    private Long userId;


    @ApiModelProperty(value = "查询时间（YYYY-MM-DD）")
    @NotNull(message = "查询时间")
    private LocalDate date;

}
