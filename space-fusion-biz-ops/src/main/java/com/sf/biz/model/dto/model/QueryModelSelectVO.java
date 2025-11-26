package com.sf.biz.model.dto.model;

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
    private String planType = "CONTRACT";

    @NotNull
    private List<Long> modelIds;

    public QueryModelSelectVO(List<Long> modelIds) {
        this.modelIds = modelIds;
    }
}
