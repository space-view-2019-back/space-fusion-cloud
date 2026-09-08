package com.ht.cloud.model.vo.hy;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = false)
@Schema(description = "寰宇应急使用申请响应集合")
public class RespEmergencyApplyHeaderVO {

    /**
     * 申请集合
     */
    @Schema(description = "应急使用申请列表")
    private List<RespEmergencyApplyVO> responses;
}
