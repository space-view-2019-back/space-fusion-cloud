package com.ht.cloud.service.feign;

import com.sf.core.model.bo.CommonResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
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
    CommonResponse<Integer> getOrbitalPeriod(@RequestParam("satelliteId") Long satelliteId,
                                             @RequestParam("startTime") String startTime,
                                             @RequestParam("endTime") String endTime);

    @PostMapping("/propagate/propagatePeriodNumber")
    CommonResponse<Integer> propagatePeriodNumber(@RequestParam("satelliteId") Long satelliteId,
                                                  @RequestParam("startTime") String taskStartTime);
}
