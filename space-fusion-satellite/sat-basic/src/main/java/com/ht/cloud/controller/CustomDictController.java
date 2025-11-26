package com.ht.cloud.controller;

import com.ht.cloud.service.IDCustomDictService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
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
@RestController
@SatPermission(satellite = true, apiDesc = "自定义字典管理")
@RequestMapping("/customDict")
public class CustomDictController {

    @Autowired
    private IDCustomDictService customDictService;

    /**
     * 字典值获取
     */
    @PostMapping("/get")
    @SatPermission(satellite = true, apiDesc = "字典值获取", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<String> get(@RequestParam String label) {
        return CommonResponse.success(customDictService.getValue(label));
    }

}
