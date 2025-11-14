package com.sf.quality.service.feign;


import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.wave.SfWaveResourceInitiatorPermissionVo;
import com.sf.core.model.vo.wave.SfWaveResourceVo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;


@FeignClient(name = "code-wave-form", contextId = "codeWaveFormFeignService")
public interface CodeWaveFormFeignService {

    @PostMapping("/wave-menu/findAllMenuResource")
    CommonResponse<List<SfWaveResourceVo>> findAllMenuResource();


    @PostMapping("/wave-menu/findAllMenuResourceInitPerm")
    CommonResponse<List<SfWaveResourceInitiatorPermissionVo>> findAllMenuResourceInitPerm();

}
