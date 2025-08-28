package com.ht.cloud.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.region.SaveTargetRegionDTO;
import com.ht.cloud.model.entity.BTargetRegion;
import com.ht.cloud.service.IBTargetRegionService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;


@Slf4j
@RestController
@RequestMapping("targetRegion")
@SatPermission(apiDesc = "目标区域规划）", satellite = false)
public class TargetRegionController {

    @Autowired
    private IBTargetRegionService targetRegionService;

    /**
     * 列表查询
     *
     * @return
     */
    @SatPermission(apiDesc = "列表查询", satellite = false)
    @GetMapping("/list")
    public CommonResponse<?> list() {
        return CommonResponse.success(targetRegionService.lambdaQuery().eq(BTargetRegion::getCreateUserId, StpUtil.getLoginIdAsLong())
                .orderByAsc(BTargetRegion::getName).list());
    }

    /**
     * 删除
     *
     * @param dataId 数据ID
     * @return
     */
    @SatPermission(apiDesc = "删除目标区域", satellite = false)
    @PostMapping("/remove")
    public CommonResponse<?> remove(@RequestParam Long dataId) {
        targetRegionService.lambdaUpdate().eq(BTargetRegion::getId, dataId).remove();
        return CommonResponse.success();
    }

    /**
     * 保存或修改
     *
     * @param regionDTO
     * @return
     */
    @SatPermission(apiDesc = "保存或修改目标区域", satellite = false)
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