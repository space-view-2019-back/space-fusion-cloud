package com.ht.cloud.controller;

import com.ht.cloud.model.dto.algorithmCalc.OutsideCallBackParamDataDTO;
import com.ht.cloud.service.IRAlgorithmSatelliteService;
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
import org.springframework.web.bind.annotation.RestController;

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

    /**
     * 出境回调计算
     */
    @Operation(summary = "出境回调计算", description = "计算出境回调参数数据")
    @SatPermission(apiDesc = "出境回调计算", satellite = true, type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/outsideCallBack")
    public CommonResponse<?> outsideCallBack(@RequestBody @Valid OutsideCallBackParamDataDTO dto) {
        return algorithmSatelliteService.outsideCallBack(dto);
    }

}
