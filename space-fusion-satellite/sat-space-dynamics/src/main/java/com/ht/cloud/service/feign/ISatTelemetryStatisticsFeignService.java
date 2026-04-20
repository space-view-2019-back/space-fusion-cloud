package com.ht.cloud.service.feign;

import com.ht.cloud.model.dto.formation.QuerySatelliteGnssData;
import com.ht.cloud.model.dto.formation.SatelliteGnssData;
import com.ht.cloud.model.dto.formation.SatelliteMeaOrbitCalc;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;


@FeignClient("sat-telemetry-statistics")
public interface ISatTelemetryStatisticsFeignService {

    /**
     * 查询GNSS数据
     * @param querySatelliteGnssData
     * @return
     */
    @PostMapping("/paramData/queryGnssData")
    CommonResponse<List<SatelliteGnssData>>  queryGnssData(@RequestBody QuerySatelliteGnssData querySatelliteGnssData);



}
