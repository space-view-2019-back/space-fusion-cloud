package com.sf.basic.service.feign;


import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.wave.SfWaveResourceInitiatorPermissionVo;
import com.sf.core.model.vo.wave.SfWaveResourceVo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.List;

@Profile(SfCoreSystemGlobalConstant.UN_SAT_KEY)
@FeignClient("code-wave-form")
public interface CodeWaveFormFeignService {

    @PostMapping("/wave-menu/findAllMenuResource")
    CommonResponse<List<SfWaveResourceVo>> findAllMenuResource();


    @PostMapping("/wave-menu/findAllMenuResourceInitPerm")
    CommonResponse<List<SfWaveResourceInitiatorPermissionVo>> findAllMenuResourceInitPerm();

}
