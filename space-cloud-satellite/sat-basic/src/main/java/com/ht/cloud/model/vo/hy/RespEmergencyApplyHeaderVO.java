package com.ht.cloud.model.vo.hy;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = false)
public class RespEmergencyApplyHeaderVO {

    /**
     * 申请集合
     */
    private List<RespEmergencyApplyVO> responses;
}
