package com.sf.quality.service.feign;


import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.process.SubmitProcessBO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;


@FeignClient("space-cloud-office-platform")
public interface SpaceFusionOfficePlatformFeignService {

    /**
     * 发起流程，返回流程ID
     * @return
     */
    @PostMapping("/process/submit")
    CommonResponse<Long> processSubmit(@RequestBody SubmitProcessBO submitProcessBO);

}
