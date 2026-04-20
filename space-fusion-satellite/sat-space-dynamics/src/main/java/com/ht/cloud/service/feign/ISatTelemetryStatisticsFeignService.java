package com.ht.cloud.service.feign;

import com.ht.cloud.model.dto.algorithmCalc.FindAlgorithmListDTO;
import com.ht.cloud.model.dto.algorithmCalc.OrbitEvolutionAnalysisDTO;
import com.ht.cloud.model.dto.formation.QuerySatelliteGnssData;
import com.ht.cloud.model.dto.formation.SatelliteGnssData;
import com.ht.cloud.model.dto.formation.SatelliteMeaOrbitCalc;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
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

    /**
     * 查询算法列表
     * @param dto
     * @return
     */
    @PostMapping("/algorithm/findAlgorithmList")
    CommonResponse<List<FindAlgorithmVo>> findAlgorithmList(@Valid @RequestBody FindAlgorithmListDTO dto);

    /**
     * tle更新回调（保存计算完成的数据）
     * @param dtoList
     * @return
     */
    @PostMapping("/algorithm/tleUpdateCallBack")
    CommonResponse<?> tleUpdateCallBack(@RequestBody @Valid List<OrbitEvolutionAnalysisDTO> dtoList);



}
