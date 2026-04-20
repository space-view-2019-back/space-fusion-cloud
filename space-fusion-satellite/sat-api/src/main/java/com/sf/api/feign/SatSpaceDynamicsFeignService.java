package com.sf.api.feign;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.algorithmCalc.OrbitEvolutionAnalysisDTO;
import com.ht.cloud.model.dto.algorithmCalc.TleBatchQueryAlgorithmCalcDTO;
import com.ht.cloud.model.dto.formation.SatelliteGnssData;
import com.ht.cloud.model.dto.formation.SatelliteMeaOrbitCalc;
import com.ht.cloud.model.dto.orekitCalc.EclipseCycleQueryDTO;
import com.ht.cloud.model.vo.orekitCalc.EclipseCycleResultVO;
import com.sf.api.dto.space.ManualSatelliteDTO;
import com.sf.api.dto.space.OrbitalPeriodDTO;
import com.sf.api.dto.space.PeriodNumberDTO;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * Description:
 *
 * @author wh
 * @date 2021年07月28日
 */
@FeignClient("sat-space-dynamics")
public interface SatSpaceDynamicsFeignService {

    @PostMapping("/propagate/getOrbitalPeriod")
    CommonResponse<Integer> getOrbitalPeriod(@RequestBody OrbitalPeriodDTO orbitalPeriodDTO);

    @PostMapping("/propagate/propagatePeriodNumber")
    CommonResponse<Integer> propagatePeriodNumber(@RequestBody PeriodNumberDTO periodNumberDTO);

    @PostMapping("/orbit/startCtlDeploy")
    CommonResponse<Integer> startCtlDeploy(@RequestBody QuerySatelliteDTO satelliteDTO);

    @PostMapping("/orekit/calculateEclipseCycles")
    CommonResponse<EclipseCycleResultVO> calculateEclipseCycles(@RequestBody EclipseCycleQueryDTO dto);

    @PostMapping("/alnesOrbitCalc/manualEndPlan")
    CommonResponse<EclipseCycleResultVO> manualEndPlan(@RequestBody ManualSatelliteDTO dto);

    @PostMapping("/tleAlgorithm/tleAlgorithmCalc")
    CommonResponse<List<OrbitEvolutionAnalysisDTO>> tleAlgorithmCalc(@RequestBody TleBatchQueryAlgorithmCalcDTO dto);

}
