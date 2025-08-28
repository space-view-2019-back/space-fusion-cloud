package com.ht.cloud.model.bo.watch;

import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
public class ResetWatchRule {

    private List<Long> ruleIds;

    public ResetWatchRule(List<Long> ruleIds) {
        this.ruleIds = ruleIds;
    }
}