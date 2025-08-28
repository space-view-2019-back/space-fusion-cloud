package com.ht.cloud.service.feign;

import com.ht.cloud.model.dto.TaskDataHandleDTO;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Description:
 *
 * @author wh
 * @date 2021年07月28日
 */
@FeignClient("sat-data-transmission")
public interface SatDataTransFeignService {

    @PostMapping("/dataTransmission/manualHandle")
    CommonResponse<?> manualHandle(@RequestBody TaskDataHandleDTO handleInfo);

}
