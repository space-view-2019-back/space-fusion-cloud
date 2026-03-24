package com.ht.cloud.model.vo.algorithmCalc;

import com.ht.cloud.model.enums.algorithmCalc.AlgorithmTypeEnum;
import lombok.Data;

import java.time.LocalDateTime;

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


    //参数查询范围：
    private LocalDateTime paramStartTime ;
    private LocalDateTime paramEndTime ;
}
