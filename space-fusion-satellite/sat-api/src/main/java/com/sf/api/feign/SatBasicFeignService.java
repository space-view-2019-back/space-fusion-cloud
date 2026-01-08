package com.sf.api.feign;

import com.sf.api.dto.basic.AutoJobDto;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;


@FeignClient("sat-basic")
public interface SatBasicFeignService {

    /**
     * 字典表获取
     */
    @PostMapping("/customDict/get")
    CommonResponse<String> customDictGet(@RequestParam(name = "label") String label);

    /**
     * 保存遥测圈次的定时脚本
     * @param autoJobDto
     * @return
     */
    @PostMapping("/telemetryPlan/saveScheduleJob")
    CommonResponse<Object> saveScheduleJob(@RequestBody @Valid AutoJobDto autoJobDto);

}
