package com.ht.cloud.model.dto.report;

import com.ht.cloud.model.vo.report.ParamReportDataVO;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class SaveParamReportDTO {

    @NotNull(message = "报表ID不能为空")
    private Long reportId;

    @NotNull
    private ParamReportDataVO reportData;
}