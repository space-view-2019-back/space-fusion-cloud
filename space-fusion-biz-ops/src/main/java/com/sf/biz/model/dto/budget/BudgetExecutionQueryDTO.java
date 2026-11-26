package com.sf.biz.model.dto.budget;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 预算执行跟踪列表查询参数
 *
 * @author Wh
 * @since 2026-11-24
 */
@Schema(description = "预算执行跟踪列表查询参数")
@Data
@NoArgsConstructor
public class BudgetExecutionQueryDTO {

    @Schema(description = "项目类型：1-预研项目（开拓），2-型号项目（立项）；不传查全部")
    private Integer projectType;

}
