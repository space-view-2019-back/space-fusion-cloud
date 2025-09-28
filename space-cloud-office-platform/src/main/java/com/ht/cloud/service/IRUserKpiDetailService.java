package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.kpi.KpiUserCommentDTO;
import com.ht.cloud.model.dto.kpi.KpiUserCommentParentDTO;
import com.ht.cloud.model.dto.kpi.KpiUserCommentReviewDTO;
import com.ht.cloud.model.dto.kpi.KpiUserCommentUserConfirmDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserDetailDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiDetailDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiDetailReviewDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiDetailUserConfirmDTO;
import com.ht.cloud.model.entity.RUserKpiDetail;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.vo.kpi.KpiCommentVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiDetailPageReviewVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiDetailPageUserConfirmVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiDetailPageVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiDetailReviewToRemindVo;
import com.sf.core.model.bo.CommonResponse;

import java.util.List;

/**
 * <p>
 * 用户绩效考核详情 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
public interface IRUserKpiDetailService extends IService<RUserKpiDetail> {

    Page<KpiUserKpiDetailPageVo> listPage(QueryKpiUserKpiDetailDTO queryDto);

    Page<KpiUserKpiDetailPageReviewVo> listPageReview(QueryKpiUserKpiDetailReviewDTO dto);

    Page<KpiUserKpiDetailPageUserConfirmVo> listPageUserConfirm(QueryKpiUserKpiDetailUserConfirmDTO dto);

    CommonResponse<KpiCommentVo> detail(QueryKpiUserDetailDTO dto);

    CommonResponse<?> submit(KpiUserCommentDTO kpiUserCommentDTO);

    CommonResponse<?> withdraw(Long id);

    CommonResponse<?> submitParent(KpiUserCommentParentDTO dto);

    void submitReview(KpiUserCommentReviewDTO dto);

    CommonResponse<?> userConfirm(KpiUserCommentUserConfirmDTO dto);

    List<KpiUserKpiDetailReviewToRemindVo> listReviewToRemind();
}
