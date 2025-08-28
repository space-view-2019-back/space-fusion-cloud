package com.ht.cloud.model.vo.hy;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.HashMap;
import java.util.Map;

@Data
@EqualsAndHashCode(callSuper = false)
public class ReqInsApplyVo {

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
    private ReqInsApplyDetailVo ttc;

    /**
     * 数传
     */
    private ReqInsApplyDetailVo hdt;


    private Map<String, String> constraints = new HashMap<>();
}
