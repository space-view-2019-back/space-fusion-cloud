package com.ht.cloud.model.vo.algorithmCalc;

import com.ht.cloud.model.enums.algorithmCalc.AlgorithmTypeEnum;
import lombok.Data;

@Data
public class AlgorithmPackageVo {
    /**
     * 参数代号 卫星算法关联表的主键id
     */
    private Long paramCode;

    /**
     * 参数名称
     */
    private String paramName;

    /**
     * 处理描述
     */
    private String resultDesc;

}
