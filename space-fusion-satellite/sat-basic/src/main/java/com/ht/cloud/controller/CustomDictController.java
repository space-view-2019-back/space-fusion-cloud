package com.ht.cloud.controller;

import com.ht.cloud.service.IDCustomDictService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 自定义字典管理
 */
@Slf4j
@Tag(name = "customDictController", description = "自定义字典管理相关的接口，包括字典值的获取等功能")
@RestController
@SatPermission(satellite = true, apiDesc = "自定义字典管理")
@RequestMapping("/customDict")
public class CustomDictController {

    @Autowired
    private IDCustomDictService customDictService;

    /**
     * 字典值获取
     */
    @Operation(summary = "字典值获取", description = "根据字典标识获取自定义字典值")
    @PostMapping("/get")
    @SatPermission(satellite = true, apiDesc = "字典值获取", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<String> getValue(@RequestParam String label) {
        return CommonResponse.success(customDictService.getValue(label));
    }

}
