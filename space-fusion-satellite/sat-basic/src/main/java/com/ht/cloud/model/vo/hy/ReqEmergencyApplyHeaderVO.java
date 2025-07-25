package com.ht.cloud.model.vo.hy;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = false)
public class ReqEmergencyApplyHeaderVO {


    /**
     * 申请集合
     */
    private List<ReqEmergencyApplyVO> applications;
}
