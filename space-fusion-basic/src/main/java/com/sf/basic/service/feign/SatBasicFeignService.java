package com.sf.basic.service.feign;


import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.feign.sat.basic.SatBasicSatellitesDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.Map;


@FeignClient("sat-basic")
public interface SatBasicFeignService {


    /**
     * 返回卫星 ID与名称的映射
     *
     * @param queryDto
     * @return
     */
    @PostMapping("/11/11")
    CommonResponse<Map<Long, String>> satelliteNameMapping(@RequestBody SatBasicSatellitesDTO queryDto);


}
