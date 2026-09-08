package com.ht.cloud.controller;

import com.ht.cloud.model.entity.BConstellation;
import com.ht.cloud.service.IBConstellationService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 星座接口
 */
@Slf4j
@Tag(name = "constellationController", description = "星座接口相关的功能，包括星座列表查询等功能")
@RestController
@SatPermission(satellite = true, apiDesc = "星座接口")
@RequestMapping("constellation")
public class ConstellationController {

    @Autowired
    private IBConstellationService constellationService;

    /**
     * 获取星座列表
     */
    @Operation(summary = "获取星座列表", description = "获取全部星座信息列表")
    @PostMapping("/list")
    @SatPermission(satellite = true, apiDesc = "获取星座列表")
    public CommonResponse<List<BConstellation>> queryAllConstellation() {
        return CommonResponse.success(constellationService.list());
    }

}
