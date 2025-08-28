package com.ht.cloud.model.bo.param;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class SaveReportTotalBO implements Serializable {


    @NotNull(message = "报表内容必填")
    private List<List<ReportTotalDetailBO>> totalDetailList;

    @NotNull(message = "报表ID必填")
    private Long id;

}
