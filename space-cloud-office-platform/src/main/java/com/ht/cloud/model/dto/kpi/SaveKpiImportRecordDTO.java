package com.ht.cloud.model.dto.kpi;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 保存KPI导入记录DTO（新增/编辑）
 *
 * @author Wh
 * @since 2026-01-22
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaveKpiImportRecordDTO {

    /**
     * 主键id（编辑时传入）
     */
    private Long id;

    /**
     * 考核名称
     */
    @NotBlank(message = "考核名称不能为空")
    private String planName;

    /**
     * 考核期
     */
    private String period;

    /**
     * 被考核人ID
     */
    @NotNull(message = "被考核人不能为空")
    private Long examUserId;

    /**
     * 等级
     */
    @NotBlank(message = "等级不能为空")
    private String level;
}
