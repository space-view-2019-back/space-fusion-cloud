package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.KpiSendKpiNotifyCardTypeEnum;
import com.ht.cloud.model.dto.kpi.QueryKpiUserDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiAllReportDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserProcessProgressDTO;
import com.ht.cloud.model.entity.BKpiExaminePlan;
import com.ht.cloud.model.entity.BKpiExamineProcess;
import com.ht.cloud.model.entity.BKpiExamineRange;
import com.ht.cloud.model.entity.BUserKpi;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.RUserKpiDetail;
import com.ht.cloud.model.vo.kpi.KpiUserKpiAllReportPageVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiProcessProgressReportPageVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiReportPageVo;
import com.sf.core.model.vo.user.UserBasicInfoVo;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 用户绩效考核 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
public interface IBUserKpiService extends IService<BUserKpi> {
    void makeUserData(BKpiExaminePlan kpiExaminePlan, Map<Long, List<BKpiExamineRange>> kpiExamineRangeMap, Map<Long, List<BKpiExamineProcess>> kpiExamineProcessMap, Map<Long, List<UserBasicInfoVo>> deptUserMap, Map<Long, UserBasicInfoVo> userMap);

    boolean sendKpiNotifyCard(BKpiExaminePlan kpiExaminePlan, List<RUserKpiDetail> userKpiDetailList, Map<Long, UserBasicInfoVo> userMap, KpiSendKpiNotifyCardTypeEnum kpiSendKpiNotifyCardTypeEnum);

    /**
     * 单个计划统计
     * @param dto
     * @return
     */
    Page<KpiUserKpiReportPageVo> listPageReport(QueryKpiUserDTO dto);

    /**
     * 全计划统计
     * @param dto
     * @return
     */
    Page<KpiUserKpiAllReportPageVo> listPageAllReport(QueryKpiUserKpiAllReportDTO dto);

    /**
     * 单个计划进度统计
     * @param dto
     * @return
     */
    Page<KpiUserKpiProcessProgressReportPageVo> listPageProcessProgressReport(QueryKpiUserProcessProgressDTO dto);

    /**
     *
     * @param ownerIdList
     * @param needToReviewUserNum
     * @return
     */
    boolean sendKpiNotifyCardReview(List<Long> ownerIdList, Integer needToReviewUserNum);
}
