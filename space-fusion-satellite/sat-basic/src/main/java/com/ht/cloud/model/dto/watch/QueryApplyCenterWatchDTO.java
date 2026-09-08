package com.ht.cloud.model.dto.watch;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.entity.BWatchRule;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "申请中心判读规则查询参数")
public class QueryApplyCenterWatchDTO extends Page<BWatchRule> {

    @JsonIgnore
    @Schema(hidden = true)
    private Long loginId;

    /**
     * 1 待处理
     * 2 已处理
     * 3 已发起
     */
    @Schema(description = "查询类型（1-待处理 2-已处理 3-已发起）")
    private Integer queryType;

    @Schema(hidden = true)
    private String loginIdStr;

    public void setLoginId(Long loginId) {
        this.loginId = loginId;
        this.loginIdStr = loginId.toString();
    }
}
