package com.ht.cloud.model.dto.algorithmCalc;

import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmCalcTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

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

    /**
     * QUERY_BATCH 模式下由 executeAlgorithmTasksWithResult 预加载并切分好的遥测数据。
     * key 为格式化后的卫星时间字符串，与 ArgCalcBase.getParamData() 的分组 key 保持一致。
     * 非 null 时，getParamData() 将直接返回此 Map 而不再查库。
     */
    private Map<String, List<BParamData>> preloadedParamData;

    /**
     * 当前遥测实际开始时间
     * 目前只有星上异常定位用到
     */
    private LocalDateTime telemetryActualStartTime;

    /**
     * 当前遥测实际结束时间
     * 目前只有星上异常定位用到
     */
    private LocalDateTime telemetryActualEndTime;
}
