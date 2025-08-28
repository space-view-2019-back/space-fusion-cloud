package com.ht.cloud.service.feign;

import com.ht.cloud.model.dto.ParamDataQueryConditionDTO;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;


@FeignClient("sat-basic")
public interface SatBasicFeignService {

    /**
     * 字典表获取
     */
    @PostMapping("/customDict/get")
    CommonResponse<String> customDictGet(@RequestParam(name = "label") String label);

}
