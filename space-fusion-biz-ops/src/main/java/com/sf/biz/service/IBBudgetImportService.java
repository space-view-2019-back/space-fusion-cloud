package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.budget.BudgetImportBatchQueryDTO;
import com.sf.biz.model.vo.budget.BudgetImportBatchVO;
import com.sf.biz.model.vo.budget.BudgetImportPreviewVO;
import com.sf.biz.model.vo.budget.BudgetImportResultVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * <p>
 * 项目预算导入 服务类
 * </p>
 * <p>输入为「项目预算完成分析表.xlsx」：只导预研项目（开拓）/型号项目（立项）两块，只导本年。</p>
 *
 * @author Wh
 * @since 2026-11-18
 */
public interface IBBudgetImportService {

    /**
     * 导入预览（dry-run，不落库）
     *
     * @param file       分析表文件
     * @param budgetYear 年度，为空时取表内年度
     * @param importMode 导入模式：1-整单覆盖，2-仅覆盖出现科目
     * @return 预览结果
     */
    BudgetImportPreviewVO preview(MultipartFile file, Integer budgetYear, Integer importMode);

    /**
     * 执行导入
     *
     * @param file       分析表文件
     * @param budgetYear 年度，为空时取表内年度
     * @param importMode 导入模式：1-整单覆盖，2-仅覆盖出现科目
     * @return 导入结果
     */
    BudgetImportResultVO imports(MultipartFile file, Integer budgetYear, Integer importMode);

    /**
     * 导入批次（导入历史/版本）
     *
     * @param dto 查询条件
     * @return 分页结果
     */
    Page<BudgetImportBatchVO> batches(BudgetImportBatchQueryDTO dto);

}
