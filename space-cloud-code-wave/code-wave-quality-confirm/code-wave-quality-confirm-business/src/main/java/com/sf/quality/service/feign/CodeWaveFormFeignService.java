package com.sf.quality.service.feign;


import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.dto.wave.SfGetFormInfoListDTO;
import com.sf.core.model.vo.wave.SfDynamicFormMetadataVO;
import com.sf.core.model.vo.wave.SfWaveResourceInitiatorPermissionVo;
import com.sf.core.model.vo.wave.SfWaveResourceVo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;


@FeignClient("code-wave-form")
public interface CodeWaveFormFeignService {

    @PostMapping("/wave-menu/findAllMenuResource")
    CommonResponse<List<SfWaveResourceVo>> findAllMenuResource();


    @PostMapping("/wave-menu/findAllMenuResourceInitPerm")
    CommonResponse<List<SfWaveResourceInitiatorPermissionVo>> findAllMenuResourceInitPerm();


    @PostMapping("/dynamic-form/getFormInfoList")
    CommonResponse<List<SfDynamicFormMetadataVO>> getFormInfoList(@RequestBody SfGetFormInfoListDTO dto);
}
