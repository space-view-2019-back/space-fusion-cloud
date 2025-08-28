package com.ht.cloud.service.feign;

import com.ht.cloud.model.bo.TempSatelliteFrameData;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * @program: sat-manager-cloud
 * @description: sat-user feign service
 * @author: JiachengLai
 * @create: 2022-06-13
 **/

@FeignClient("sat-information")
public interface SatInfoFeignService {

    @PostMapping("/tcpService/receiveTempFrame")
    CommonResponse<?> receiveTempFrame(@RequestBody TempSatelliteFrameData satelliteFrameData);

}
