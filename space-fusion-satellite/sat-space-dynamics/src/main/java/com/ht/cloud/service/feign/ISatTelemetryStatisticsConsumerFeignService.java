package com.ht.cloud.service.feign;

import com.ht.cloud.model.dto.ParamDataQueryConditionDTO;
import com.ht.cloud.model.dto.algorithmCalc.FindAlgorithmListDTO;
import com.ht.cloud.model.dto.algorithmCalc.OrbitEvolutionAnalysisDTO;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-04-08
 **/
@FeignClient("sat-telemetry-statistics")
public interface ISatTelemetryStatisticsConsumerFeignService {

    /**
     * 查询算法列表
     * @param dto
     * @return
     */
    @PostMapping("/algorithm/findAlgorithmList")
    CommonResponse<List<FindAlgorithmVo>> findAlgorithmList(@Valid @RequestBody FindAlgorithmListDTO dto);

    /**
     * tle更新回调（保存计算完成的数据）
     * @param dtoList
     * @return
     */
    @PostMapping("/algorithm/tleUpdateCallBack")
    CommonResponse<?> tleUpdateCallBack(@RequestBody @Valid List<OrbitEvolutionAnalysisDTO> dtoList);
}
