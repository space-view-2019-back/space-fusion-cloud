package com.ht.cloud.service.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;


@FeignClient("sat-instruction")
public interface SatInstructionFeignService {

    @PostMapping("/instruction/getSendList")
    void getSendList(@RequestParam("telemetryPlanId") Long telemetryPlanId);
}
