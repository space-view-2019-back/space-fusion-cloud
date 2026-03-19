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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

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

    /**
     * Excel 导入预计工时加权配置
     * Excel 格式：第一列「专业工作」，第二列「类型」，后续每列为「型号第一层名称***型号第二层名称」，单元格值为权重
     */
    @PostMapping("/importExcel")
    @ApiOperation(value = "Excel 导入预计工时加权配置")
    @SatPermission(apiDesc = "Excel 导入预计工时加权配置")
    public CommonResponse<?> importExcel(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return CommonResponse.error("上传文件不能为空");
        }
        String result = estimateWorkDurationWeightService.importEstimateWorkDurationWeight(file);
        return CommonResponse.success(result);
    }
}
