package com.ht.cloud.model.vo.algorithmCalc;

import com.ht.cloud.model.enums.algorithmCalc.AlgorithmResultTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.TriggerTimingTypeEnum;
import lombok.Data;

@Data
public class FindAlgorithmVo {
    /**
     * 算法id
     */
    private Long algorithmId;
    /**
     * 算法类类型枚举值
     */
    private AlgorithmTypeEnum algorithmType;

    /**
     * 算法关联卫星id
     */
    private Long algorithmSatelliteId;


    /**
     * 卫星id
     */
    private Long satelliteId;

    /**
     * 参数映射
     */
    private String paramMapping;

    /**
     * 结果描述映射
     */
    private String algorithmResultDesc;

    /**
     * 输出结果类型
     */
    private AlgorithmResultTypeEnum algorithmResultType;

    /**
     * 触发时机类型
     */
    private TriggerTimingTypeEnum triggerTimingType;
}
