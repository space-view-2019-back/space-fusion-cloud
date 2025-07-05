package com.ht.cloud.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.KpiExaminePlanStatusEnum;
import com.ht.cloud.enums.KpiUserKpiDetailStatusEnum;
import com.ht.cloud.model.dto.kpi.QueryKpiExaminePlanDTO;
import com.ht.cloud.model.entity.BKpiExaminePlan;
import com.ht.cloud.dao.mapper.BKpiExaminePlanMapper;
import com.ht.cloud.model.entity.BKpiExamineProcess;
import com.ht.cloud.model.entity.BKpiExamineRange;
import com.ht.cloud.model.entity.BUserKpi;
import com.ht.cloud.model.entity.RKpiIndicatorTemplatesWeightSnapshot;
import com.ht.cloud.model.entity.RUserKpiDetail;
import com.ht.cloud.model.entity.RUserKpiDetailIndicatorComment;
import com.ht.cloud.model.vo.kpi.KpiExaminePlanPageProcessVo;
import com.ht.cloud.model.vo.kpi.KpiExaminePlanPageRangeVo;
import com.ht.cloud.model.vo.kpi.KpiExaminePlanPageVo;
import com.ht.cloud.service.IBKpiExaminePlanService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IBKpiExamineProcessService;
import com.ht.cloud.service.IBKpiExamineRangeService;
import com.ht.cloud.service.IBUserKpiService;
import com.ht.cloud.service.IRKpiIndicatorTemplatesWeightSnapshotService;
import com.ht.cloud.service.IRUserKpiDetailIndicatorCommentService;
import com.ht.cloud.service.IRUserKpiDetailService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * <p>
 * 考核计划表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
@Service
public class BKpiExaminePlanServiceImpl extends ServiceImpl<BKpiExaminePlanMapper, BKpiExaminePlan> implements IBKpiExaminePlanService {

    @Autowired
    private BKpiExaminePlanMapper kpiExaminePlanMapper;

    @Autowired
    private IBKpiExamineProcessService kpiExamineProcessService;

    @Autowired
    private IBKpiExamineRangeService kpiExamineRangeService;

    @Autowired
    private IBUserKpiService userKpiService;

    @Autowired
    private IRUserKpiDetailService userKpiDetailService;

    @Autowired
    private IRKpiIndicatorTemplatesWeightSnapshotService kpiIndicatorTemplatesWeightSnapshotService;

    @Autowired
    private IRUserKpiDetailIndicatorCommentService userKpiDetailIndicatorCommentService;

    @Override
    public Page<KpiExaminePlanPageVo> listPage(QueryKpiExaminePlanDTO dto) {
        Page<KpiExaminePlanPageVo> kpiExaminePlanPageVoPage = kpiExaminePlanMapper.listPage(dto);
        List<KpiExaminePlanPageVo> records = kpiExaminePlanPageVoPage.getRecords();
        if(CollectionUtil.isEmpty(records)){
            return kpiExaminePlanPageVoPage;
        }
        List<Long> planIdList = records.stream().map(KpiExaminePlanPageVo::getId).toList();

        List<BKpiExamineProcess> kpiExamineProcessList = kpiExamineProcessService.lambdaQuery().in(BKpiExamineProcess::getExamPlanId, planIdList).list();
        // 复制数据
        List<KpiExaminePlanPageProcessVo> processList = new ArrayList<>();
        for (BKpiExamineProcess kpiExamineProcess : kpiExamineProcessList) {
            KpiExaminePlanPageProcessVo kpiExaminePlanPageProcessVo = new KpiExaminePlanPageProcessVo();
            BeanUtil.copyProperties(kpiExamineProcess, kpiExaminePlanPageProcessVo);
            processList.add(kpiExaminePlanPageProcessVo);
        }
        // 转换成examPlanId->List Map
        Map<Long, List<KpiExaminePlanPageProcessVo>> processListMap = processList.stream().collect(Collectors.groupingBy(KpiExaminePlanPageProcessVo::getExamPlanId));

        List<BKpiExamineRange> kpiExamineRangeList = kpiExamineRangeService.lambdaQuery().in(BKpiExamineRange::getExamPlanId, planIdList).list();
        // 复制数据
        List<KpiExaminePlanPageRangeVo> rangeList = new ArrayList<>();
        for (BKpiExamineRange kpiExamineRange : kpiExamineRangeList) {
            KpiExaminePlanPageRangeVo kpiExaminePlanPageRangeVo = new KpiExaminePlanPageRangeVo();
            BeanUtil.copyProperties(kpiExamineRange, kpiExaminePlanPageRangeVo);
            rangeList.add(kpiExaminePlanPageRangeVo);
        }
        // 转换成examPlanId->List Map
        Map<Long, List<KpiExaminePlanPageRangeVo>> rangeListMap = rangeList.stream().collect(Collectors.groupingBy(KpiExaminePlanPageRangeVo::getExamPlanId));

        // records赋值
        records.forEach(examQuestionBankPageVo -> {
            examQuestionBankPageVo.setProcessList(processListMap.get(examQuestionBankPageVo.getId()));
            examQuestionBankPageVo.setRangeList(rangeListMap.get(examQuestionBankPageVo.getId()));
        });

        return kpiExaminePlanPageVoPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> revoke(Long id) {
        //查询是否存在
        BKpiExaminePlan kpiExaminePlanOld = this.lambdaQuery().eq(BKpiExaminePlan::getId, id).one();
        if (Objects.isNull(kpiExaminePlanOld)) {
            throw new InvalidParamException("计划不存在");
        }
        // 已归档不能撤回
        if (KpiExaminePlanStatusEnum.ARCHIVE.equals(kpiExaminePlanOld.getPushStatus())) {
            throw new InvalidParamException("计划已归档，无法撤回！");
        }
        // 校验状态
        if (!KpiExaminePlanStatusEnum.PUBLISHED.equals(kpiExaminePlanOld.getPushStatus())) {
            throw new InvalidParamException("计划未发布");
        }
        LocalDate nowDate = LocalDate.now();
        // 超过评估结束时间不能撤回
        if (kpiExaminePlanOld.getCommentEndDate().isBefore(nowDate)) {
            throw new InvalidParamException("计划已结束，无法撤回！");
        }
        // 查出所有b_user_kpi
        List<BUserKpi> userKpiList = userKpiService.lambdaQuery().eq(BUserKpi::getKpiPlanId, id).list();
        // 获取所有id
        List<Long> userKpiIdList = userKpiList.stream().map(BUserKpi::getId).toList();

        // 删除b_user_kpi
        boolean removeUserKpi = userKpiService.removeByIds(userKpiIdList);
        if (!removeUserKpi) {
            throw new InvalidParamException("计划撤回失败1！");
        }
        // 删除b_user_kpi_detail
        boolean removeDetail = userKpiDetailService.lambdaUpdate().in(RUserKpiDetail::getUserKpiId, userKpiIdList).remove();
        if (!removeDetail) {
            throw new InvalidParamException("计划撤回失败2！");
        }
        // 删除r_user_kpi_detail_indicator_comment
        userKpiDetailIndicatorCommentService.lambdaUpdate().in(RUserKpiDetailIndicatorComment::getUserKpiDetailId, userKpiIdList).remove();

        // 删除r_kpi_indicator_templates_weight_snapshot
//        kpiIndicatorTemplatesWeightSnapshotService.lambdaUpdate().in(RKpiIndicatorTemplatesWeightSnapshot::getBusUserKpiId, userKpiIdList).remove();

        boolean update = this.lambdaUpdate().eq(BKpiExaminePlan::getId, id)
                .eq(BKpiExaminePlan::getPushStatus, KpiExaminePlanStatusEnum.PUBLISHED)
                .set(BKpiExaminePlan::getPushStatus, KpiExaminePlanStatusEnum.WITHDRAWN).update();
        if (!update) {
            throw new InvalidParamException("计划撤回失败！");
        }
        return CommonResponse.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> archive(Long id) {
        BKpiExaminePlan kpiExaminePlan = this.lambdaQuery().eq(BKpiExaminePlan::getId, id).one();
        if(Objects.isNull(kpiExaminePlan)){
            throw new InvalidParamException("计划不存在");
        }
        // 已归档不能归档
        if(KpiExaminePlanStatusEnum.ARCHIVE.equals(kpiExaminePlan.getPushStatus())){
            throw new InvalidParamException("计划已归档，无法归档！");
        }
        // 未发布不能归档
        if(!KpiExaminePlanStatusEnum.PUBLISHED.equals(kpiExaminePlan.getPushStatus())){
            throw new InvalidParamException("计划未发布");
        }
        // 查询所有userKpi
        List<BUserKpi> userKpiList = userKpiService.lambdaQuery().eq(BUserKpi::getKpiPlanId, id).list();
        // 转换成id
        List<Long> userKpiIdList = userKpiList.stream().map(BUserKpi::getId).toList();
        // 查询所有明细
        List<RUserKpiDetail> userKpiDetailList = userKpiDetailService.lambdaQuery().in(RUserKpiDetail::getUserKpiId, userKpiIdList).list();
        // 校验是不是所有都提交了stream all
        boolean allEvaluated = userKpiDetailList.stream().allMatch(detail -> KpiUserKpiDetailStatusEnum.EVALUATED.equals(detail.getStatus()));
        if(!allEvaluated){
            throw new InvalidParamException("计划未完成，请等待所有人的计划完成！");
        }
        // 归档
        boolean update = this.lambdaUpdate().eq(BKpiExaminePlan::getId, id).eq(BKpiExaminePlan::getPushStatus, KpiExaminePlanStatusEnum.PUBLISHED)
                .set(BKpiExaminePlan::getPushStatus, KpiExaminePlanStatusEnum.ARCHIVE)
                .set(BKpiExaminePlan::getUpdatedAt, LocalDateTime.now())
                .update();
        if(!update){
            throw new InvalidParamException("计划归档失败！");
        }
        return CommonResponse.success();
    }
}
