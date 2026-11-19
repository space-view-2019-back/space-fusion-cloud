package com.sf.biz.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.budget.BudgetImportBatchQueryDTO;
import com.sf.biz.model.vo.budget.BudgetImportBatchVO;
import com.sf.biz.model.vo.budget.BudgetImportPreviewVO;
import com.sf.biz.model.vo.budget.BudgetImportResultVO;
import com.sf.biz.service.IBBudgetImportService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 项目预算导入
 * <p>
 * 导入模板即「项目预算完成分析表.xlsx」：只导「预研项目（开拓）」「型号项目（立项）」两块，
 * 只导本年；项目、科目按模板匹配，未匹配项目会提示“需先新建项目”。
 * </p>
 *
 * @author Wh
 * @since 2026-11-18
 */
@Tag(name = "budgetImportController", description = "项目预算导入（项目预算完成分析表）")
@Slf4j
@RestController
@RequestMapping("/budget-import")
@SatPermission(apiDesc = "项目预算导入")
@RequiredArgsConstructor
public class BudgetImportController {

    private final IBBudgetImportService budgetImportService;

    /**
     * 导入预览（不落库）
     */
    @Operation(summary = "导入预览", description = "解析 Excel 并返回匹配结果、未匹配项目/科目、差异行数；不写库")
    @PostMapping("/preview")
    @SatPermission(apiDesc = "导入预览")
    public CommonResponse<BudgetImportPreviewVO> preview(
            @Parameter(description = "项目预算完成分析表", required = true) @RequestParam("file") MultipartFile file,
            @Parameter(description = "预算年度，不传取表内年度") @RequestParam(value = "budgetYear", required = false) Integer budgetYear,
            @Parameter(description = "导入模式：1-整单覆盖，2-仅覆盖出现科目") @RequestParam(value = "importMode", required = false) Integer importMode) {
        return CommonResponse.success(budgetImportService.preview(file, budgetYear, importMode));
    }

    /**
     * 执行导入
     */
    @Operation(summary = "执行导入", description = "同一年度重复导入会覆盖并生成新版本；未匹配项目跳过并在结果中返回")
    @PostMapping("/import")
    @SatPermission(apiDesc = "执行导入")
    public CommonResponse<BudgetImportResultVO> imports(
            @Parameter(description = "项目预算完成分析表", required = true) @RequestParam("file") MultipartFile file,
            @Parameter(description = "预算年度，不传取表内年度") @RequestParam(value = "budgetYear", required = false) Integer budgetYear,
            @Parameter(description = "导入模式：1-整单覆盖，2-仅覆盖出现科目") @RequestParam(value = "importMode", required = false) Integer importMode) {
        return CommonResponse.success(budgetImportService.imports(file, budgetYear, importMode));
    }

    /**
     * 导入批次（导入历史/版本）
     */
    @Operation(summary = "导入批次", description = "按年度查询导入历史，versionNo 为同年度版本号")
    @PostMapping("/batches")
    @SatPermission(apiDesc = "导入批次")
    public CommonResponse<Page<BudgetImportBatchVO>> batches(@RequestBody BudgetImportBatchQueryDTO dto) {
        return CommonResponse.success(budgetImportService.batches(dto));
    }

}
