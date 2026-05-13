package com.ht.cloud.service.feign;

import com.ht.cloud.model.dto.algorithmCalc.AlgorithmTimerJobParamDataDTO;
import com.ht.cloud.model.dto.algorithmCalc.TleAlgorithmTimingTaskDTO;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


@FeignClient("sat-space-dynamics")
public interface SatDynamicsFeignService {
    @PostMapping("/tleAlgorithm/tleAlgorithmTimingTask")
    CommonResponse<?> tleAlgorithmTimingTask(@RequestBody TleAlgorithmTimingTaskDTO dto);
}
