package com.ht.cloud.service.feign;

import com.ht.cloud.model.dto.ait.QueryAitRecord;
import com.ht.cloud.model.entity.BParamData;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

        @PostMapping("/param/aitRecord")
        CommonResponse<List<BParamData>> queryAitRecord(@RequestBody QueryAitRecord queryAitRecord);

}
