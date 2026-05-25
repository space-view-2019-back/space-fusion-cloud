package com.ht.cloud.service.feign;

import com.ht.cloud.model.bo.watch.QueryWatchParamTotal;
import com.ht.cloud.model.bo.watch.ResetWatchRule;
import com.ht.cloud.model.bo.watch.ShowWatchRuleTotal;
import com.ht.cloud.model.dto.QueryParamDataDTO;
import com.ht.cloud.model.dto.algorithmCalc.QueryAlgorithmPackageDTO;
import com.ht.cloud.model.dto.report.BatchParamAnalyzeDTO;
import com.ht.cloud.model.dto.report.GenerateParamReportDTO;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.vo.algorithmCalc.AlgorithmPackageVo;
import com.ht.cloud.model.vo.param.AnomalyAnalyzeParamVo;
import com.ht.cloud.model.vo.report.ParamReportVO;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * Description:
 *
 * @author wh
 * @date 2021年07月28日
 */
@FeignClient("sat-telemetry-statistics")
public interface SatTelemetryStatisticsFeignService {

    @PostMapping("/paramData/analyze")
    CommonResponse<Map<Long, Map<String, List<ParamReportVO>>>> analyze(@RequestBody BatchParamAnalyzeDTO batchParamAnalyzeDTO);

    @PostMapping("/paramData/queryParam")
    CommonResponse<Map<String, List<BParamData>>> queryParam(@RequestBody QueryParamDataDTO queryCondition);

    @PostMapping("/paramData/paramList")
    CommonResponse<List<AnomalyAnalyzeParamVo>> paramList(@RequestBody QueryParamDataDTO queryCondition);

    @PostMapping("/watchRule/analyze")
    CommonResponse<ShowWatchRuleTotal> analyze(@RequestBody QueryWatchParamTotal queryWatchParamTotal);

    @PostMapping("/paramData/generateParamData")
    CommonResponse<String> generateParamData(@RequestBody GenerateParamReportDTO generateParamReportDTO);

    @PostMapping("/algorithm/algorithmPackageList")
    CommonResponse<List<AlgorithmPackageVo>> algorithmPackageList(@RequestBody QueryAlgorithmPackageDTO dto);

}
