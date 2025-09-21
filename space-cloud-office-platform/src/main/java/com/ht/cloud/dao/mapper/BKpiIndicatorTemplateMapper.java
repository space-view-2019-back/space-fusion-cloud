package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.exam.QueryExamTaskDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiIndicatorTemplateDTO;
import com.ht.cloud.model.entity.BKpiIndicatorTemplate;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.vo.exam.ExamTaskPageVo;
import com.ht.cloud.model.vo.kpi.KpiIndicatorTemplatePageVo;

/**
 * <p>
 * 指标模板表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
public interface BKpiIndicatorTemplateMapper extends BaseMapper<BKpiIndicatorTemplate> {
    Page<KpiIndicatorTemplatePageVo> listPage(QueryKpiIndicatorTemplateDTO queryDto);
}
