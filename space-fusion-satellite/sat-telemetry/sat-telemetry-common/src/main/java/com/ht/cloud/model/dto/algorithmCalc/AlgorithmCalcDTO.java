package com.ht.cloud.model.dto.algorithmCalc;

import com.ht.cloud.model.enums.algorithmCalc.AlgorithmCalcTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 算法计算主DTO
 */
@Data
public class AlgorithmCalcDTO {

    /**
     * 计算类型(必传)
     */
    private AlgorithmCalcTypeEnum algorithmCalcType;

    /**
     * 查询到的算法数据（必传）
     */
    private FindAlgorithmVo algorithmVo;


    //外部指定查询范围（选传）
    //参数查询范围：
    private LocalDateTime paramStartTime ;
    private LocalDateTime paramEndTime ;
}
