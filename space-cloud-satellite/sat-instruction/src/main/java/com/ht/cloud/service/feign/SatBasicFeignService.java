package com.ht.cloud.service.feign;

import com.sf.core.model.bo.CommonResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;


@FeignClient("sat-basic")
public interface SatBasicFeignService {

    /**
     * 字典表获取
     */
    @PostMapping("/customDict/get")
    CommonResponse<String> customDictGet(@RequestParam(name = "label") String label);

}
