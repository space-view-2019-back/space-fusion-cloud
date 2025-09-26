package com.ht.cloud.model.dto.plan;

import com.ht.cloud.model.enums.PlanTypeEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class QueryModelSelectVO {

    /**
     * 计划类型
     */
    @NotNull
    private PlanTypeEnum planType;

    private Long modelId;

    private List<Long> modelIds;

    public QueryModelSelectVO(PlanTypeEnum planType) {
        this.planType = planType;
    }
}
