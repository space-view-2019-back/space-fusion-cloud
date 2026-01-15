package com.sf.basic.service.feign;


import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.dto.satellie.SatBasicSatellitesDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.Map;


@Profile(SfCoreSystemGlobalConstant.SAT_KEY)
@FeignClient("sat-basic")
public interface SatBasicFeignService {

    /**
     * 返回获取历史在管卫星ID与名称的映射
     * @return
     */
    @PostMapping("/satellite/historyMap")
    CommonResponse<Map<Long, String>> satelliteNameMapping();

}
