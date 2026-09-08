package com.ht.cloud.model.vo.hy;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
@Schema(description = "寰宇应急使用申请响应")
public class RespEmergencyApplyVO {
    /**
     * 申请ID
     */
    @Schema(description = "申请token")
    private String token;

    /**
     * 卫星两行根数代号
     */
    @Schema(description = "卫星两行根数代号")
    private String satelliteCatlogNum;

    /**
     * 状态
     */
    @Schema(description = "处理状态")
    private Boolean status;


    /**
     * 卫星两行根数代号
     */
    @Schema(description = "申请描述")
    private String description;

    /**
     * 测控
     */
    @Schema(description = "应急预案计划信息")
    private RespEmergencyApplyPlanVO plans;
}
