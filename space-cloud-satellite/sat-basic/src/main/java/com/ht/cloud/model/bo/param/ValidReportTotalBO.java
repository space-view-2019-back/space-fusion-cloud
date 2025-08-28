package com.ht.cloud.model.bo.param;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

@Data
public class ValidReportTotalBO implements Serializable {

    @NotNull(message = "查询条件必填")
    private ReportQueryBO queryInfo;

    @NotNull(message = "ID必填")
    private Long id;

}
