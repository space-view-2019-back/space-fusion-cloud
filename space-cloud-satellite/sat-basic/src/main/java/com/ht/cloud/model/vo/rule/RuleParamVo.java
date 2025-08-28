package com.ht.cloud.model.vo.rule;

import com.ht.cloud.model.enums.ParamJudgeTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder

/**
 * 	具体参数的配置
 */
public class RuleParamVo {

    private String paramCode;

    private Long paramId;

    private ParamJudgeTypeEnum ruleType;

    @Builder.Default
    private String values[] = new String[]{};

}
