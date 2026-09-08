package com.ht.cloud.model.vo.rule;

import com.ht.cloud.model.enums.ParamJudgeTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "规则参数配置")

/**
 * 	具体参数的配置
 */
public class RuleParamVo {

    @Schema(description = "参数代号")
    private String paramCode;

    @Schema(description = "参数ID")
    private Long paramId;

    @Schema(description = "判定类型")
    private ParamJudgeTypeEnum ruleType;

    @Builder.Default
    @Schema(description = "判定值数组")
    private String values[] = new String[]{};

}
