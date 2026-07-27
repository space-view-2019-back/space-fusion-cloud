package com.sf.api.feign;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.algorithmCalc.OrbitEvolutionAnalysisDTO;
import com.ht.cloud.model.dto.algorithmCalc.TleBatchQueryAlgorithmCalcDTO;
import com.ht.cloud.model.dto.formation.SatelliteGnssData;
import com.ht.cloud.model.dto.formation.SatelliteMeaOrbitCalc;
import com.ht.cloud.model.dto.orekitCalc.EclipseCycleQueryDTO;
import com.ht.cloud.model.dto.orekitCalc.GnssOrbitPropagateDTO;
import com.ht.cloud.model.dto.orekitCalc.SunVectorJ2000DTO;
import com.ht.cloud.model.vo.orekitCalc.EclipseCycleResultVO;
import com.ht.cloud.model.vo.orekitCalc.GnssOrbitPropagateVO;
import com.ht.cloud.model.vo.orekitCalc.SunVectorJ2000VO;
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

    /**
     * GNSS 轨道递推误差计算（供星上异常定位算法模块四使用）
     */
    @PostMapping("/orekit/propagateGnssOrbitError")
    CommonResponse<GnssOrbitPropagateVO> propagateGnssOrbitError(@RequestBody GnssOrbitPropagateDTO dto);

    /**
     * GNSS 轨道递推误差批量计算（供星上异常定位算法模块四批量预处理使用）
     * <p>按入参顺序返回等长结果列表，单条计算失败时对应元素为 null。</p>
     */
    @PostMapping("/orekit/propagateGnssOrbitErrorBatch")
    CommonResponse<List<GnssOrbitPropagateVO>> propagateGnssOrbitErrorBatch(@RequestBody List<GnssOrbitPropagateDTO> dtoList);

    /**
     * 批量获取 J2000 坐标系太阳方向单位矢量（供太敏数据交叉诊断算法步骤2使用）
     * <p>按入参顺序返回等长结果列表，单条计算失败时对应元素为 null。</p>
     */
    @PostMapping("/orekit/getSunVectorJ2000Batch")
    CommonResponse<List<SunVectorJ2000VO>> getSunVectorJ2000Batch(@RequestBody List<SunVectorJ2000DTO> dtoList);

}
