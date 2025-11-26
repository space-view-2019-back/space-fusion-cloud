package com.sf.api.feign;

import com.sf.api.dto.space.OrbitalPeriodDTO;
import com.sf.api.dto.space.PeriodNumberDTO;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Description:
 *
 * @author wh
 * @date 2021年07月28日
 */
@FeignClient("sat-space-dynamics")
public interface SatSpaceDynamicsFeignService {

    @PostMapping("/propagate/getOrbitalPeriod")
    CommonResponse<Integer> getOrbitalPeriod(@RequestBody OrbitalPeriodDTO orbitalPeriodDTO);

    @PostMapping("/propagate/propagatePeriodNumber")
    CommonResponse<Integer> propagatePeriodNumber(@RequestBody PeriodNumberDTO periodNumberDTO);
}
