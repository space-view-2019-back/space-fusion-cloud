package com.ht.cloud.model.dto.kpi;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.vo.kpi.KpiImportRecordPageVo;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 查询KPI导入记录DTO
 *
 * @author Wh
 * @since 2026-01-22
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class QueryKpiImportRecordDTO extends Page<KpiImportRecordPageVo> {

    /**
     * 考核名称（模糊查询）
     */
    private String planName;

    /**
     * 考核期
     */
    private String period;

    /**
     * 被考核人ID
     */
    private Long examUserId;

    /**
     * 等级
     */
    private String level;
}
