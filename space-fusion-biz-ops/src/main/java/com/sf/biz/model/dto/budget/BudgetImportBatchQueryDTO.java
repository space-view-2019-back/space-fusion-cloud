package com.sf.biz.model.dto.budget;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.entity.BBudgetImportBatch;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 预算导入批次查询参数
 *
 * @author Wh
 * @since 2026-11-18
 */
@Schema(description = "预算导入批次查询参数")
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class BudgetImportBatchQueryDTO extends Page<BBudgetImportBatch> {

    @Schema(description = "预算年度")
    private Integer budgetYear;

}
