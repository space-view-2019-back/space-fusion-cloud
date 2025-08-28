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


@Slf4j
@RestController
@RequestMapping("/customDict")
public class CustomDictController {

    @Autowired
    private IDCustomDictService customDictService;

    /**
     * 获取供应商列表。
     * <p>
     * 查询并返回所有供应商的信息，并按供应商名称降序排序。
     * </p>
     *
     * @return 返回包含供应商列表的响应对象
     */
    @PostMapping("/get")
    @SatPermission(apiDesc = "字典值获取", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<String> get(@RequestParam String label) {
        return CommonResponse.success(customDictService.getValue(label));
    }

}
