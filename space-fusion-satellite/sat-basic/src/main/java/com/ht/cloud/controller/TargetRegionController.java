package com.ht.cloud.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.region.SaveTargetRegionDTO;
import com.ht.cloud.model.entity.BTargetRegion;
import com.ht.cloud.service.IBTargetRegionService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/**
 * 目标区域规划
 */
@Slf4j
@Tag(name = "targetRegionController", description = "目标区域规划相关的接口，包括目标区域的查询、保存等功能")
@RestController
@RequestMapping("targetRegion")
@SatPermission(satellite = true, apiDesc = "目标区域规划）")
public class TargetRegionController {

    @Autowired
    private IBTargetRegionService targetRegionService;

    /**
     * 列表查询
     */
    @Operation(summary = "目标区域列表查询", description = "查询当前用户创建的目标区域列表")
    @SatPermission(satellite = true, apiDesc = "列表查询")
    @GetMapping("/list")
    public CommonResponse<?> list() {
        return CommonResponse.success(targetRegionService.lambdaQuery().eq(BTargetRegion::getCreateUserId, StpUtil.getLoginIdAsLong())
                .orderByAsc(BTargetRegion::getName).list());
    }

    /**
     * 删除
     */
    @Operation(summary = "删除目标区域", description = "根据ID删除目标区域")
    @SatPermission(satellite = true, apiDesc = "删除目标区域")
    @PostMapping("/remove")
    public CommonResponse<?> remove(@RequestParam Long dataId) {
        targetRegionService.lambdaUpdate().eq(BTargetRegion::getId, dataId).remove();
        return CommonResponse.success();
    }

    /**
     * 保存或修改
     */
    @Operation(summary = "保存或修改目标区域", description = "新增或更新目标区域规划信息")
    @SatPermission(satellite = true, apiDesc = "保存或修改目标区域")
    @PostMapping("/save")
    public CommonResponse<?> save(@RequestBody SaveTargetRegionDTO regionDTO) {
        Long loginId = StpUtil.getLoginIdAsLong();
        BTargetRegion targetRegion = regionDTO.transEty();
        if (ObjectUtil.isNotNull(regionDTO.getId())) {
            BTargetRegion checkRegion = targetRegionService.getById(regionDTO.getId());
            if (ObjectUtil.isNull(checkRegion) || !loginId.equals(checkRegion.getCreateUserId())) {
                return CommonResponse.validateError("ID错误");
            }
        } else {
            targetRegion.setCreateTime(LocalDateTime.now());
            targetRegion.setCreateUserId(loginId);
        }
        targetRegionService.saveOrUpdate(targetRegion);
        return CommonResponse.success(targetRegion.getId());
    }

}