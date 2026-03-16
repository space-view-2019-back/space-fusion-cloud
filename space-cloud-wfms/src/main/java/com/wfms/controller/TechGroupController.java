package com.wfms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.wfms.dto.techGroup.QueryTechGroupDTO;
import com.wfms.dto.techGroup.SaveTechGroupDTO;
import com.wfms.dto.userTechGroup.BatchDeleteDTO;
import com.wfms.entity.BTechGroup;
import com.wfms.service.IBTechGroupService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/techGroup")
@Api(tags = "专业组管理接口")
@SatPermission(apiDesc = "专业组管理接口")
public class TechGroupController {

    @Autowired
    private IBTechGroupService techGroupService;

    /**
     * 分页查询专业组列表
     */
    @PostMapping("/getListPage")
    @ApiOperation(value = "分页查询专业组列表")
    @SatPermission(apiDesc = "分页查询专业组列表")
    public CommonResponse<Page<BTechGroup>> getListPage(@RequestBody QueryTechGroupDTO query) {
        return CommonResponse.success(techGroupService.getListPage(query));
    }

    /**
     * 获取所有专业组（下拉使用）
     */
    @PostMapping("/getAllList")
    @ApiOperation(value = "获取所有专业组")
    @SatPermission(apiDesc = "获取所有专业组")
    public CommonResponse<List<BTechGroup>> getAllList() {
        return CommonResponse.success(techGroupService.getAllList());
    }

    /**
     * 新增/修改专业组（id 为空时新增，不为空时修改）
     */
    @PostMapping("/saveOrUpdate")
    @ApiOperation(value = "新增/修改专业组")
    @SatPermission(apiDesc = "新增/修改专业组")
    public CommonResponse<BTechGroup> saveOrUpdate(@Valid @RequestBody SaveTechGroupDTO dto) {
        return CommonResponse.success(techGroupService.saveOrUpdateTechGroup(dto));
    }

    /**
     * 删除专业组（逻辑删除）
     */
    @PostMapping("/remove")
    @ApiOperation(value = "删除专业组")
    @SatPermission(apiDesc = "删除专业组")
    public CommonResponse<?> remove(@RequestParam Long id) {
        techGroupService.removeTechGroup(id);
        return CommonResponse.success();
    }

    /**
     * 批量删除专业组（逻辑删除）
     */
    @PostMapping("/batchRemove")
    @ApiOperation(value = "批量删除专业组")
    @SatPermission(apiDesc = "批量删除专业组")
    public CommonResponse<?> batchRemove(@Valid @RequestBody BatchDeleteDTO dto) {
        techGroupService.batchRemoveTechGroup(dto.getIds());
        return CommonResponse.success();
    }
}
