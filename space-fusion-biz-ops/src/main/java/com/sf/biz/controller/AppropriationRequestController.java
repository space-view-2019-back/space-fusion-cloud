package com.sf.biz.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.contract.AppropriationRequestPageQueryDTO;
import com.sf.biz.model.dto.contract.AppropriationRequestSaveDTO;
import com.sf.biz.model.vo.contract.AppropriationRequestVO;
import com.sf.biz.service.IAppropriationRequestService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 合同经费拨款请示接口（付款节点）
 */
@Tag(name = "appropriationRequestController", description = "合同经费拨款请示接口，包括新增/修改、详情、分页查询、删除")
@Slf4j
@RestController
@RequestMapping("/appropriationRequest")
@SatPermission(apiDesc = "合同经费拨款请示接口")
@RequiredArgsConstructor
@Validated
public class AppropriationRequestController {

    @Autowired
    private IAppropriationRequestService appropriationRequestService;

    /**
     * 新增/修改合同经费拨款请示
     *
     * @param saveDTO 拨款请示保存DTO
     * @return 拨款请示ID
     */
    @SatPermission(apiDesc = "保存合同经费拨款请示")
    @Operation(summary = "保存合同经费拨款请示", description = "新增或修改合同经费拨款请示，返回ID；合同必须为项目付款合同")
    @PostMapping("/save")
    public CommonResponse<Long> save(@Valid @RequestBody AppropriationRequestSaveDTO saveDTO) {
        log.info("保存合同经费拨款请示，ID：{}，合同ID：{}", saveDTO.getId(), saveDTO.getContractId());
        return appropriationRequestService.saveAppropriationRequest(saveDTO, SpaceFusionStpUtil.getLoginId());
    }

    /**
     * 合同经费拨款请示详情
     *
     * @param id 拨款请示ID
     * @return 详情
     */
    @SatPermission(apiDesc = "合同经费拨款请示详情")
    @Operation(summary = "合同经费拨款请示详情", description = "根据ID查询合同经费拨款请示详情")
    @PostMapping("/detail")
    public CommonResponse<AppropriationRequestVO> detail(@RequestParam Long id) {
        log.info("查询合同经费拨款请示详情，ID：{}", id);
        return CommonResponse.success(appropriationRequestService.getAppropriationRequestDetail(id));
    }

    /**
     * 分页查询合同经费拨款请示
     *
     * @param pageQueryDTO 分页查询DTO
     * @return 分页结果
     */
    @SatPermission(apiDesc = "分页查询合同经费拨款请示")
    @Operation(summary = "分页查询合同经费拨款请示", description = "按项目、合同、节点、发票类型等条件分页查询")
    @PostMapping("/page")
    public CommonResponse<Page<AppropriationRequestVO>> page(@Valid @RequestBody AppropriationRequestPageQueryDTO pageQueryDTO) {
        return CommonResponse.success(appropriationRequestService.listPage(pageQueryDTO));
    }

    /**
     * 删除合同经费拨款请示
     *
     * @param id 拨款请示ID
     * @return 是否删除成功
     */
    @SatPermission(apiDesc = "删除合同经费拨款请示")
    @Operation(summary = "删除合同经费拨款请示", description = "根据ID逻辑删除合同经费拨款请示")
    @PostMapping("/delete")
    public CommonResponse<Boolean> delete(@RequestParam Long id) {
        log.info("删除合同经费拨款请示，ID：{}", id);
        appropriationRequestService.deleteAppropriationRequest(id);
        return CommonResponse.success();
    }
}
