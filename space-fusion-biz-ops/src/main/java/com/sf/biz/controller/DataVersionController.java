package com.sf.biz.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.version.DataVersionQueryDTO;
import com.sf.biz.model.vo.version.DataVersionQueryVO;
import com.sf.biz.service.IBDataVersionService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 数据版本接口
 */
@Hidden
@Slf4j
@RestController
@RequestMapping("/data-version")
@SatPermission(apiDesc = "/数据版本接口")
public class DataVersionController {


    @Autowired
    private IBDataVersionService dataVersionService;

    /**
     * 历史版本查询
     * @param queryDTO 历史版本查询
     */
    @SatPermission(apiDesc = "历史版本查询")
    @PostMapping("/listPage")
    public CommonResponse<Page<DataVersionQueryVO>> listPage(@RequestBody @Valid DataVersionQueryDTO queryDTO) {
        return CommonResponse.success(dataVersionService.listPage(queryDTO));
    }


    /**
     * 版本详情
     * @param dataId 版本详情
     */
    @SatPermission(apiDesc = "历史版本查询")
    @PostMapping("/detail")
    public CommonResponse<DataVersionQueryVO> detail(@RequestParam Long dataId) {
        return CommonResponse.success(dataVersionService.detail(dataId));
    }
}
