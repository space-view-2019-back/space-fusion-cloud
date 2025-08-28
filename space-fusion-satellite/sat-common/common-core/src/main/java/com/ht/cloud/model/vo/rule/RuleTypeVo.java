package com.ht.cloud.model.vo.rule;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@Builder
@AllArgsConstructor
public class RuleTypeVo {

    private String type;

    private String desc;

    private String code;

    private List<RuleComponentVo> components;

}
