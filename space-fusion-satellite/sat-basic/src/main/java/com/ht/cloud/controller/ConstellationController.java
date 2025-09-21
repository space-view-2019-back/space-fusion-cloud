package com.ht.cloud.controller;

import com.ht.cloud.model.entity.BConstellation;
import com.ht.cloud.service.IBConstellationService;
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
@RequestMapping("constellation")
public class ConstellationController {

    @Autowired
    private IBConstellationService constellationService;

    /**
     * 获取星座列表。
     * <p>
     * 该接口返回系统中所有星座的列表，并返回成功响应。
     *
     * @return CommonResponse<List < BConstellation>> 返回包含星座信息的通用响应对象。
     */
    @RequestMapping("/list")
    public CommonResponse<List<BConstellation>> queryAllConstellation() {
        return CommonResponse.success(constellationService.list());
    }

}
