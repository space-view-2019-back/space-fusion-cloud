package com.ht.cloud.model.vo.hy;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = false)
public class ReqInsApplyHeaderVo {


    /**
     * 申请集合
     */
    private List<ReqInsApplyVo> applications = new ArrayList<>();
}
