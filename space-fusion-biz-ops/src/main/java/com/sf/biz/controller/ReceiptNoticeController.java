package com.sf.biz.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.contract.ReceiptNoticePageQueryDTO;
import com.sf.biz.model.dto.contract.ReceiptNoticeSaveDTO;
import com.sf.biz.model.vo.contract.ReceiptNoticeVO;
import com.sf.biz.service.IBReceiptNoticeService;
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
 * 到款通知单接口（收款节点）
 */
@Tag(name = "receiptNoticeController", description = "到款通知单接口，包括新增/修改、详情、分页查询、删除")
@Slf4j
@RestController
@RequestMapping("/receiptNotice")
@SatPermission(apiDesc = "到款通知单接口")
@RequiredArgsConstructor
@Validated
public class ReceiptNoticeController {

    @Autowired
    private IBReceiptNoticeService receiptNoticeService;

    /**
     * 新增/修改到款通知单
     *
     * @param saveDTO 到款通知单保存DTO
     * @return 到款通知单ID
     */
    @SatPermission(apiDesc = "保存到款通知单")
    @Operation(summary = "保存到款通知单",
            description = "新增或修改到款通知单，返回到款通知单ID；合同必须为项目收款合同；"
                    + "市场部登记即视为已确认，保存成功后确认金额足额节点含税金额时对应合同节点置为完成状态（已结清），未足额则保持待收款等中间态，"
                    + "并回写节点累计已收款金额、实际完成时间与确认人")
    @PostMapping("/save")
    public CommonResponse<Long> save(@Valid @RequestBody ReceiptNoticeSaveDTO saveDTO) {
        log.info("保存到款通知单，ID：{}，合同ID：{}", saveDTO.getId(), saveDTO.getContractId());
        return receiptNoticeService.saveReceiptNotice(saveDTO, SpaceFusionStpUtil.getLoginId());
    }

    /**
     * 到款通知单详情
     *
     * @param id 到款通知单ID
     * @return 详情
     */
    @SatPermission(apiDesc = "到款通知单详情")
    @Operation(summary = "到款通知单详情", description = "根据ID查询到款通知单详情")
    @PostMapping("/detail")
    public CommonResponse<ReceiptNoticeVO> detail(@RequestParam Long id) {
        log.info("查询到款通知单详情，ID：{}", id);
        return CommonResponse.success(receiptNoticeService.getReceiptNoticeDetail(id));
    }

    /**
     * 分页查询到款通知单
     *
     * @param pageQueryDTO 分页查询DTO
     * @return 分页结果
     */
    @SatPermission(apiDesc = "分页查询到款通知单")
    @Operation(summary = "分页查询到款通知单", description = "按项目、合同、节点、付款单位、到款日期等条件分页查询")
    @PostMapping("/page")
    public CommonResponse<Page<ReceiptNoticeVO>> page(@Valid @RequestBody ReceiptNoticePageQueryDTO pageQueryDTO) {
        return CommonResponse.success(receiptNoticeService.listPage(pageQueryDTO));
    }

    /**
     * 删除到款通知单
     *
     * @param id 到款通知单ID
     * @return 是否删除成功
     */
    @SatPermission(apiDesc = "删除到款通知单")
    @Operation(summary = "删除到款通知单", description = "根据ID逻辑删除到款通知单")
    @PostMapping("/delete")
    public CommonResponse<Boolean> delete(@RequestParam Long id) {
        log.info("删除到款通知单，ID：{}", id);
        receiptNoticeService.deleteReceiptNotice(id);
        return CommonResponse.success();
    }
}
