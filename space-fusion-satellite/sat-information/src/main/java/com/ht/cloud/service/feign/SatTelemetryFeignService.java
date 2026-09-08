package com.ht.cloud.service.feign;

import com.ht.cloud.model.dto.algorithmCalc.OutsideCallBackParamDataDTO;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;


@FeignClient("sat-telemetry-statistics")
public interface SatTelemetryFeignService {

//    @PostMapping("/paramData/imageGenerate")
//    CommonResponse<Object> imageGenerate(@RequestBody BTelemetryPlan telemetryPlan);

    @PostMapping("/alnesOrbitCtl/autoCalc")
    CommonResponse<Object> autoCalc(@RequestParam("telemetryPlanId")  Long  telemetryPlanId);

    @PostMapping("/algorithm/outsideCallBack")
    CommonResponse<?> outsideCallBack(@RequestBody @Valid OutsideCallBackParamDataDTO dto);
}
