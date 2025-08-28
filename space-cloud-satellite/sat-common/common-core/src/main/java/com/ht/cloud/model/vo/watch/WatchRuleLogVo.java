package com.ht.cloud.model.vo.watch;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class WatchRuleLogVo {

    private String ruleTitle;
    private String paramInfo;
    private String unitInfo;

    public WatchRuleLogVo(String ruleTitle, String paramInfo, String unitInfo) {
        this.ruleTitle = ruleTitle;
        this.paramInfo = paramInfo;
        this.unitInfo = unitInfo;
    }
}
