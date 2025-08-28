package com.ht.cloud.model.vo;

import lombok.Data;

@Data
public class StationDetailInfoVO {

    /**
     * 地面站ID
     */
    private Long id;

    /**
     * 地面站名称
     */
    private String name;

    /**
     * 地面站支持的功能
     */
    private String function;
}
