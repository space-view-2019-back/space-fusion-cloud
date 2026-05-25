package com.ht.cloud.controller;

import cn.hutool.core.util.ArrayUtil;
import com.ht.cloud.model.dto.ParamDataQueryConditionDTO;
import com.ht.cloud.model.dto.algorithmCalc.AlgorithmTimerJobParamDataDTO;
import com.ht.cloud.model.dto.algorithmCalc.FindAlgorithmListDTO;
import com.ht.cloud.model.dto.algorithmCalc.OrbitEvolutionAnalysisDTO;
import com.ht.cloud.model.dto.algorithmCalc.OutsideCallBackParamDataDTO;
import com.ht.cloud.model.dto.algorithmCalc.QueryAlgorithmPackageDTO;
import com.ht.cloud.model.enums.algorithmCalc.TriggerTimingTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.AlgorithmPackageVo;
import com.ht.cloud.model.vo.algorithmCalc.BAlgorithmCalcRecordVO;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import com.ht.cloud.model.vo.param.ParamChartInfoVO;
import com.ht.cloud.service.IBAlgorithmCalcRecordService;
import com.ht.cloud.service.IRAlgorithmSatelliteService;
import com.ht.cloud.service.ISAlgorithmService;
import com.sf.core.annotation.SatPermission;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 算法计算接口
 */
@Tag(name = "algorithmController", description = "算法计算")
@SatPermission(apiDesc = "算法计算接口", satellite = true)
@Slf4j
@RestController
@RequestMapping("/algorithm")
public class AlgorithmController {

    @Autowired
    private IRAlgorithmSatelliteService algorithmSatelliteService;

    @Autowired
    private ISAlgorithmService algorithmService;

    @Autowired
    private IBAlgorithmCalcRecordService algorithmCalcRecordService;

    /**
     * 查询算法
     */
    @Operation(summary = "查询算法", description = "查询算法")
    @SatPermission(apiDesc = "查询算法", satellite = true, type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/findAlgorithmList")
    public CommonResponse<List<FindAlgorithmVo>> findAlgorithmList(@Valid @RequestBody FindAlgorithmListDTO dto) {
        List<FindAlgorithmVo> algorithmList = algorithmSatelliteService.findAlgorithmList(dto);
        return CommonResponse.success(algorithmList);
    }


    /**
     * 出境回调计算
     */
    @Operation(summary = "出境回调计算", description = "计算出境回调参数数据")
    @SatPermission(apiDesc = "出境回调计算", satellite = true, type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/outsideCallBack")
    public CommonResponse<?> outsideCallBack(@RequestBody @Valid OutsideCallBackParamDataDTO dto) {
        return algorithmSatelliteService.outsideCallBack(dto);
    }

    /**
     * 定时计算
     * @param dto
     * @return
     */
    @Operation(summary = "定时计算", description = "定时计算")
    @SatPermission(apiDesc = "定时计算", satellite = true, type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/timerJobCalculate")
    public CommonResponse<?> timerJobCalculate(@RequestBody @Valid AlgorithmTimerJobParamDataDTO dto) {
        return algorithmSatelliteService.timerJobCalculate(dto);
    }


    /**
     * tleParse回调计算
     */
    @Operation(summary = "tleUpdate回调", description = "tleParse回调")
    @SatPermission(apiDesc = "tleUpdate回调", satellite = true, type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/tleUpdateCallBack")
    public CommonResponse<?> tleUpdateCallBack(@RequestBody @Valid List<OrbitEvolutionAnalysisDTO> dtoList) {
        return algorithmSatelliteService.tleUpdateCallBack(dtoList);
    }

    @Operation(summary = "获取算法包列表", description = "获取算法包列表")
    @SatPermission(apiDesc = "获取算法包列表", satellite = true, type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/algorithmPackageList")
    public CommonResponse<List<AlgorithmPackageVo>> algorithmPackageList(@RequestBody QueryAlgorithmPackageDTO dto) {
        return algorithmSatelliteService.algorithmPackageList(dto);
    }

    /**
     * 查询算法计算结果记录(为Echarts显示特殊优化)
     *
     * @param queryCondition 查询条件，paramIds对应algorithmSatelliteId，searchTimeRange对应createTime范围
     */
    @Operation(summary = "查询算法计算结果(为Echarts显示特殊优化)", description = "查询b_algorithm_calc_record，按algorithmSatelliteId分组，为Echarts曲线展示特殊优化")
    @SatPermission(apiDesc = "查询算法计算结果(为Echarts显示特殊优化)", satellite = true)
    @PostMapping("/queryAlgorithmForEcharts")
    public CommonResponse<Map<String, ParamChartInfoVO>> queryAlgorithmForEcharts(@RequestBody ParamDataQueryConditionDTO queryCondition) {
        Long[] paramIds = queryCondition.getParamIds();
        LocalDateTime[] searchTimeRange = queryCondition.getSearchTimeRange();
        if (ArrayUtil.isEmpty(paramIds)) {
            return CommonResponse.validateError("传入参数id数组paramIds为空！");
        }
        if (ArrayUtil.isEmpty(searchTimeRange)) {
            return CommonResponse.validateError("传入查询时间范围searchTimeRange为空！");
        }

        List<BAlgorithmCalcRecordVO> records = algorithmCalcRecordService.queryForEcharts(
                Arrays.asList(paramIds), searchTimeRange[0], searchTimeRange[1]);

        Map<String, ParamChartInfoVO> resultMap = new ConcurrentHashMap<>();
        records.parallelStream().forEach(record -> {
            String key = record.getAlgorithmSatelliteId().toString();
            ParamChartInfoVO chartInfoVO = resultMap.computeIfAbsent(key, k -> new ParamChartInfoVO());
            chartInfoVO.add(record);
        });
        resultMap.forEach((key, value) -> value.end());
        return CommonResponse.success(resultMap);
    }

}
