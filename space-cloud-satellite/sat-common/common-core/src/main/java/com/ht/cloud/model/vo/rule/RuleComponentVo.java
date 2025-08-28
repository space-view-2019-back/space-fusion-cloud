package com.ht.cloud.model.vo.rule;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@Builder
@AllArgsConstructor
public class RuleComponentVo {

    private String component;

    private String placeholder;

    private String label;

}
