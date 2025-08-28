package com.ht.cloud.model.vo.hy;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class RespEmergencyApplyPlanVO {

    /**
     * 测控
     */
    private RespEmergencyApplyDetailVO ttc;

    /**
     * 数传
     */
    private RespEmergencyApplyDetailVO hdt;
}
