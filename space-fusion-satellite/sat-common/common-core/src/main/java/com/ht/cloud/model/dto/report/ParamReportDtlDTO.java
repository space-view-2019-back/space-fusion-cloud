package com.ht.cloud.model.dto.report;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.enums.ReportParamTypeEnum;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.*;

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
     * 1-开/ 0-关 多个状态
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

    @JsonIgnore
    private Set<Double> statusSet;

    public ParamReportDtlDTO(ReportParamTypeEnum type, BParam param) {
        this.type = type;
        this.paramId = param.getId();
        this.paraCode = param.getParaCode();
        this.paraName = param.getParaName();
    }

    public ParamReportDtlDTO copy(BParam param) {
        return new ParamReportDtlDTO(type, param);
    }

    public void initJoinInfo() {
        statusSet = new HashSet<>();
        Objects.requireNonNull(JacksonUtil.jsonToList(rang, VueSelectVO.class)).forEach(item->{
            statusSet.add(Double.parseDouble(item.getValue()));
        });
    }
}
