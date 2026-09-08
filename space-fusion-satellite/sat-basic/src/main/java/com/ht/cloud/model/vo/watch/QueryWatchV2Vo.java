package com.ht.cloud.model.vo.watch;

import com.ht.cloud.model.entity.BWatchApplyCache;
import com.ht.cloud.model.entity.BWatchRule;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Schema(description = "判读规则视图对象（V2）")
public class QueryWatchV2Vo {

    /**
     * 审批信息
     */
    @Schema(description = "审批缓存信息")
    private BWatchApplyCache applyCache;

    /**
     * 规则信息
     */
    @Schema(description = "判读规则信息")
    private BWatchRule watchRule;

}
