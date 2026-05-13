package com.ht.cloud.controller;


import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.bo.tle.EvolutionAnalysisParse;
import com.ht.cloud.model.bo.tle.EvolutionLifeAnalysisParse;
import com.ht.cloud.model.dto.algorithmCalc.OrbitEvolutionAnalysisDTO;
import com.ht.cloud.model.dto.algorithmCalc.TleAlgorithmTimingTaskDTO;
import com.ht.cloud.model.dto.algorithmCalc.TleBatchQueryAlgorithmCalcDTO;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmCalcTypeEnum;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBTleService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Future;

/**
 * TLE算法
 */
@Tag(name = "tleAlgorithmController", description = "TLE算法")
@Slf4j
@RestController
@RequestMapping("/tleAlgorithm")
@SatPermission(apiDesc = "TLE算法", satellite = true)
public class TleAlgorithmController {

    @Autowired
    private IBTleService tleService;

    @Autowired
    private IBSatelliteService satelliteService;

    /**
     * TEL轨道算法计算
     * @param
     * @return List<OrbitEvolutionAnalysisDTO>
     */
    @Operation(summary = "TEL轨道算法计算", description = "TEL轨道算法计算")
    @SatPermission(apiDesc = "TEL轨道算法计算", type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/tleAlgorithmCalc")
    public CommonResponse<List<OrbitEvolutionAnalysisDTO>> tleAlgorithmCalc(@RequestBody @Valid TleBatchQueryAlgorithmCalcDTO dto) {
        List<BTle> tleList = tleService.lambdaQuery().eq(BTle::getSatelliteId, dto.getSatelliteId())
                .between(BTle::getTleTime, dto.getStartTime(), dto.getEndTime()).orderByAsc(BTle::getTleTime).list();
        // 根据tle时间获取到所有的时间段，也就是每两个tleTime就是开始和结束，因为目前是按tleTime增序
        if (CollectionUtil.isNotEmpty(tleList)) {
            List<OrbitEvolutionAnalysisDTO> allResults = new ArrayList<>();
            BSatellite satellite = satelliteService.getById(dto.getSatelliteId());
            List<Future<List<OrbitEvolutionAnalysisDTO>>> futures = new ArrayList<>(tleList.size());

            for (int i = 0; i < tleList.size(); i++) {
                BTle currentTle = tleList.get(i);
                // 区间结束时间：下一条 TLE 的时间，或请求的 endTime
                LocalDateTime intervalEnd = (i < tleList.size() - 1)
                        ? tleList.get(i + 1).getTleTime()
                        : dto.getEndTime();

                EvolutionAnalysisParse parser = new EvolutionAnalysisParse(
                        currentTle,
                        satellite,
                        AlgorithmCalcTypeEnum.QUERY_BATCH,
                        intervalEnd
                );
                futures.add(VirtualThreadExecutorSingleton.getInstance().submit(parser::parse));
            }

            for (Future<List<OrbitEvolutionAnalysisDTO>> future : futures) {
                try {
                    List<OrbitEvolutionAnalysisDTO> results = future.get();
                    if (results != null) {
                        allResults.addAll(results);
                    }
                } catch (Exception e) {
                    log.error("TLE算法并发计算异常", e);
                }
            }
            return CommonResponse.success(allResults);
        }
        return CommonResponse.success();
    }

    /**
     * tle定时算法任务
     */
    @Operation(summary = "tle定时算法任务", description = "tle定时算法任务")
    @SatPermission(apiDesc = "tle定时算法任务", type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/tleAlgorithmTimingTask")
    public CommonResponse<?> tleAlgorithmTimingTask(@RequestBody TleAlgorithmTimingTaskDTO dto) {
        EvolutionLifeAnalysisParse parser = new EvolutionLifeAnalysisParse(
                dto.getSatelliteId(),
                AlgorithmCalcTypeEnum.NORMAL
        );
        parser.startParse();
        return CommonResponse.success();
    }

}
