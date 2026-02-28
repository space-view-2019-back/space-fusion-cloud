package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.KpiSendKpiNotifyCardTypeEnum;
import com.ht.cloud.model.dto.kpi.KpiGradeScaleDTO;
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

import java.time.LocalDate;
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

    /**
     * 获取KPI评分标准
     *
     * @return 评分标准列表
     */
    List<KpiGradeScaleDTO> getKpiGradeScale();

    /**
     * 校验等级是否有效
     *
     * @param level 等级名称
     * @return 是否有效
     */
    boolean validateLevel(String level, List<KpiGradeScaleDTO> kpiGradeScaleList);


    /**
     * 发送KPI通知卡-更新计划时间
     *
     * @param userKpiDetailList KPI详情列表
     * @param planName          计划名称
     * @param commentStartDate  评论开始时间
     * @param commentEndDate    评论结束时间
     */
    void sendKpiNotifyCardUpdateDate(List<RUserKpiDetail> userKpiDetailList, String planName, LocalDate commentStartDate, LocalDate commentEndDate);
}
