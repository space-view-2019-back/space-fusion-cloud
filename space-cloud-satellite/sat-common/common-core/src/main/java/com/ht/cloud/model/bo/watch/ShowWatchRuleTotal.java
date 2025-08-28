package com.ht.cloud.model.bo.watch;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShowWatchRuleTotal implements Serializable {


    /*******汇总展示******/
    /**
     * key-    规则ID
     * value - 时间+ 圈次统计
     */
    @Builder.Default
    Map<Long, Map<String, Set<Long>>> planRuleMap = new HashMap<>();


    /*******详情展示******/
    /**
     * key-    圈次ID
     * value - 参数数据 【时间】【参数值】【错误标记】
     */
    private Map<Long, List<PlanParamData>> planParamDataMap;

}
