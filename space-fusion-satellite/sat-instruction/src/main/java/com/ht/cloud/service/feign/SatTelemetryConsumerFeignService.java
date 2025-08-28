package com.ht.cloud.service.feign;

import com.ht.cloud.model.bo.CheckSubscribe;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;


/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2023-05-29
 **/

@FeignClient("sat-telemetry-processing")
public interface SatTelemetryConsumerFeignService {

    @PostMapping("/check/subscribe")
    CommonResponse<Long> subscribe(@RequestBody CheckSubscribe checkSubscribe);

    @PostMapping("/check/cancelSubscribe")
    void cancelSubscribe(@RequestParam("subscribeId") Long subscribeId);

    /**
     * 获取卫星星时
     */
    @PostMapping("/telemetryFrame/getSatelliteTime")
    CommonResponse<String> getSatelliteTime(@RequestParam("satelliteId") Long satelliteId,
                                            @RequestParam("taskId") Long taskId,
                                            @RequestParam("delay") Boolean delay);

}
