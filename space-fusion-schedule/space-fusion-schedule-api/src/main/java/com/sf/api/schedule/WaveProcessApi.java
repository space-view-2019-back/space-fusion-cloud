package com.sf.api.schedule;

import com.sf.core.model.bo.CommonResponse;
import com.sf.schedule.model.vo.WaveProcessDataVO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@FeignClient(value = "code-wave-form", contextId = "waveProcessApi", path = "/wave-process")
public interface WaveProcessApi {
    /**
     * 按照流程idList查询流程信息
     */
    @PostMapping("/queryProcessByIdList")
    CommonResponse<List<WaveProcessDataVO>> queryProcessByIdList(@RequestBody List<Long> processIdList);

}
