package com.ht.cloud.model.vo.kpi;

import com.ht.cloud.model.entity.BKpiImportRecord;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * KPI导入记录分页VO
 *
 * @author Wh
 * @since 2026-01-22
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class KpiImportRecordPageVo extends BKpiImportRecord {
    // 可以添加关联查询字段，目前不需要额外属性
}
