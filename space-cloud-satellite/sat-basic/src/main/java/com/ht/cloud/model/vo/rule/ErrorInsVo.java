package com.ht.cloud.model.vo.rule;

import com.ht.cloud.model.enums.RuleNoteTypeEnum;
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
public class ErrorInsVo {

    private Long id;

    private Long fakeId;

    private Integer sort;

    private RuleNoteTypeEnum type;

    private Long parentId;

    private Long errorId;

    private Long instructionId;

    private RuleCalcExpVo preFormulaInfo;

    private String preFormula;

    private RuleCalcExpVo postFormulaInfo;

    private String postFormula;

    @Builder.Default
    private List<ErrorInsVo> children = new ArrayList<>();
}
