package com.ht.cloud.service.feign;


import com.ht.cloud.model.dto.template.QueryProcessTemplateDTO;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.process.SubmitProcessBO;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;


@FeignClient("space-cloud-office-platform")
public interface SpaceFusionOfficePlatformFeignService {

    /**
     * 发起流程，返回流程ID
     * @return
     */
    @PostMapping("/process/submit")
    CommonResponse<Long> processSubmit(@RequestBody SubmitProcessBO submitProcessBO);

    @PostMapping("/processTemplate/getSysTemplateConfig")
    CommonResponse<List<SfProcessNodeVo>> queryProcessTemplate(@RequestBody QueryProcessTemplateDTO queryProcessTemplateDTO);

}
