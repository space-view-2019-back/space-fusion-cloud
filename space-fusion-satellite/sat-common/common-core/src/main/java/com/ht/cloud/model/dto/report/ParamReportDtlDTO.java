package com.ht.cloud.model.dto.report;

import com.ht.cloud.model.enums.ReportParamTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class ParamReportDtlDTO {

    @NotNull(message = "统计类型必填")
    private ReportParamTypeEnum totalType;

    @NotNull(message = "参数ID")
    private Long paramId;

    /**
     * 正常值
     * 1-20 取值范围
     * 开/关 多个状态
     */
    @NotBlank
    private String normalValue;

    private List<ParamReportDtlDTO> joinParamList = new ArrayList<>();


    public ParamReportDtlDTO(ReportParamTypeEnum totalType, Long paramId) {
        this.totalType = totalType;
        this.paramId = paramId;
    }

    public ParamReportDtlDTO copy(Long paramId) {
        return new ParamReportDtlDTO(totalType, paramId);
    }
}
