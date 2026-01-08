package com.ht.cloud.service.feign;

import com.ht.cloud.model.entity.STelemetryPlanInstructionLog;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: 指令微服务接口远程调用
 * @author: JiachengLai
 * @create: 2021-04-19
 **/
@FeignClient("sat-instruction")
public interface InstructionFeignService {

    @PostMapping(value = "/instructionLog/query")
    CommonResponse<List<STelemetryPlanInstructionLog>> queryInstructionLogs(
            @RequestParam("satelliteId") Long satelliteId,
            @RequestParam("startTime") @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam("endTime") @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime);
}
