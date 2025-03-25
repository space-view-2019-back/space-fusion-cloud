package com.sf.basic.controller;

import com.sf.basic.service.IDSysDictService;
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
 * 天气
 */
@Slf4j
@RestController
@RequestMapping("dict")
public class DictController {

    @Autowired
    private IDSysDictService dictService;


    @SatPermission(apiDesc = "枚举配置", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/getValue")
    public CommonResponse<String> getValue(@RequestParam String enumKey) {
        return CommonResponse.success(dictService.getValue(enumKey));
    }


}