package com.ht.cloud.service.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * @author WangHuan
 * @date 2021年4月30日
 */
@FeignClient("sat-information")
public interface SatInformationService {

    @PostMapping("/dataTransmission/end/notify")
    public void dataTransmissionEndNotify(@RequestParam("sendId") Long sendId, @RequestParam("dataTransmissionId") Long dataTransmissionId);

}
