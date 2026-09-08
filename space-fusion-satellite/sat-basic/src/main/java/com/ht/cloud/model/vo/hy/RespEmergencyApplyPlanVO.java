package com.ht.cloud.model.vo.hy;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
@Schema(description = "寰宇应急使用申请计划信息")
public class RespEmergencyApplyPlanVO {

    /**
     * 测控
     */
    @Schema(description = "测控计划")
    private RespEmergencyApplyDetailVO ttc;

    /**
     * 数传
     */
    @Schema(description = "数传计划")
    private RespEmergencyApplyDetailVO hdt;
}
