package com.sf.basic.controller;


import com.sf.basic.model.vo.system.SystemVo;
import com.sf.basic.service.IBSystemService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;


/**
 * 系统配置接口
 */
@Slf4j
@RestController
@RequestMapping("system")
@SatPermission(apiDesc = "系统配置", satellite = false)
public class SystemController {

    @Autowired
    private IBSystemService systemService;


    /**
     * 获取授权系统列表
     *
     * @return
     */
    @SatPermission(apiDesc = "获取授权系统列表", satellite = false)
    @GetMapping("/assignList")
    public CommonResponse<List<SystemVo>> assignList() {
        return CommonResponse.success(systemService.assignList(SpaceFusionStpUtil.getLoginInfo().getSystems(),Boolean.FALSE));
    }

    /**
     * 获取系统选择列表
     *
     * @return
     */
    @SatPermission(apiDesc = "获取系统选择列表", satellite = false,type = ApiTypeEnum.PUBLIC_API)
    @GetMapping("/selectList")
    public CommonResponse<List<SystemVo>> selectList() {
        return CommonResponse.success(systemService.assignList(SpaceFusionStpUtil.getLoginInfo().getSystems(),true));
    }

}