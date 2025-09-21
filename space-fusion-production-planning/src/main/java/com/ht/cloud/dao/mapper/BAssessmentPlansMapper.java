package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.plan.CalcDelayApplyInfo;
import com.ht.cloud.model.dto.plan.QueryPlanDTO;
import com.ht.cloud.model.entity.BAssessmentPlans;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BModel;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * <p>
 * 统一考核计划主表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-07-14
 */
public interface BAssessmentPlansMapper extends BaseMapper<BAssessmentPlans> {

    void updateDelayStatus(@Param("dataList") List<BAssessmentPlans> assessmentPlansList);

    Page<BAssessmentPlans> listPage(QueryPlanDTO dataInfo);

    void setOverdueData(@Param("now")  LocalDate now,@Param("calcDate")  LocalDate calcDate);
}
