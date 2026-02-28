package com.ht.cloud.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.KpiExaminePlanStatusEnum;
import com.ht.cloud.enums.KpiUserKpiDetailStatusEnum;
import com.ht.cloud.enums.KpiVersionTypeEnum;
import com.ht.cloud.enums.KpiWeightTypeEnum;
import com.ht.cloud.model.dto.kpi.KpiExamPlanEditDTO;
import com.ht.cloud.model.dto.kpi.KpiExamPlanRangeInfoDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiExaminePlanDTO;
import com.ht.cloud.model.entity.BKpiExaminePlan;
import com.ht.cloud.dao.mapper.BKpiExaminePlanMapper;
import com.ht.cloud.model.entity.BKpiExamineProcess;
import com.ht.cloud.model.entity.BKpiExamineRange;
import com.ht.cloud.model.entity.BKpiIndicator;
import com.ht.cloud.model.entity.BKpiIndicatorTemplate;
import com.ht.cloud.model.entity.BUserKpi;
import com.ht.cloud.model.entity.RKpiIndicatorTemplatesWeight;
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
import com.ht.cloud.service.IBKpiIndicatorService;
import com.ht.cloud.service.IBKpiIndicatorTemplateService;
import com.ht.cloud.service.IBUserKpiService;
import com.ht.cloud.service.IRKpiIndicatorTemplatesWeightService;
import com.ht.cloud.service.IRKpiIndicatorTemplatesWeightSnapshotService;
import com.ht.cloud.service.IRUserKpiDetailIndicatorCommentService;
import com.ht.cloud.service.IRUserKpiDetailService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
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
@Slf4j
@Service
public class BKpiExaminePlanServiceImpl extends ServiceImpl<BKpiExaminePlanMapper, BKpiExaminePlan> implements IBKpiExaminePlanService {

    @Autowired
    private BKpiExaminePlanMapper kpiExaminePlanMapper;

    @Autowired
    private IBKpiExamineProcessService kpiExamineProcessService;

    @Autowired
    private IBKpiExamineRangeService kpiExamineRangeService;

    @Autowired
    private IBKpiIndicatorTemplateService kpiIndicatorTemplateService;

    @Autowired
    private IRKpiIndicatorTemplatesWeightService kpiIndicatorTemplatesWeightService;

    @Autowired
    private IBKpiIndicatorService kpiIndicatorService;

    @Autowired
    private IBUserKpiService userKpiService;

    @Autowired
    private IRUserKpiDetailService userKpiDetailService;

    @Autowired
    private IRKpiIndicatorTemplatesWeightSnapshotService kpiIndicatorTemplatesWeightSnapshotService;

    @Autowired
    private IRUserKpiDetailIndicatorCommentService userKpiDetailIndicatorCommentService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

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
            List<KpiExaminePlanPageProcessVo> kpiExaminePlanPageProcessVos = processListMap.get(examQuestionBankPageVo.getId());
            // 如果不为空则按照sort从小到大排序
            if(CollectionUtil.isNotEmpty(kpiExaminePlanPageProcessVos)){
                kpiExaminePlanPageProcessVos.sort(Comparator.comparingInt(KpiExaminePlanPageProcessVo::getSort));
            }
            examQuestionBankPageVo.setProcessList(kpiExaminePlanPageProcessVos);
            examQuestionBankPageVo.setRangeList(rangeListMap.get(examQuestionBankPageVo.getId()));
        });

        return kpiExaminePlanPageVoPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> revoke(Long id) {
        //查询是否存在
        BKpiExaminePlan kpiExaminePlanOld = this.lambdaQuery().eq(BKpiExaminePlan::getId, id).eq(BKpiExaminePlan::getDelFlag, DeleteFlagEnum.NORMAL).one();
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
        List<Long> userKpiIdList = userKpiList.stream().map(BUserKpi::getId).collect(Collectors.toList());

        List<BKpiExamineRange> kpiExamineRangeList = kpiExamineRangeService.lambdaQuery().in(BKpiExamineRange::getExamPlanId, id).list();
        if(CollectionUtil.isEmpty(kpiExamineRangeList)){
            throw new InvalidParamException("无考核计划范围,处理发布失败！");
        }
        // 获取模板id List
        List<Long> templateIdList = kpiExamineRangeList.stream().map(BKpiExamineRange::getIndicatorTemplateId).toList();
        // 查询模板
        List<BKpiIndicatorTemplate> kpiIndicatorTemplateList = kpiIndicatorTemplateService.lambdaQuery().in(BKpiIndicatorTemplate::getId, templateIdList).list();
        // 获取weight
        List<RKpiIndicatorTemplatesWeight> kpiIndicatorTemplatesWeightList = kpiIndicatorTemplatesWeightService.lambdaQuery().in(RKpiIndicatorTemplatesWeight::getTemplateId, templateIdList).list();
        List<Long> weightIdList = kpiIndicatorTemplatesWeightList.stream().map(RKpiIndicatorTemplatesWeight::getId).toList();
        // 获取indicator
        List<RKpiIndicatorTemplatesWeight> kpiIndicatorTemplatesWeightListIndicator = kpiIndicatorTemplatesWeightList.stream().filter(kpiIndicatorTemplatesWeight -> KpiWeightTypeEnum.INDICATOR_DETAIL.equals(kpiIndicatorTemplatesWeight.getWeightType())).toList();
        List<Long> indicatorIdList = kpiIndicatorTemplatesWeightListIndicator.stream().map(RKpiIndicatorTemplatesWeight::getRefId).toList();
        List<BKpiIndicator> kpiIndicatorList = kpiIndicatorService.lambdaQuery().in(BKpiIndicator::getId, indicatorIdList).list();
        List<Long> indicatorIds = kpiIndicatorList.stream().map(BKpiIndicator::getId).toList();
        // 转换成idMap
        Map<Long, BKpiIndicatorTemplate> templateIdMap = kpiIndicatorTemplateList.stream().collect(Collectors.toMap(BKpiIndicatorTemplate::getId, kpiIndicatorTemplate -> kpiIndicatorTemplate));
        // 处理kpiExamineRangeList
        kpiExamineRangeList.forEach(kpiExamineRange -> {
            BKpiIndicatorTemplate bKpiIndicatorTemplate = templateIdMap.get(kpiExamineRange.getIndicatorTemplateId());
            if(Objects.isNull(bKpiIndicatorTemplate)){
                throw new InvalidParamException("源模板匹配失败1！");
            }
            if(Objects.isNull(bKpiIndicatorTemplate.getVersionSourceId())){
                log.error("源模板匹配失败1！templateId:" + bKpiIndicatorTemplate.getId());
                throw new InvalidParamException("源模板匹配失败2！");
            }
            kpiExamineRange.setIndicatorTemplateId(bKpiIndicatorTemplate.getVersionSourceId());
        });

        // 更新range
        boolean updateBatchRange = kpiExamineRangeService.updateBatchById(kpiExamineRangeList);
        if (!updateBatchRange) {
            throw new InvalidParamException("计划撤回失败range！");
        }
        // 删除模板
        boolean removeIndicatorTemplate = kpiIndicatorTemplateService.removeByIds(templateIdList);
        if (!removeIndicatorTemplate) {
            throw new InvalidParamException("计划撤回失败template！");
        }
        // 删除weight
        boolean removeIndicatorTemplatesWeight = kpiIndicatorTemplatesWeightService.removeByIds(weightIdList);
        if (!removeIndicatorTemplatesWeight) {
            throw new InvalidParamException("计划撤回失败weight！");
        }
        // 删除indicator
        boolean removeIndicator = kpiIndicatorService.removeByIds(indicatorIds);
        if (!removeIndicator) {
            throw new InvalidParamException("计划撤回失败indicator！");
        }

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
        BKpiExaminePlan kpiExaminePlan = this.lambdaQuery().eq(BKpiExaminePlan::getId, id).eq(BKpiExaminePlan::getDelFlag, DeleteFlagEnum.NORMAL).one();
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
        List<Long> userKpiIdList = userKpiList.stream().map(BUserKpi::getId).collect(Collectors.toList());
        // 查询所有明细
//        List<RUserKpiDetail> userKpiDetailList = userKpiDetailService.lambdaQuery().in(RUserKpiDetail::getUserKpiId, userKpiIdList).list();
        // 校验是不是所有都提交了stream all
/*        boolean allEvaluated = userKpiDetailList.stream().allMatch(detail -> KpiUserKpiDetailStatusEnum.EVALUATED.equals(detail.getStatus()));
        if(!allEvaluated){
            throw new InvalidParamException("计划未完成，请等待所有人的计划完成！");
        }*/
        // 归档
        boolean update = this.lambdaUpdate().eq(BKpiExaminePlan::getId, id).eq(BKpiExaminePlan::getPushStatus, KpiExaminePlanStatusEnum.PUBLISHED)
                .set(BKpiExaminePlan::getPushStatus, KpiExaminePlanStatusEnum.ARCHIVE)
                .set(BKpiExaminePlan::getUpdatedAt, LocalDateTime.now())
                .update();
        if(!update){
            throw new InvalidParamException("计划归档失败！");
        }
        boolean updateUserKpiDetail = userKpiDetailService.lambdaUpdate().in(RUserKpiDetail::getUserKpiId, userKpiIdList)
                .set(RUserKpiDetail::getStatus, KpiUserKpiDetailStatusEnum.ARCHIVE)
                .update();
        if(!updateUserKpiDetail){
            throw new InvalidParamException("计划归档失败updateUserKpiDetail！");
        }
        return CommonResponse.success();
    }

    @Override
    public Map<String, Long> dataMap() {
        return lambdaQuery().list().stream().collect(Collectors.toMap(BKpiExaminePlan::getName,BKpiExaminePlan::getId,(e1, e2)->e1));   
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> deleteData(Long id) {
        // 查询是否存在
        BKpiExaminePlan kpiExaminePlan = this.lambdaQuery().eq(BKpiExaminePlan::getId, id).eq(BKpiExaminePlan::getDelFlag, DeleteFlagEnum.NORMAL).one();
        if(Objects.isNull(kpiExaminePlan)){
            throw new InvalidParamException("计划不存在");
        }
        // 已归档的不能删除
        if(KpiExaminePlanStatusEnum.ARCHIVE.equals(kpiExaminePlan.getPushStatus())){
            throw new InvalidParamException("计划已归档，不能删除！");
        }
        // 查询userKpi
        List<BUserKpi> userKpiList = userKpiService.lambdaQuery().eq(BUserKpi::getKpiPlanId, id).list();
        if(CollectionUtil.isNotEmpty(userKpiList)) {
            // 根据userKpiId删除detail
            List<Long> userKpiIdList = userKpiList.stream().map(BUserKpi::getId).collect(Collectors.toList());
            boolean removeDetail = userKpiDetailService.lambdaUpdate().in(RUserKpiDetail::getUserKpiId, userKpiIdList).remove();
            if(!removeDetail){
                throw new InvalidParamException("计划删除失败detail！");
            }
            // 根据userKpiId删除comment
            userKpiDetailIndicatorCommentService.lambdaUpdate().in(RUserKpiDetailIndicatorComment::getUserKpiId, userKpiIdList).remove();
            // 删除userKpi
            boolean removeUserKpi = userKpiService.removeByIds(userKpiIdList);
            if(!removeUserKpi){
                throw new InvalidParamException("计划删除失败userKpi！");
            }
        }
        // 逻辑删除计划，已归档不能删除
        boolean updatePlan = this.lambdaUpdate().eq(BKpiExaminePlan::getId, id)
                .ne(BKpiExaminePlan::getPushStatus, KpiExaminePlanStatusEnum.ARCHIVE)
                .set(BKpiExaminePlan::getDelFlag, DeleteFlagEnum.REMOVE).update();
        if(!updatePlan){
            throw new InvalidParamException("计划删除失败plan！");
        }
        return CommonResponse.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> planEdit(KpiExamPlanEditDTO dto) {
        dto.valid();
        BKpiExaminePlan kpiExaminePlan = this.lambdaQuery().eq(BKpiExaminePlan::getId, dto.getId()).eq(BKpiExaminePlan::getDelFlag, DeleteFlagEnum.NORMAL).one();
        if(Objects.isNull(kpiExaminePlan)){
            throw new InvalidParamException("计划不存在");
        }

        if(!KpiExaminePlanStatusEnum.PUBLISHED.equals(kpiExaminePlan.getPushStatus())){
            throw new InvalidParamException("只能编辑已发布的计划！");
        }

        // 查询所有userKpi
        List<BUserKpi> userKpiList = userKpiService.lambdaQuery().eq(BUserKpi::getKpiPlanId, dto.getId()).list();
        if(CollectionUtil.isEmpty(userKpiList)) {
            throw new InvalidParamException("计划不存在需要用户填写项！");
        }
        List<Long> userKpiIdList = userKpiList.stream().map(BUserKpi::getId).collect(Collectors.toList());
        // 查询所有KpiUserDetail
        List<RUserKpiDetail> userKpiDetailList = userKpiDetailService.lambdaQuery()
                .in(RUserKpiDetail::getUserKpiId, userKpiIdList)
                .isNotNull(RUserKpiDetail::getAssigneeUserId)
                .isNull(RUserKpiDetail::getHandleBy)
                .list();

        //更新
        boolean update = this.lambdaUpdate().eq(BKpiExaminePlan::getId, dto.getId())
                .set(BKpiExaminePlan::getCommentStartDate, dto.getCommentStartDate())
                .set(BKpiExaminePlan::getCommentEndDate, dto.getCommentEndDate())
                .set(BKpiExaminePlan::getUpdatedBy, dto.getUserId())
                .set(BKpiExaminePlan::getUpdatedAt, LocalDateTime.now())
                .update();
        if(!update){
            throw new InvalidParamException("计划更新失败！");
        }

        if(CollectionUtil.isNotEmpty(userKpiDetailList)){
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                userKpiService.sendKpiNotifyCardUpdateDate(userKpiDetailList, kpiExaminePlan.getName(), dto.getCommentStartDate(), dto.getCommentEndDate());
            });
        }

        return CommonResponse.success();
    }


    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> copyPlan(Long id) {
        BKpiExaminePlan kpiExaminePlan = this.lambdaQuery().eq(BKpiExaminePlan::getId, id).eq(BKpiExaminePlan::getDelFlag, DeleteFlagEnum.NORMAL).one();
        if(Objects.isNull(kpiExaminePlan)){
            throw new InvalidParamException("计划不存在");
        }
        // 查询process
        List<BKpiExamineProcess> kpiExamineProcessList = kpiExamineProcessService.lambdaQuery().eq(BKpiExamineProcess::getExamPlanId, kpiExaminePlan.getId()).list();
        if(CollectionUtil.isEmpty(kpiExamineProcessList)){
            throw new InvalidParamException("计划无流程");
        }
        // 查询range
        List<BKpiExamineRange> kpiExamineRangeList = kpiExamineRangeService.lambdaQuery().eq(BKpiExamineRange::getExamPlanId, kpiExaminePlan.getId()).list();
        if(CollectionUtil.isEmpty(kpiExamineRangeList)){
            throw new InvalidParamException("计划无范围");
        }

        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        Map<Long, String> deptIdNameMap = spaceFusionBasicFeignService.nameMapped().getInfo();
        // 先复制plan，process，range
        BKpiExaminePlan kpiExaminePlanCopy = new BKpiExaminePlan();
        // copy bean
        BeanUtil.copyProperties(kpiExaminePlan, kpiExaminePlanCopy);
        // 新雪花id
        kpiExaminePlanCopy.setId(IdUtil.getSnowflakeNextId());
        kpiExaminePlanCopy.setName(kpiExaminePlan.getName() + "_复制版");
        kpiExaminePlanCopy.setPushStatus(KpiExaminePlanStatusEnum.UNPUBLISHED);
        kpiExaminePlanCopy.setCreatedAt(LocalDateTime.now());
        kpiExaminePlanCopy.setUpdatedAt(LocalDateTime.now());
        kpiExaminePlanCopy.setPushTime(null);
        kpiExaminePlanCopy.setSystemRemark(null);
        // 复制process List
        List<BKpiExamineProcess> kpiExamineProcessListCopy = kpiExamineProcessList.stream().map(kpiExamineProcess -> {
            BKpiExamineProcess kpiExamineProcessCopy = new BKpiExamineProcess();
            BeanUtil.copyProperties(kpiExamineProcess, kpiExamineProcessCopy);
            kpiExamineProcessCopy.setId(IdUtil.getSnowflakeNextId());
            kpiExamineProcessCopy.setExamPlanId(kpiExaminePlanCopy.getId());
            return kpiExamineProcessCopy;
        }).collect(Collectors.toList());
        // 复制range
        List<BKpiExamineRange> kpiExamineRangeListCopy = kpiExamineRangeList.stream().map(kpiExamineRange -> {
            BKpiExamineRange kpiExamineRangeCopy = new BKpiExamineRange();
            BeanUtil.copyProperties(kpiExamineRange, kpiExamineRangeCopy);
            kpiExamineRangeCopy.setId(IdUtil.getSnowflakeNextId());
            kpiExamineRangeCopy.setExamPlanId(kpiExaminePlanCopy.getId());
            List<KpiExamPlanRangeInfoDTO> kpiExamPlanRangeInfoDTOInList = JacksonUtil.jsonToList(kpiExamineRangeCopy.getAssignInfo(), KpiExamPlanRangeInfoDTO.class);
            if(CollectionUtil.isNotEmpty(kpiExamPlanRangeInfoDTOInList)){
                kpiExamPlanRangeInfoDTOInList.forEach(kpiExamPlanRangeInfoDTO -> {
                    boolean isUser = kpiExamPlanRangeInfoDTO.isUser();
                    if(isUser){
                        // 筛选掉没有的用户
                        kpiExamPlanRangeInfoDTO.setDataIds(kpiExamPlanRangeInfoDTO.getDataIds().stream().filter(userId -> userBasicInfoVoMap.containsKey(userId)).toList());
                    } else {
                        // 筛选掉没有的部门
                        kpiExamPlanRangeInfoDTO.setDataIds(kpiExamPlanRangeInfoDTO.getDataIds().stream().filter(deptId -> deptIdNameMap.containsKey(deptId)).toList());
                    }
                });
                // 序列化回去
                kpiExamineRangeCopy.setAssignInfo(JacksonUtil.toJsonString(kpiExamPlanRangeInfoDTOInList));
            }
            return kpiExamineRangeCopy;
        }).collect(Collectors.toList());

        // 找模板
        if(!KpiExaminePlanStatusEnum.UNPUBLISHED.equals(kpiExaminePlan.getPushStatus()) && !KpiExaminePlanStatusEnum.RELEASE_FAILED.equals(kpiExaminePlan.getPushStatus())) {
            List<Long> indicatorTemplateId = kpiExamineRangeList.stream().map(BKpiExamineRange::getIndicatorTemplateId).toList();
            List<BKpiIndicatorTemplate> kpiIndicatorTemplateList = kpiIndicatorTemplateService.lambdaQuery().in(BKpiIndicatorTemplate::getId, indicatorTemplateId).list();
            // 所有的sourceId不为空的模板
            boolean allSourceIdNotNull = kpiIndicatorTemplateList.stream().allMatch(kpiIndicatorTemplate -> kpiIndicatorTemplate.getVersionSourceId() != null);
            if (allSourceIdNotNull && CollectionUtil.isNotEmpty(kpiIndicatorTemplateList) && indicatorTemplateId.size() == kpiIndicatorTemplateList.size()) {
                // 转换成id Map
                Map<Long, BKpiIndicatorTemplate> kpiIndicatorTemplateMap = kpiIndicatorTemplateList.stream().collect(Collectors.toMap(BKpiIndicatorTemplate::getId, v -> v));
                kpiExamineRangeListCopy.forEach(kpiExamineRange -> {
                    kpiExamineRange.setIndicatorTemplateId(kpiIndicatorTemplateMap.get(kpiExamineRange.getIndicatorTemplateId()).getVersionSourceId());
                });
            } else {
                // 按名字找
                List<String> templateNameList = kpiIndicatorTemplateList.stream().map(BKpiIndicatorTemplate::getName).toList();
                // id 名字 map
                Map<Long, String> templateIdNameMap = kpiIndicatorTemplateList.stream().collect(Collectors.toMap(BKpiIndicatorTemplate::getId, BKpiIndicatorTemplate::getName));
                // 按照名字查
                List<BKpiIndicatorTemplate> kpiIndicatorTemplateListByName = kpiIndicatorTemplateService.lambdaQuery().in(BKpiIndicatorTemplate::getName, templateNameList).eq(BKpiIndicatorTemplate::getVersionType, KpiVersionTypeEnum.NORMAL).list();
                // name List group map
                Map<String, List<BKpiIndicatorTemplate>> kpiIndicatorTemplateMapByName = kpiIndicatorTemplateListByName.stream().collect(Collectors.groupingBy(BKpiIndicatorTemplate::getName));
                boolean hadNotMatch = kpiIndicatorTemplateListByName.stream().anyMatch(bKpiIndicatorTemplate -> !templateNameList.contains(bKpiIndicatorTemplate.getName()));
                if (CollectionUtil.isNotEmpty(kpiIndicatorTemplateListByName) && !hadNotMatch) {
                    kpiExamineRangeListCopy.forEach(kpiExamineRange -> {
                        Long indicatorTemplateIdIn = kpiExamineRange.getIndicatorTemplateId();
                        String name = templateIdNameMap.get(indicatorTemplateIdIn);
                        List<BKpiIndicatorTemplate> bKpiIndicatorTemplateList = kpiIndicatorTemplateMapByName.get(name);
                        kpiExamineRange.setIndicatorTemplateId(bKpiIndicatorTemplateList.get(0).getId());
                    });
                } else {
                    log.error("模板名称不匹配，所以不设置模板 plan id:" + id);
                    kpiExamineRangeListCopy.forEach(kpiExamineRange -> {
                        kpiExamineRange.setIndicatorTemplateId(null);
                    });
                }
            }
        }
        // 保存数据
        boolean savePlan = this.save(kpiExaminePlanCopy);
        if(!savePlan){
            throw new InvalidParamException("保存失败plan");
        }
        boolean saveBatchProcess = kpiExamineProcessService.saveBatch(kpiExamineProcessListCopy);
        if(!saveBatchProcess){
            throw new InvalidParamException("保存失败process");
        }
        boolean saveBatchRange = kpiExamineRangeService.saveBatch(kpiExamineRangeListCopy);
        if(!saveBatchRange){
            throw new InvalidParamException("保存失败range");
        }
        return CommonResponse.success();
    }
}
