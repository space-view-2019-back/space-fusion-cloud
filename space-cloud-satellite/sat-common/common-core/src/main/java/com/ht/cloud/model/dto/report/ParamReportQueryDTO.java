package com.ht.cloud.model.dto.report;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class ParamReportQueryDTO {

    @NotNull(message = "报表ID必填")
    private Long reportId;

    @NotBlank(message = "查询语句必填")
    private String sql;

}
