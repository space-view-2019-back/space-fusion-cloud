package com.sf.api.form;

import com.sf.core.model.bo.CommonResponse;
import com.sf.form.model.dto.SimpleGetFormInfoListDTO;
import com.sf.form.model.vo.SimpleDynamicFormMetadataVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@FeignClient(value = "code-wave-form", contextId = "waveDynamicFormMetadataApi", path = "/dynamic-form")
public interface WaveDynamicFormMetadataApi {


    /**
     * 根据idList获取表单id Info List(不对外)
     */
    @PostMapping("/getFormInfoList")
    CommonResponse<List<SimpleDynamicFormMetadataVO>> getFormInfoList(@RequestBody SimpleGetFormInfoListDTO dto);

}
