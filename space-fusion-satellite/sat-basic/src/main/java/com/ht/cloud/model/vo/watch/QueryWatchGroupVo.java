package com.ht.cloud.model.vo.watch;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.enums.ParamTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "判读规则分组视图对象")
public class QueryWatchGroupVo {


    /**
     * 参数类型
     */
    @Schema(description = "参数类型")
    private ParamTypeEnum paramType;

    /**
     * 参数信息
     */
    @Schema(description = "参数信息")
    private String paramInfo;

    /**
     * 参数ID
     */
    @Schema(description = "参数ID")
    private Long paramId;

    /**
     *  规则列表(常规)
     */
    @Schema(description = "常规规则列表")
    private List<QueryWatchV2Vo> watchRules;

    /**
     *  规则列表(AI推荐)
     */
    @Schema(description = "AI推荐规则列表")
    private  List<QueryWatchV2Vo> aiWatchRules;

    public LocalDateTime aiTime(){
        return   CollectionUtil.isNotEmpty(aiWatchRules)?aiWatchRules.getFirst().getWatchRule().getAnomalyResultTime(): null;
    }

}
