package com.sf.biz.model.dto.model;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class QueryModelSelectVO {

    /**
     * 计划类型
     */
    private String planType = "CONTRACT";

    @NotNull
    private Long modelId;

    public QueryModelSelectVO(Long modelId) {
        this.modelId = modelId;
    }
}
