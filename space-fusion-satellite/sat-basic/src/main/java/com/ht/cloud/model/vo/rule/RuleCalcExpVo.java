package com.ht.cloud.model.vo.rule;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RuleCalcExpVo {

    private String fakeId;

    @NotEmpty(message = "表达式类型必填")
    private String type;

    private RuleParamVo form;

    private String logic;

    @JsonProperty("isLast")
    private boolean isLast;

    @Builder.Default
    private List<RuleCalcExpVo> children = new ArrayList<>();

}
