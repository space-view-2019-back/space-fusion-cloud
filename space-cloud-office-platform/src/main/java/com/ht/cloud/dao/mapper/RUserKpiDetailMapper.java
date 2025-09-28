package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.kpi.QueryKpiExaminePlanDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiDetailDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiDetailReviewDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiDetailReviewToRemindDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiDetailUserConfirmDTO;
import com.ht.cloud.model.entity.RUserKpiDetail;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.vo.kpi.KpiExaminePlanPageVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiDetailPageReviewVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiDetailPageUserConfirmVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiDetailPageVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiDetailReviewToRemindVo;

import java.util.List;

/**
 * <p>
 * 用户绩效考核详情 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
public interface RUserKpiDetailMapper extends BaseMapper<RUserKpiDetail> {
    Page<KpiUserKpiDetailPageVo> listPage(QueryKpiUserKpiDetailDTO dto);

    Page<KpiUserKpiDetailPageReviewVo> listPageReview(QueryKpiUserKpiDetailReviewDTO dto);

    Page<KpiUserKpiDetailPageUserConfirmVo> listPageUserConfirm(QueryKpiUserKpiDetailUserConfirmDTO dto);

    List<KpiUserKpiDetailReviewToRemindVo> listReviewToRemind(QueryKpiUserKpiDetailReviewToRemindDTO dto);
}
