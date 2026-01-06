package com.ht.cloud.model.vo.watch;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.enums.ParamTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class QueryWatchGroupVo {


    /**
     * 参数类型
     */
    private ParamTypeEnum paramType;

    /**
     * 参数信息
     */
    private String paramInfo;

    /**
     * 参数ID
     */
    private Long paramId;

    /**
     *  规则列表(常规)
     */
    private List<QueryWatchV2Vo> watchRules;

    /**
     *  规则列表(AI推荐)
     */
    private  List<QueryWatchV2Vo> aiWatchRules;

    public LocalDateTime aiTime(){
        return   CollectionUtil.isNotEmpty(aiWatchRules)?aiWatchRules.getFirst().getWatchRule().getAnomalyResultTime(): null;
    }

}
