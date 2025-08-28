package com.ht.cloud.service.feign;

import com.ht.cloud.model.entity.BTelemetryPlan;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


@FeignClient("sat-telemetry")
public interface SatTelemetryFeignService {

    @PostMapping("/paramData/imageGenerate")
    CommonResponse<Object> imageGenerate(@RequestBody BTelemetryPlan telemetryPlan);

}
