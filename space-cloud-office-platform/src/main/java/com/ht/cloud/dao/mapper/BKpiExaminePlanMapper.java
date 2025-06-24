package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.exam.QueryExamTaskDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiExaminePlanDTO;
import com.ht.cloud.model.entity.BKpiExaminePlan;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.vo.exam.ExamTaskPageVo;
import com.ht.cloud.model.vo.kpi.KpiExaminePlanPageVo;

/**
 * <p>
 * 考核计划表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
public interface BKpiExaminePlanMapper extends BaseMapper<BKpiExaminePlan> {
    Page<KpiExaminePlanPageVo> listPage(QueryKpiExaminePlanDTO dto);
}
