package com.wfms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.wfms.dto.estimateWorkDurationWeight.BatchDeleteEstimateWorkDurationWeightDTO;
import com.wfms.dto.estimateWorkDurationWeight.QueryEstimateWorkDurationWeightDTO;
import com.wfms.dto.estimateWorkDurationWeight.RemoveEstimateWorkDurationWeightDTO;
import com.wfms.dto.estimateWorkDurationWeight.SaveEstimateWorkDurationWeightDTO;
import com.wfms.service.IBEstimateWorkDurationWeightService;
import com.wfms.vo.estimateWorkDurationWeight.EstimateWorkDurationWeightVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/estimateWorkDurationWeight")
@Api(tags = "预计工时加权配置相关接口")
@SatPermission(apiDesc = "预计工时加权配置相关接口")
public class EstimateWorkDurationWeightController {

    @Autowired
    private IBEstimateWorkDurationWeightService estimateWorkDurationWeightService;

    /**
     * 分页查询预计工时加权配置列表
     */
    @PostMapping("/getListPage")
    @ApiOperation(value = "获取预计工时加权配置列表")
    @SatPermission(apiDesc = "获取预计工时加权配置列表")
    public CommonResponse<Page<EstimateWorkDurationWeightVo>> getListPage(@RequestBody QueryEstimateWorkDurationWeightDTO query) {
        return CommonResponse.success(estimateWorkDurationWeightService.getListPage(query));
    }

    /**
     * 新增/修改预计工时加权配置（id 为空时新增，不为空时修改）
     */
    @PostMapping("/saveOrUpdate")
    @ApiOperation(value = "新增/修改预计工时加权配置")
    @SatPermission(apiDesc = "新增/修改预计工时加权配置")
    public CommonResponse<EstimateWorkDurationWeightVo> saveOrUpdate(@Valid @RequestBody SaveEstimateWorkDurationWeightDTO dto) {
        dto.setLoginId(SpaceFusionStpUtil.getLoginId());
        return CommonResponse.success(estimateWorkDurationWeightService.saveOrUpdateWeight(dto));
    }

    /**
     * 删除预计工时加权配置（逻辑删除）
     */
    @PostMapping("/remove")
    @ApiOperation(value = "删除预计工时加权配置")
    @SatPermission(apiDesc = "删除预计工时加权配置")
    public CommonResponse<?> remove(@Valid @RequestBody RemoveEstimateWorkDurationWeightDTO dto) {
        estimateWorkDurationWeightService.removeWeight(dto.getId());
        return CommonResponse.success();
    }

    /**
     * 批量删除预计工时加权配置（逻辑删除）
     */
    @PostMapping("/batchRemove")
    @ApiOperation(value = "批量删除预计工时加权配置")
    @SatPermission(apiDesc = "批量删除预计工时加权配置")
    public CommonResponse<?> batchRemove(@Valid @RequestBody BatchDeleteEstimateWorkDurationWeightDTO dto) {
        estimateWorkDurationWeightService.batchRemoveWeight(dto);
        return CommonResponse.success();
    }
}
