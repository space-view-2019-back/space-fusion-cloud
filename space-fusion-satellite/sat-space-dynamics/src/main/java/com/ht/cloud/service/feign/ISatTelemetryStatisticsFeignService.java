package com.ht.cloud.service.feign;

import com.ht.cloud.model.dto.ParamDataQueryConditionDTO;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.formation.SatelliteMeaOrbitCalc;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;


@FeignClient("sat-telemetry-statistics")
public interface ISatTelemetryStatisticsFeignService {

    /**
     * 遥测参数历史查询
     */
    @PostMapping("/alnesOrbitCtl/generateTrackControlPlan")
    CommonResponse<String> generateTrackControlPlan(@RequestBody SatelliteMeaOrbitCalc meaOrbitCalc);


}
