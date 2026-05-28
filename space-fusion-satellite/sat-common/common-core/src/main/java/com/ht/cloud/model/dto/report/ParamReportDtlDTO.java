package com.ht.cloud.model.dto.report;

import com.ht.cloud.model.entity.BParam;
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
    private ReportParamTypeEnum type;

    @NotNull(message = "参数ID")
    private Long paramId;

    /**
     * 正常值
     * 1-20 取值范围
     * 开/关 多个状态
     */
    @NotBlank
    private String rang;

    /**
     * 参数代号
     */
    @NotBlank
    private String paraCode;

    /**
     * 参数名称
     */
    @NotBlank
    private String paraName;

    /**
     * 包ID
     */
    @NotNull
    private Long pkgId;

    /**
     * 总结
     */
    private String  summary;

    private List<ParamReportDtlDTO> joinParamList = new ArrayList<>();

    public ParamReportDtlDTO(ReportParamTypeEnum type, BParam param) {
        this.type = type;
        this.paramId = param.getId();
        this.paraCode = param.getParaCode();
        this.paraName = param.getParaName();
    }

    public ParamReportDtlDTO copy(BParam param) {
        return new ParamReportDtlDTO(type, param);
    }
}
