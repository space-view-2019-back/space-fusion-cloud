package com.ht.cloud.model.vo.rule;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "规则计算表达式")
public class RuleCalcExpVo {

    @Schema(description = "前端临时ID")
    private String fakeId;

    @NotEmpty(message = "表达式类型必填")
    @Schema(description = "表达式类型", requiredMode = Schema.RequiredMode.REQUIRED)
    private String type;

    @Schema(description = "参数配置")
    private RuleParamVo form;

    @Schema(description = "逻辑关系")
    private String logic;

    @JsonProperty("isLast")
    @Schema(description = "是否最后一级")
    private boolean isLast;

    @Builder.Default
    @Schema(description = "子表达式列表")
    private List<RuleCalcExpVo> children = new ArrayList<>();

}
