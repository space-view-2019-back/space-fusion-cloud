package com.sf.biz.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.invoice.InvoiceApplicationPageQueryDTO;
import com.sf.biz.model.dto.invoice.InvoiceApplicationSaveDTO;
import com.sf.biz.model.vo.invoice.InvoiceApplicationVO;
import com.sf.biz.service.IInvoiceApplicationService;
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
 * 发票开具申请单接口（收款节点）
 */
@Tag(name = "invoiceApplicationController", description = "发票开具申请单接口，包括新增/修改、详情、分页查询、删除")
@Slf4j
@RestController
@RequestMapping("/invoiceApplication")
@SatPermission(apiDesc = "发票开具申请单接口")
@RequiredArgsConstructor
@Validated
public class InvoiceApplicationController {

    @Autowired
    private IInvoiceApplicationService invoiceApplicationService;

    /**
     * 新增/修改发票开具申请单
     *
     * @param saveDTO 申请单保存DTO
     * @return 申请单ID
     */
    @SatPermission(apiDesc = "保存发票开具申请单")
    @Operation(summary = "保存发票开具申请单", description = "新增或修改发票开具申请单，返回ID；合同必须为项目收款合同")
    @PostMapping("/save")
    public CommonResponse<Long> save(@Valid @RequestBody InvoiceApplicationSaveDTO saveDTO) {
        log.info("保存发票开具申请单，ID：{}，合同ID：{}", saveDTO.getId(), saveDTO.getContractId());
        return invoiceApplicationService.saveInvoiceApplication(saveDTO, SpaceFusionStpUtil.getLoginId());
    }

    /**
     * 发票开具申请单详情
     *
     * @param id 申请单ID
     * @return 详情
     */
    @SatPermission(apiDesc = "发票开具申请单详情")
    @Operation(summary = "发票开具申请单详情", description = "根据ID查询发票开具申请单详情")
    @PostMapping("/detail")
    public CommonResponse<InvoiceApplicationVO> detail(@RequestParam Long id) {
        log.info("查询发票开具申请单详情，ID：{}", id);
        return CommonResponse.success(invoiceApplicationService.getInvoiceApplicationDetail(id));
    }

    /**
     * 分页查询发票开具申请单
     *
     * @param pageQueryDTO 分页查询DTO
     * @return 分页结果
     */
    @SatPermission(apiDesc = "分页查询发票开具申请单")
    @Operation(summary = "分页查询发票开具申请单", description = "按项目、合同、收款节点、发票种类等条件分页查询")
    @PostMapping("/page")
    public CommonResponse<Page<InvoiceApplicationVO>> page(@Valid @RequestBody InvoiceApplicationPageQueryDTO pageQueryDTO) {
        return CommonResponse.success(invoiceApplicationService.listPage(pageQueryDTO));
    }

    /**
     * 删除发票开具申请单
     *
     * @param id 申请单ID
     * @return 是否删除成功
     */
    @SatPermission(apiDesc = "删除发票开具申请单")
    @Operation(summary = "删除发票开具申请单", description = "根据ID逻辑删除发票开具申请单")
    @PostMapping("/delete")
    public CommonResponse<Boolean> delete(@RequestParam Long id) {
        log.info("删除发票开具申请单，ID：{}", id);
        invoiceApplicationService.deleteInvoiceApplication(id);
        return CommonResponse.success();
    }
}
