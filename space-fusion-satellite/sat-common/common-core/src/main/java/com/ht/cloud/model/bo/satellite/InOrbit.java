package com.ht.cloud.model.dto.satellite;


import com.sf.core.utils.StrUtil;
import lombok.Data;

/**
 * 在轨参数，用于存储卫星在轨参数信息。
 */
@Data
public class InOrbit {

    /**
     * TLE编码
     */
    private String tleCode = StrUtil.EMPTY;

    /**
     * 国内编码
     */
    private String domesticCode = StrUtil.EMPTY;

    /**
     * 轨道描述
     */
    private String orbitDescription = StrUtil.EMPTY;

}
