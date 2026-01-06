package com.ht.cloud.model.vo.watch;

import com.ht.cloud.model.entity.BWatchApplyCache;
import com.ht.cloud.model.entity.BWatchRule;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class QueryWatchV2Vo {

    /**
     * 审批信息
     */
    private BWatchApplyCache applyCache;

    /**
     * 规则信息
     */
    private BWatchRule watchRule;

}
