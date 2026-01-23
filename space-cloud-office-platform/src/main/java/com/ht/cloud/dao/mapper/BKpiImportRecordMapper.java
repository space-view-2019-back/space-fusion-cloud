package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.kpi.QueryKpiImportRecordDTO;
import com.ht.cloud.model.entity.BKpiImportRecord;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.vo.kpi.KpiImportRecordPageVo;

/**
 * <p>
 * 人事导入kpi数据 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2026-01-22
 */
public interface BKpiImportRecordMapper extends BaseMapper<BKpiImportRecord> {

    /**
     * 分页查询KPI导入记录
     *
     * @param queryDto 查询条件
     * @return 分页结果
     */
    Page<KpiImportRecordPageVo> listPage(QueryKpiImportRecordDTO queryDto);
}
