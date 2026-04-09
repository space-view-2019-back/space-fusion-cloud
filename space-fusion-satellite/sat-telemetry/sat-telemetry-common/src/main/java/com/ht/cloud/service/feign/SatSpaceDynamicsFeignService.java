package com.ht.cloud.service.feign;

import com.ht.cloud.model.dto.algorithmCalc.OrbitEvolutionAnalysisDTO;
import com.ht.cloud.model.dto.algorithmCalc.TleBatchQueryAlgorithmCalcDTO;
import com.ht.cloud.model.dto.orekitCalc.EclipseCycleQueryDTO;
import com.ht.cloud.model.vo.orekitCalc.EclipseCycleResultVO;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * sat-space-dynamics 轨道动力学服务远程调用
 */
@FeignClient("sat-space-dynamics")
public interface SatSpaceDynamicsFeignService {

    @PostMapping("/orekit/calculateEclipseCycles")
    CommonResponse<EclipseCycleResultVO> calculateEclipseCycles(@RequestBody EclipseCycleQueryDTO dto);

    @PostMapping("/tleAlgorithm/tleAlgorithmCalc")
    CommonResponse<List<OrbitEvolutionAnalysisDTO>> tleAlgorithmCalc(@RequestBody TleBatchQueryAlgorithmCalcDTO dto);
}
