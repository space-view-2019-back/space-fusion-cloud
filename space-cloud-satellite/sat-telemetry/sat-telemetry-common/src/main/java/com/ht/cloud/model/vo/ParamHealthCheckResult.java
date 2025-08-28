package com.ht.cloud.model.vo;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.bo.HandleWatchRule;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class ParamHealthCheckResult {

    private Long paramId;

    /**
     * 错误的表达式
     */
    private List<HandleWatchRule> errorRuleList;

    public void addCheckDetail(HandleWatchRule watchRule) {
        if (ObjectUtil.isNotNull(watchRule)) {
            this.errorRuleList.add(watchRule);
        }
    }

    public static ParamHealthCheckResult empty() {
        return new ParamHealthCheckResult();
    }

    public ParamHealthCheckResult(Long paramId) {
        this.paramId = paramId;
        errorRuleList = new ArrayList<>();
    }

    public boolean hasError() {
        return CollectionUtil.isNotEmpty(errorRuleList);
    }
}
