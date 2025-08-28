package com.ht.cloud.model.bo.param;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class SaveReportQueryBO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "卫星ID必填")
    private Long satelliteId;

    @NotEmpty(message = "参数必填")
    private List<ReportParamQueryBO> paramList;
}
