package com.sf.biz.controller;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.ops.OpsProjectTableQueryDTO;
import com.sf.biz.model.dto.ops.OpsReceiptQueryDTO;
import com.sf.biz.model.vo.ops.OpsKpiVO;
import com.sf.biz.model.vo.ops.OpsProjectReceiptVO;
import com.sf.biz.model.vo.ops.OpsProjectTableVO;
import com.sf.biz.model.vo.ops.OpsReceiptSummaryVO;
import com.sf.biz.service.IOpsOverviewService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 经营管理总览（大屏）接口
 * <p>仅提供统计口径已确定、数据源齐备的指标；口径未定的指标不定义、不返回：
 * 待回款、剩余应收、风险预警项目、在建在运、开票-在建执行、正式转换率、
 * 客户排名、风险雷达、项目健康状态、项目状态（进行中）、财务金额、月度开票趋势。
 * 开票金额因发票开具申请单单位为「元」而合同/到款为「万元」，单位口径未统一，暂不返回。</p>
 *
 * @author Wh
 * @since 2026-11-23
 */
@Tag(name = "opsOverviewController", description = "经营管理总览（仅返回已定口径指标）")
@Slf4j
@RestController
@RequestMapping("/ops-overview")
@SatPermission(apiDesc = "经营管理总览")
@RequiredArgsConstructor
public class OpsOverviewController {

    private final IOpsOverviewService opsOverviewService;

    /**
     * 顶部 KPI
     */
    @Operation(summary = "顶部KPI", description = "项目数、合同总金额、已回款、未回款、回款率（金额单位：万元）")
    @PostMapping("/kpi")
    @SatPermission(apiDesc = "经营总览-顶部KPI")
    public CommonResponse<OpsKpiVO> kpi() {
        return CommonResponse.success(opsOverviewService.kpi());
    }

    /**
     * 项目总览明细分页
     */
    @Operation(summary = "项目总览明细", description = "分页返回项目明细：编号、类型、负责人、合同额、已回款、回款率、预算执行率（未建预算时标记）")
    @PostMapping("/project-table")
    @SatPermission(apiDesc = "经营总览-项目总览明细")
    public CommonResponse<Page<OpsProjectTableVO>> projectTable(
            @RequestBody @Valid OpsProjectTableQueryDTO queryDTO) {
        log.info("开始查询经营总览项目明细，查询条件: {}", queryDTO);
        return CommonResponse.success(opsOverviewService.projectTable(queryDTO));
    }

    /**
     * 回款统计汇总
     * <p>合同总金额、年度计划回款、已回款、到期应收款（金额单位：万元）。
     * 汇总口径为命中筛选条件的项目集合合计，与「回款统计项目明细」数字一致。</p>
     */
    @Operation(summary = "回款统计汇总",
            description = "合同总金额、年度计划回款、已回款、到期应收款（金额单位：万元）；"
                    + "口径：合同总金额=收款合同标的含税金额合计；年度计划回款=计划时间落在本年度内的合同节点金额合计；"
                    + "已回款=节点收款单已确认金额合计；到期应收款=计划时间已到且节点未结清的合同节点金额合计")
    @PostMapping("/receipt/summary")
    @SatPermission(apiDesc = "经营总览-回款统计汇总")
    public CommonResponse<OpsReceiptSummaryVO> receiptSummary(
            @RequestBody(required = false) @Valid OpsReceiptQueryDTO queryDTO) {
        log.info("查询回款统计汇总，查询条件: {}", queryDTO);
        return CommonResponse.success(opsOverviewService.receiptSummary(
                ObjectUtil.defaultIfNull(queryDTO, new OpsReceiptQueryDTO())));
    }

    /**
     * 回款统计项目明细分页
     */
    @Operation(summary = "回款统计项目明细",
            description = "分页返回项目明细：编号、类型、负责人、合同总金额、年度计划回款、已回款、到期应收款（金额单位：万元）")
    @PostMapping("/receipt/project-list")
    @SatPermission(apiDesc = "经营总览-回款统计项目明细")
    public CommonResponse<Page<OpsProjectReceiptVO>> receiptProjectList(
            @RequestBody @Valid OpsReceiptQueryDTO queryDTO) {
        log.info("查询回款统计项目明细，查询条件: {}", queryDTO);
        return CommonResponse.success(opsOverviewService.receiptProjectList(queryDTO));
    }

}
