package com.sf.api.form;

import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.form.model.dto.SimpleGetFormInfoListDTO;
import com.sf.form.model.vo.SimpleDynamicFormMetadataVO;
import com.sf.form.model.vo.WaveProcessDataVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@FeignClient(value = "code-wave-form", contextId = "waveProcessApi", path = "/wave-process")
public interface WaveProcessApi {
    /**
     * 按照流程idList查询流程信息
     */
    @PostMapping("/queryProcessByIdList")
    CommonResponse<List<WaveProcessDataVO>> queryProcessByIdList(@RequestBody List<Long> processIdList);

}
