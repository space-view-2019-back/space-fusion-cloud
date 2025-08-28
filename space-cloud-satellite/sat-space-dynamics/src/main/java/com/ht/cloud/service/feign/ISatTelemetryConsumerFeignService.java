package com.ht.cloud.service.feign;

import com.ht.cloud.model.dto.ParamDataQueryConditionDTO;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-04-08
 **/
@FeignClient("sat-telemetry")
public interface ISatTelemetryConsumerFeignService {

    /**
     * 遥测参数历史查询
     */
    @PostMapping("/paramData/queryForTable")
    CommonResponse<List<Map<String, Object>>> queryForTable(@RequestBody ParamDataQueryConditionDTO queryCondition);

    /**
     * 根据遥测帧表获取里指定星时最近的数据星时
     */
    @RequestMapping("/telemetryFrame/queryLatestSatelliteTime")
    CommonResponse<LocalDateTime> queryLatestSatelliteTime(@RequestParam Long satelliteId, @RequestParam TelemetryTypeEnum[] typeEnums, @RequestParam String t0);
}
