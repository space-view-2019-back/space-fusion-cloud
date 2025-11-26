package com.ht.cloud.controller;

import com.ht.cloud.model.entity.BConstellation;
import com.ht.cloud.service.IBConstellationService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 星座接口
 */
@Slf4j
@RestController
@SatPermission(satellite = true, apiDesc = "星座接口")
@RequestMapping("constellation")
public class ConstellationController {

    @Autowired
    private IBConstellationService constellationService;

    /**
     * 获取星座列表
     */
    @RequestMapping("/list")
    public CommonResponse<List<BConstellation>> queryAllConstellation() {
        return CommonResponse.success(constellationService.list());
    }

}
