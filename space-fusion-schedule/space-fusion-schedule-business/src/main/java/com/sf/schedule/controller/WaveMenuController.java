package com.sf.schedule.controller;

import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.vo.wave.SfWaveResourceInitiatorPermissionVo;
import com.sf.core.model.vo.wave.SfWaveResourceVo;
import com.sf.schedule.service.IDynamicFormMetadataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Wave菜单控制器
 * 提供流程相关的API接口
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@RestController
@RequestMapping("/wave-menu")
@SatPermission(apiDesc = "Wave菜单控制器")
@RequiredArgsConstructor
public class WaveMenuController {
    @Autowired
    private IDynamicFormMetadataService dynamicFormMetadataService;

    /**
     * 查询所有菜单资源（低代码菜单）
     * @return
     */
    @PostMapping("/findAllMenuResource")
    @SatPermission(apiDesc = "查询所有菜单资源", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<List<SfWaveResourceVo>> findAllMenuResource(){
        return CommonResponse.success(dynamicFormMetadataService.findAllMenuResource());
    }

    /**
     * 查询所有菜单资源发起权限(发起权限就是菜单权限)
     * @return
     */
    @PostMapping("/findAllMenuResourceInitPerm")
    @SatPermission(apiDesc = "查询所有菜单资源发起权限", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<List<SfWaveResourceInitiatorPermissionVo>> findAllMenuResourceInitPerm(){
        return CommonResponse.success(dynamicFormMetadataService.findAllMenuResourceInitPerm());
    }
}
