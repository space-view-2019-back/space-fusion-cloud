package com.ht.cloud.service.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: sat-user feign service
 * @author: JiachengLai
 * @create: 2022-06-13
 **/

@FeignClient("sat-basic")
public interface SatBasicFeignService {

//    @PostMapping("/user/getUserIdsByCode")
//    CommonResponse<List<SUser>> getUserIdsByCode(@RequestParam("satelliteId") Long satelliteId, @RequestParam("codeList") List<String> codeList);

}
