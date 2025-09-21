package com.ht.cloud.model.dto.rule;

import com.ht.cloud.model.vo.param.NormalRange;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UseAnomalyResultDTO {

    /**
     * 规则ID
     */
    @NotNull
    private Long watchRuleId;

    /**
     * 正常值区间信息
     */
    @NotNull
    private NormalRange normalRange;

}
