package com.ht.cloud.controller;

import com.ht.cloud.model.dto.algorithmCalc.AlgorithmTimerJobParamDataDTO;
import com.ht.cloud.model.dto.algorithmCalc.OutsideCallBackParamDataDTO;
import com.ht.cloud.model.vo.algorithmCalc.AlgorithmPackageVo;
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

import java.util.List;
import java.util.Map;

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

    @Operation(summary = "获取算法包列表", description = "获取算法包列表")
    @SatPermission(apiDesc = "获取算法包列表", satellite = true, type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/algorithmPackageList")
    public CommonResponse<List<AlgorithmPackageVo>> algorithmPackageList(@RequestParam("satelliteId") Long satelliteId) {
        return algorithmSatelliteService.algorithmPackageList(satelliteId);
    }

}
