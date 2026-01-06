package com.ht.cloud.service.feign;

import com.ht.cloud.vo.QueryInstructionQueueDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;


@FeignClient("sat-instruction")
public interface SatInstructionFeignService {

    @PostMapping("/instructionQueue/getSendList")
    void getSendList(@RequestBody QueryInstructionQueueDto queryInstructionQueueDto);
}
