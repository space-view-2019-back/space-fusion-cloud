package com.ht.cloud.model.bo.watch;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueryWatchParam {

    private Long ruleId;

    private List<Long> planIds;


    public static QueryWatchParam makeQueryTotal(Long ruleId) {
        QueryWatchParam queryWatchParam = new QueryWatchParam();
        queryWatchParam.setRuleId(ruleId);
        return queryWatchParam;
    }

    public static QueryWatchParam makeQueryDetail(Long ruleId, List<Long> planIds) {
        QueryWatchParam queryWatchParam = new QueryWatchParam();
        queryWatchParam.setRuleId(ruleId);
        queryWatchParam.setPlanIds(planIds);
        return queryWatchParam;
    }
}
