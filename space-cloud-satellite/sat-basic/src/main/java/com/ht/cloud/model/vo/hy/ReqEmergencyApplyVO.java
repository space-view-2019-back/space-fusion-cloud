package com.ht.cloud.model.vo.hy;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class ReqEmergencyApplyVO {

    /**
     * 申请ID
     */
    private String token;

    /**
     * 卫星两行根数代号
     */
    private String satelliteCatlogNum;

    /**
     * 测控
     */
    private ReqEmergencyApplyDetailVO ttc;

    /**
     * 数传
     */
    private ReqEmergencyApplyDetailVO hdt;
}
