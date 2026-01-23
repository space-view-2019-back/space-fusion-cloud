package com.ht.cloud.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.ExamProcessNodeEnum;
import com.ht.cloud.enums.KpiCommentSubmitTypeEnum;
import com.ht.cloud.enums.KpiExaminePlanStatusEnum;
import com.ht.cloud.enums.KpiQueryUserDetailTypeEnum;
import com.ht.cloud.enums.KpiScoreCalcTypeEnum;
import com.ht.cloud.enums.KpiSendKpiNotifyCardTypeEnum;
import com.ht.cloud.enums.KpiShowCommentDataTypeSourceEnum;
import com.ht.cloud.enums.KpiUserCommentReviewTypeEnum;
import com.ht.cloud.enums.KpiUserKpiDetailStatusEnum;
import com.ht.cloud.enums.KpiWeightTypeEnum;
import com.ht.cloud.model.dto.kpi.KpiGradeScaleDTO;
import com.ht.cloud.model.dto.kpi.KpiUserCommentDTO;
import com.ht.cloud.model.dto.kpi.KpiUserCommentParentDTO;
import com.ht.cloud.model.dto.kpi.KpiUserCommentReviewDTO;
import com.ht.cloud.model.dto.kpi.KpiUserCommentUserConfirmDTO;
import com.ht.cloud.model.dto.kpi.KpiUserCommentWeightDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserDetailDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiDetailDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiDetailReviewDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiDetailReviewToRemindDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiDetailUserConfirmDTO;
import com.ht.cloud.model.entity.BKpiExaminePlan;
import com.ht.cloud.model.entity.BKpiExamineProcess;
import com.ht.cloud.model.entity.BKpiIndicator;
import com.ht.cloud.model.entity.BKpiIndicatorTemplate;
import com.ht.cloud.model.entity.BLevelDict;
import com.ht.cloud.model.entity.BUserKpi;
import com.ht.cloud.model.entity.RKpiIndicatorTemplatesWeight;
import com.ht.cloud.model.entity.RKpiIndicatorTemplatesWeightSnapshot;
import com.ht.cloud.model.entity.RUserKpiDetail;
import com.ht.cloud.dao.mapper.RUserKpiDetailMapper;
import com.ht.cloud.model.entity.RUserKpiDetailIndicatorComment;
import com.ht.cloud.model.vo.kpi.KpiCommentExaminePlanVo;
import com.ht.cloud.model.vo.kpi.KpiCommentUserDetailVo;
import com.ht.cloud.model.vo.kpi.KpiCommentUserKpiDetailVo;
import com.ht.cloud.model.vo.kpi.KpiCommentUserKpiVo;
import com.ht.cloud.model.vo.kpi.KpiCommentVo;
import com.ht.cloud.model.vo.kpi.KpiIndicatorTemplatesWeightSnapshotVo;
import com.ht.cloud.model.vo.kpi.KpiIndicatorTemplatesWeightVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiDetailIndicatorCommentVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiDetailPageReviewVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiDetailPageUserConfirmVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiDetailPageVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiDetailReviewToRemindVo;
import com.ht.cloud.model.vo.kpi.ScoreTableVoByPerson;
import com.ht.cloud.service.IBKpiExaminePlanService;
import com.ht.cloud.service.IBKpiExamineProcessService;
import com.ht.cloud.service.IBKpiExamineRangeService;
import com.ht.cloud.service.IBKpiIndicatorService;
import com.ht.cloud.service.IBKpiIndicatorTemplateService;
import com.ht.cloud.service.IBLevelDictService;
import com.ht.cloud.service.IBUserKpiService;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.service.IRKpiIndicatorTemplatesWeightService;
import com.ht.cloud.service.IRKpiIndicatorTemplatesWeightSnapshotService;
import com.ht.cloud.service.IRUserKpiDetailIndicatorCommentService;
import com.ht.cloud.service.IRUserKpiDetailService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.LinkedHashMap;

/**
 * <p>
 * 用户绩效考核详情 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-10
 */
@Service
public class RUserKpiDetailServiceImpl extends ServiceImpl<RUserKpiDetailMapper, RUserKpiDetail> implements IRUserKpiDetailService {

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IBKpiExamineProcessService kpiExamineProcessService;

    @Autowired
    private IBKpiExaminePlanService kpiExaminePlanService;

    @Autowired
    private IBKpiIndicatorTemplateService kpiIndicatorTemplateService;

    @Autowired
    private IRKpiIndicatorTemplatesWeightService kpiIndicatorTemplatesWeightService;

    @Autowired
    private IRUserKpiDetailIndicatorCommentService userKpiDetailIndicatorCommentService;

    @Autowired
    private IRKpiIndicatorTemplatesWeightSnapshotService kpiIndicatorTemplatesWeightSnapshotService;

    @Autowired
    private IBLevelDictService levelDictService;

    @Autowired
    private IBKpiIndicatorService kpiIndicatorService;

    @Autowired
    private IDCustomDictService customDictService;

    @Autowired
    private IBUserKpiService userKpiService;

    @Autowired
    private IBKpiExamineRangeService kpiExamineRangeService;

    @Autowired
    private RUserKpiDetailMapper userKpiDetailMapper;


    @Override
    public Page<KpiUserKpiDetailPageVo> listPage(QueryKpiUserKpiDetailDTO queryDto) {
        Page<KpiUserKpiDetailPageVo> kpiUserKpiDetailPageVoPage = userKpiDetailMapper.listPage(queryDto);
        List<KpiUserKpiDetailPageVo> records = kpiUserKpiDetailPageVoPage.getRecords();
        if(CollectionUtil.isNotEmpty(records)){
            if(queryDto.getWhetherCommentSelf()) {
                List<Long> examUserIdList = records.stream()
                        .filter(kpiUserKpiDetailPageVo -> KpiShowCommentDataTypeSourceEnum.NORMAL.equals(kpiUserKpiDetailPageVo.getDataSourceType()))
                        .map(KpiUserKpiDetailPageVo::getExamUserId).toList();
                List<Long> userkpiIdList = records.stream()
                        .filter(kpiUserKpiDetailPageVo -> KpiShowCommentDataTypeSourceEnum.NORMAL.equals(kpiUserKpiDetailPageVo.getDataSourceType()))
                        .map(KpiUserKpiDetailPageVo::getUserKpiId).toList();
                List<RUserKpiDetail> userKpiDetailList = this.lambdaQuery().in(RUserKpiDetail::getUserKpiId, userkpiIdList).in(RUserKpiDetail::getExamUserId, examUserIdList).list();
                // userKpiDetailList 转换成group map examUserId - userKpiDetailList
                Map<Long, List<RUserKpiDetail>> userKpiDetailMap = userKpiDetailList.stream().collect(Collectors.groupingBy(RUserKpiDetail::getExamUserId));
                records.forEach(record -> {
                    if(!KpiShowCommentDataTypeSourceEnum.NORMAL.equals(record.getDataSourceType())){
                        return;
                    }
                    List<RUserKpiDetail> userKpiDetailListIn = userKpiDetailMap.get(record.getExamUserId());
                    if (CollectionUtil.isNotEmpty(userKpiDetailListIn)) {
                        // 去掉assignee_user_id是自己的数据
                        userKpiDetailListIn = userKpiDetailListIn.stream().filter(userKpiDetail -> !Objects.equals(userKpiDetail.getAssigneeUserId(), record.getAssigneeUserId())).toList();
                        // 判断哪个数据是kpi_process_node_sort最大并且status是EVALUATED或者ARCHIVE的
                        RUserKpiDetail commentMaxUserKpiDetail = userKpiDetailListIn.stream()
                                .filter(userKpiDetail -> userKpiDetail.getUserKpiId().equals(record.getUserKpiId()))
                                .filter(userKpiDetail -> {
                                    return KpiUserKpiDetailStatusEnum.whetherEvaluated(userKpiDetail.getStatus());
                                })
                                .max(Comparator.comparingInt(RUserKpiDetail::getKpiProcessNodeSort))
                                .orElse(null);
                        if (Objects.nonNull(commentMaxUserKpiDetail)) {
                            record.setParentIsComment(true);
                            record.setParentIsCommentUserKpiDetailId(commentMaxUserKpiDetail.getId());
                        }
                    }
                });
            }
        }
        return kpiUserKpiDetailPageVoPage;
    }

    public Page<KpiUserKpiDetailPageReviewVo> listPageReview(QueryKpiUserKpiDetailReviewDTO dto){
        dto.setStatusList(Arrays.asList(KpiUserKpiDetailStatusEnum.REVIEW, KpiUserKpiDetailStatusEnum.USER_DISAGREE));
        return userKpiDetailMapper.listPageReview(dto);
    }

    public Page<KpiUserKpiDetailPageUserConfirmVo> listPageUserConfirm(QueryKpiUserKpiDetailUserConfirmDTO dto){
        dto.setStatus(KpiUserKpiDetailStatusEnum.TO_BE_USER_CONFIRM);
        return userKpiDetailMapper.listPageUserConfirm(dto);
    }

    @Override
    public CommonResponse<KpiCommentVo> detail(QueryKpiUserDetailDTO dto) {
        Long id = dto.getId();
        KpiQueryUserDetailTypeEnum queryType = dto.getQueryType();
        // 查询是否存在
        RUserKpiDetail userKpiDetail = this.lambdaQuery().eq(RUserKpiDetail::getId, id).one();
        if(userKpiDetail == null){
            throw new InvalidParamException("用户绩效考核详情不存在，请联系管理员！");
        }

        // 查询总评
        BUserKpi userKpi = userKpiService.lambdaQuery().eq(BUserKpi::getId, userKpiDetail.getUserKpiId()).one();
        if(Objects.isNull(userKpi)){
            throw new InvalidParamException("用户绩效考核总评不存在，请联系管理员！");
        }

        KpiCommentVo kpiCommentVo = new KpiCommentVo();
        // 当前详情
        KpiCommentUserKpiDetailVo userKpiDetailVo = new KpiCommentUserKpiDetailVo();
        BeanUtil.copyProperties(userKpiDetail, userKpiDetailVo);
        kpiCommentVo.setUserKpiDetailVo(userKpiDetailVo);

        // 总评
        KpiCommentUserKpiVo userKpiVo = new KpiCommentUserKpiVo();
        BeanUtil.copyProperties(userKpi, userKpiVo);
        kpiCommentVo.setUserKpiVo(userKpiVo);

        // 历史评价
        List<RUserKpiDetail> userKpiDetailHistoryList = this.lambdaQuery().eq(RUserKpiDetail::getUserKpiId, userKpiDetail.getUserKpiId()).list();
        // 去掉当前评价数据和序号往后的数据
        userKpiDetailHistoryList.removeIf(detail -> detail.getId().equals(id));
        userKpiDetailHistoryList = userKpiDetailHistoryList.stream().filter(userKpiDetailHistory -> userKpiDetailHistory.getKpiProcessNodeSort() < userKpiDetail.getKpiProcessNodeSort()).toList();
        if(CollectionUtil.isNotEmpty(userKpiDetailHistoryList)){
            List<KpiCommentUserKpiDetailVo> userKpiDetailHistoryVoList = userKpiDetailHistoryList.stream().map(userKpiDetailHistory -> {
                KpiCommentUserKpiDetailVo userKpiDetailHistoryVo = new KpiCommentUserKpiDetailVo();
                BeanUtil.copyProperties(userKpiDetailHistory, userKpiDetailHistoryVo);
                return userKpiDetailHistoryVo;
            }).toList();
            kpiCommentVo.setUserKpiDetailHistoryVoList(userKpiDetailHistoryVoList);
        } else{
            kpiCommentVo.setUserKpiDetailHistoryVoList(Collections.emptyList());
        }

        // 从基础服务获取用户信息映射
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.getBasicInfoAll().getInfo();
        Long examUserId = userKpiDetail.getExamUserId();
        UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(examUserId);
        if(userBasicInfoVo != null){
            KpiCommentUserDetailVo userDetailVo = new KpiCommentUserDetailVo();
            userDetailVo.setNickname(userBasicInfoVo.getNickname());
            userDetailVo.setPosition(userBasicInfoVo.getPosition());
            userDetailVo.setDeptId(userBasicInfoVo.getDeptId());
            kpiCommentVo.setUserDetailVo(userDetailVo);
        }
        // 获取计划流程信息
        List<BKpiExamineProcess> kpiExamineProcessList = kpiExamineProcessService.lambdaQuery().eq(BKpiExamineProcess::getExamPlanId, userKpi.getKpiPlanId()).list();
        // 按照sort 变成map
        Map<Integer, BKpiExamineProcess> kpiExamineSortProcessMap = kpiExamineProcessList.stream().collect(Collectors.toMap(BKpiExamineProcess::getSort, kpiExamineProcess -> kpiExamineProcess));

        Optional<BKpiExamineProcess> kpiExamineProcessOptional = kpiExamineProcessList.stream().filter(bKpiExamineProcess -> bKpiExamineProcess.getNodeType().equals(userKpiDetail.getKpiProcessNodeType())
                && bKpiExamineProcess.getSort().equals(userKpiDetail.getKpiProcessNodeSort())).findFirst();
        if(!kpiExamineProcessOptional.isPresent()){
            return CommonResponse.error("计划流程不存在，请联系管理员！");
        }
        BKpiExamineProcess kpiExamineProcess = kpiExamineProcessOptional.get();
        // 获取计划信息
        BKpiExaminePlan kpiExaminePlan = kpiExaminePlanService.lambdaQuery().eq(BKpiExaminePlan::getId, kpiExamineProcess.getExamPlanId()).one();
        // 是否存在
        if(Objects.isNull(kpiExaminePlan)){
            return CommonResponse.error("计划不存在，请联系管理员！");
        }
        KpiCommentExaminePlanVo examinePlanVo = new KpiCommentExaminePlanVo();
        BeanUtil.copyProperties(kpiExaminePlan, examinePlanVo);
        kpiCommentVo.setExaminePlanVo(examinePlanVo);

        KpiUserKpiDetailStatusEnum userKpiDetailStatus = userKpiDetail.getStatus();

        // 从历史数据获取sort第一个数据
//        Optional<RUserKpiDetail> userKpiDetailFirstOptional = userKpiDetailAllList.stream().filter(userKpiDetailHistory -> userKpiDetailHistory.getKpiProcessNodeSort() == 1).findFirst();
//        if(!userKpiDetailFirstOptional.isPresent()){
//            return CommonResponse.error("计划节点1不存在，请联系管理员！");
//        }
//        RUserKpiDetail userKpiDetailFirst = userKpiDetailFirstOptional.get();
//
//        KpiUserKpiDetailStatusEnum userKpiDetailStatus = userKpiDetailFirst.getStatus();

        // 如果是提交或者是草稿
        Map<Long, KpiUserKpiDetailIndicatorCommentVo> userKpiDetailIndicatorCommentVoMap = new HashMap<>();
        if(KpiUserKpiDetailStatusEnum.EVALUATED.equals(userKpiDetailStatus)
            || (KpiUserKpiDetailStatusEnum.DRAFT.equals(userKpiDetailStatus) && KpiQueryUserDetailTypeEnum.SCORE.equals(queryType)) // 草稿只有评分才看到
            || KpiUserKpiDetailStatusEnum.ARCHIVE.equals(userKpiDetailStatus)
        // 复核逻辑
        || KpiUserKpiDetailStatusEnum.REVIEW.equals(userKpiDetailStatus)
        || KpiUserKpiDetailStatusEnum.TO_BE_USER_CONFIRM.equals(userKpiDetailStatus)
        || KpiUserKpiDetailStatusEnum.USER_DISAGREE.equals(userKpiDetailStatus)) {
            // 查询评价数据
            List<RUserKpiDetailIndicatorComment> userKpiDetailIndicatorCommentList = userKpiDetailIndicatorCommentService.lambdaQuery().eq(RUserKpiDetailIndicatorComment::getUserKpiDetailId, userKpiDetail.getId()).list();
            List<KpiUserKpiDetailIndicatorCommentVo> userKpiDetailIndicatorCommentVoList = userKpiDetailIndicatorCommentList.stream().map(userKpiDetailIndicatorComment -> {
                KpiUserKpiDetailIndicatorCommentVo userKpiDetailIndicatorCommentVo = new KpiUserKpiDetailIndicatorCommentVo();
                BeanUtil.copyProperties(userKpiDetailIndicatorComment, userKpiDetailIndicatorCommentVo);
                return userKpiDetailIndicatorCommentVo;
            }).toList();
            // 转换成templatesWeightId -> 单个KpiUserKpiDetailIndicatorCommentVo map
            userKpiDetailIndicatorCommentVoMap.putAll(userKpiDetailIndicatorCommentVoList.stream().collect(Collectors.toMap(KpiUserKpiDetailIndicatorCommentVo::getTemplatesWeightId, userKpiDetailIndicatorCommentVo -> userKpiDetailIndicatorCommentVo)));
        }

        // 取数据
        // 查询range
        List<RKpiIndicatorTemplatesWeight> indicatorTemplatesWeightList = kpiIndicatorTemplatesWeightService.lambdaQuery().eq(RKpiIndicatorTemplatesWeight::getTemplateId, userKpiDetail.getIndicatorTemplateId()).eq(RKpiIndicatorTemplatesWeight::getDelFlag, DeleteFlagEnum.NORMAL).list();
        // 获取分类的id List
        List<Long> categoryAllIdList = indicatorTemplatesWeightList.stream().filter(indicatorTemplatesWeight -> indicatorTemplatesWeight.getWeightType() == KpiWeightTypeEnum.INDICATOR_CATEGORY).map(RKpiIndicatorTemplatesWeight::getRefId).distinct().toList();
        // 获取指标的id List
        List<Long> indicatorAllIdList = indicatorTemplatesWeightList.stream().filter(indicatorTemplatesWeight -> indicatorTemplatesWeight.getWeightType() == KpiWeightTypeEnum.INDICATOR_DETAIL).map(RKpiIndicatorTemplatesWeight::getRefId).distinct().toList();
        // 获取分类数据
        List<BLevelDict> levelDictList = levelDictService.lambdaQuery().in(BLevelDict::getId, categoryAllIdList).list();
        // 转成id 对象Map
        Map<Long, BLevelDict> categoryMap = levelDictList.stream().collect(Collectors.toMap(BLevelDict::getId, levelDict -> levelDict));
        // 获取指标数据
        List<BKpiIndicator> kpiIndicatorTemplateList = kpiIndicatorService.lambdaQuery().in(BKpiIndicator::getId, indicatorAllIdList).list();
        // 转成id 对象Map
        Map<Long, BKpiIndicator> kpiIndicatorMap = kpiIndicatorTemplateList.stream().collect(Collectors.toMap(BKpiIndicator::getId, x -> x));

        List<KpiIndicatorTemplatesWeightVo> categoryWeightList = kpiIndicatorTemplateService.makeVoTemplateData(indicatorTemplatesWeightList, categoryMap, kpiIndicatorMap);
        kpiCommentVo.setIndicatorTemplatesWeightVoList(categoryWeightList);

        // 如果是草稿或者评估状态则需要查出评论数据
        if(KpiUserKpiDetailStatusEnum.EVALUATED.equals(userKpiDetailStatus)
            || (KpiUserKpiDetailStatusEnum.DRAFT.equals(userKpiDetailStatus) && KpiQueryUserDetailTypeEnum.SCORE.equals(queryType)) // 草稿只有评分才看到
            || KpiUserKpiDetailStatusEnum.ARCHIVE.equals(userKpiDetailStatus)
        // 复核逻辑
        || KpiUserKpiDetailStatusEnum.REVIEW.equals(userKpiDetailStatus)
        || KpiUserKpiDetailStatusEnum.TO_BE_USER_CONFIRM.equals(userKpiDetailStatus)
        || KpiUserKpiDetailStatusEnum.USER_DISAGREE.equals(userKpiDetailStatus)){
            categoryWeightList.forEach(categoryWeight -> {
                List<KpiIndicatorTemplatesWeightVo> indicatorVoList = categoryWeight.getIndicatorTemplatesWeightVoList();
                indicatorVoList.forEach(indicatorWeight -> {
                    KpiUserKpiDetailIndicatorCommentVo userKpiDetailIndicatorCommentVo = userKpiDetailIndicatorCommentVoMap.get(indicatorWeight.getId());
                    indicatorWeight.setUserKpiDetailIndicatorCommentVo(userKpiDetailIndicatorCommentVo);
                });
            });
        }
        if((KpiUserKpiDetailStatusEnum.DRAFT.equals(userKpiDetailStatus) && !KpiQueryUserDetailTypeEnum.SCORE.equals(queryType))){
            userKpiDetail.setScore(null);
            userKpiDetail.setComment(null);
            userKpiDetail.setAttachments(JacksonUtil.toJsonString(new ArrayList<>()));
        }


        // 获取历史的指标和评价数据
        List<KpiCommentUserKpiDetailVo> userKpiDetailHistoryVoList = kpiCommentVo.getUserKpiDetailHistoryVoList();
        if(CollectionUtil.isNotEmpty(userKpiDetailHistoryVoList)){
            // 获取所有id
            List<Long> userKpiDetailHistoryIdList = userKpiDetailHistoryVoList.stream().map(RUserKpiDetail::getId).toList();
            // 获取所有评价
            List<RUserKpiDetailIndicatorComment> userKpiDetailIndicatorCommentList = userKpiDetailIndicatorCommentService.lambdaQuery().in(RUserKpiDetailIndicatorComment::getUserKpiDetailId, userKpiDetailHistoryIdList).list();
            List<KpiUserKpiDetailIndicatorCommentVo> userKpiDetailIndicatorCommentVoList = userKpiDetailIndicatorCommentList.stream().map(userKpiDetailIndicatorComment -> {
                KpiUserKpiDetailIndicatorCommentVo userKpiDetailIndicatorCommentVo = new KpiUserKpiDetailIndicatorCommentVo();
                BeanUtil.copyProperties(userKpiDetailIndicatorComment, userKpiDetailIndicatorCommentVo);
                return userKpiDetailIndicatorCommentVo;
            }).toList();
            // 对userKpiDetailIndicatorCommentVoList按照user_kpi_detail_id和snapshot_templates_weight_id 进行分组,snapshot_templates_weight_id是一个数据，不是List
            Map<Long, Map<Long, KpiUserKpiDetailIndicatorCommentVo>> userKpiDetailIndicatorCommentMap = userKpiDetailIndicatorCommentVoList.stream().collect(Collectors.groupingBy(KpiUserKpiDetailIndicatorCommentVo::getUserKpiDetailId, Collectors.toMap(KpiUserKpiDetailIndicatorCommentVo::getTemplatesWeightId, x->x)));
            // 循环userKpiDetailHistoryList
            userKpiDetailHistoryVoList.forEach(userKpiDetailHistory -> {

                // 如果不是评分进来，是看不到草稿内容的，所以把分数评价和附件都置成空
                KpiUserKpiDetailStatusEnum statusHistory = userKpiDetailHistory.getStatus();
                if(KpiUserKpiDetailStatusEnum.DRAFT.equals(statusHistory) && !KpiQueryUserDetailTypeEnum.SCORE.equals(queryType)){
                    userKpiDetailHistory.setScore(null);
                    userKpiDetailHistory.setComment(null);
                    userKpiDetailHistory.setAttachments(JacksonUtil.toJsonString(new ArrayList<>()));
                }

                List<KpiIndicatorTemplatesWeightVo> indicatorTemplatesWeightListIn = kpiCommentVo.getIndicatorTemplatesWeightVoList();
                Map<Long, KpiUserKpiDetailIndicatorCommentVo> userKpiDetailIndicatorCommentMapIn = new HashMap<>();
                Map<Long, KpiUserKpiDetailIndicatorCommentVo> KpiUserKpiDetailIndicatorCommentVoMapIn = userKpiDetailIndicatorCommentMap.get(userKpiDetailHistory.getId());
                if(Objects.nonNull(KpiUserKpiDetailIndicatorCommentVoMapIn)){
                    userKpiDetailIndicatorCommentMapIn.putAll(KpiUserKpiDetailIndicatorCommentVoMapIn);
                }
                // 复制indicatorTemplatesWeightListIn成另一个List
                indicatorTemplatesWeightListIn = indicatorTemplatesWeightListIn.stream().map(indicatorTemplatesWeight -> {
                    KpiIndicatorTemplatesWeightVo indicatorTemplatesWeightVo = new KpiIndicatorTemplatesWeightVo();
                    BeanUtil.copyProperties(indicatorTemplatesWeight, indicatorTemplatesWeightVo);
                    // 复制下一层
                    List<KpiIndicatorTemplatesWeightVo> indicatorTemplatesWeightVoList = indicatorTemplatesWeight.getIndicatorTemplatesWeightVoList();
                    // 复制
                    List<KpiIndicatorTemplatesWeightVo> collect = indicatorTemplatesWeightVoList.stream().map(indicatorWeight -> {
                        KpiIndicatorTemplatesWeightVo indicatorWeightVo = new KpiIndicatorTemplatesWeightVo();
                        BeanUtil.copyProperties(indicatorWeight, indicatorWeightVo);
                        indicatorWeightVo.setUserKpiDetailIndicatorCommentVo(null);
                        return indicatorWeightVo;
                    }).collect(Collectors.toList());
                    indicatorTemplatesWeightVo.setIndicatorTemplatesWeightVoList(collect);
                    return indicatorTemplatesWeightVo;
                }).collect(Collectors.toList());
                indicatorTemplatesWeightListIn.forEach(categoryWeight -> {
                    List<KpiIndicatorTemplatesWeightVo> indicatorWeightList= categoryWeight.getIndicatorTemplatesWeightVoList();
                    indicatorWeightList.forEach(indicatorWeight -> {
                        KpiUserKpiDetailIndicatorCommentVo kpiUserKpiDetailIndicatorCommentVo = userKpiDetailIndicatorCommentMapIn.get(indicatorWeight.getId());
                        if(KpiUserKpiDetailStatusEnum.EVALUATED.equals(statusHistory)
                                || (KpiUserKpiDetailStatusEnum.DRAFT.equals(statusHistory) && KpiQueryUserDetailTypeEnum.SCORE.equals(queryType)) // 草稿只有评分才看到
                                || KpiUserKpiDetailStatusEnum.ARCHIVE.equals(statusHistory)
                            // 复核逻辑
                            || KpiUserKpiDetailStatusEnum.REVIEW.equals(statusHistory)
                            || KpiUserKpiDetailStatusEnum.TO_BE_USER_CONFIRM.equals(statusHistory)
                            || KpiUserKpiDetailStatusEnum.USER_DISAGREE.equals(statusHistory)) {
                            indicatorWeight.setUserKpiDetailIndicatorCommentVo(kpiUserKpiDetailIndicatorCommentVo);
                        }
                    });

                });
                userKpiDetailHistory.setIndicatorTemplatesWeightList(indicatorTemplatesWeightListIn);
            });
        }

        rowToColumn(userKpiDetail, userKpiDetailVo, kpiCommentVo, userBasicInfoVoMap, kpiExamineSortProcessMap);

        return CommonResponse.success(kpiCommentVo);
    }

    private void rowToColumn(RUserKpiDetail userKpiDetail, KpiCommentUserKpiDetailVo userKpiDetailVo, KpiCommentVo kpiCommentVo, Map<Long, UserBasicInfoVo> userBasicInfoVoMap, Map<Integer, BKpiExamineProcess> kpiExamineSortProcessMap) {
        // ========== 1. 收集所有节点（历史+当前） ==========
        List<Map<String, Object>> nodeList = new ArrayList<>();
        List<String> nodeTitleList = new ArrayList<>();
        List<String> nodeUserNameList = new ArrayList<>();
        List<String> examUserNameList = new ArrayList<>();
        List<Long> nodeUserKpiDetailIdList = new ArrayList<>();

        // 记录当前节点可编辑的指标ID集合
        Set<Long> currentEditableWeightIds = new LinkedHashSet<>();
        
        // 记录所有分类和指标的关系映射
        Map<Long, String> indicatorCategoryMap = new HashMap<>();
        
        // 记录当前节点信息，但先不添加到列表中
        Map<String, Object> currentNode = new HashMap<>();
        currentNode.put("type", userKpiDetail.getKpiProcessNodeType() != null ? userKpiDetail.getKpiProcessNodeType() : "");
        currentNode.put("userKpiDetail", userKpiDetail != null ? userKpiDetail : new RUserKpiDetail());
        currentNode.put("userKpiDetailVo", userKpiDetailVo != null ? userKpiDetailVo : new KpiCommentUserKpiDetailVo());
        currentNode.put("nickname", (userKpiDetail.getAssigneeUserId() != null && userBasicInfoVoMap.get(userKpiDetail.getAssigneeUserId()) != null && userBasicInfoVoMap.get(userKpiDetail.getAssigneeUserId()).getNickname() != null) ? userBasicInfoVoMap.get(userKpiDetail.getAssigneeUserId()).getNickname() : "");
        currentNode.put("indicatorTemplatesWeightVoList", kpiCommentVo.getIndicatorTemplatesWeightVoList() != null ? kpiCommentVo.getIndicatorTemplatesWeightVoList() : new ArrayList<>());
        String currentNodeTitle = userKpiDetail.getKpiProcessNodeType() != null ? userKpiDetail.getKpiProcessNodeType().name() : "自评";
        String currentNodeUserName = (userKpiDetail.getAssigneeUserId() != null && userBasicInfoVoMap.get(userKpiDetail.getAssigneeUserId()) != null && userBasicInfoVoMap.get(userKpiDetail.getAssigneeUserId()).getNickname() != null) ? userBasicInfoVoMap.get(userKpiDetail.getAssigneeUserId()).getNickname() : "";
        String currentExamUserName = (userKpiDetail.getExamUserId() != null && userBasicInfoVoMap.get(userKpiDetail.getExamUserId()) != null && userBasicInfoVoMap.get(userKpiDetail.getExamUserId()).getNickname() != null) ? userBasicInfoVoMap.get(userKpiDetail.getExamUserId()).getNickname() : "";
        
        // 收集当前节点的可编辑指标ID
        List<KpiIndicatorTemplatesWeightVo> currentCategoryList = kpiCommentVo.getIndicatorTemplatesWeightVoList();
        if (currentCategoryList != null) {
            for (KpiIndicatorTemplatesWeightVo category : currentCategoryList) {
                if (category.getIndicatorTemplatesWeightVoList() != null) {
                    for (KpiIndicatorTemplatesWeightVo indicator : category.getIndicatorTemplatesWeightVoList()) {
                        if (indicator != null && indicator.getId() != null) {
                            currentEditableWeightIds.add(indicator.getId());
                            // 记录指标与分类的关系
                            indicatorCategoryMap.put(indicator.getId(), category.getName());
                        }
                    }
                }
            }
        }

        // 历史节点 - 先添加历史节点
        if (CollectionUtil.isNotEmpty(kpiCommentVo.getUserKpiDetailHistoryVoList())) {
            for (KpiCommentUserKpiDetailVo historyVo : kpiCommentVo.getUserKpiDetailHistoryVoList()) {
                Map<String, Object> historyNode = new HashMap<>();
                historyNode.put("type", historyVo.getKpiProcessNodeType() != null ? historyVo.getKpiProcessNodeType() : "");
                historyNode.put("userKpiDetail", historyVo != null ? historyVo : new KpiCommentUserKpiDetailVo());
                historyNode.put("userKpiDetailVo", historyVo != null ? historyVo : new KpiCommentUserKpiDetailVo());
                historyNode.put("nickname", (historyVo.getAssigneeUserId() != null && userBasicInfoVoMap.get(historyVo.getAssigneeUserId()) != null && userBasicInfoVoMap.get(historyVo.getAssigneeUserId()).getNickname() != null) ? userBasicInfoVoMap.get(historyVo.getAssigneeUserId()).getNickname() : "");
                historyNode.put("indicatorTemplatesWeightVoList", historyVo.getIndicatorTemplatesWeightList() != null ? historyVo.getIndicatorTemplatesWeightList() : new ArrayList<>());
                nodeList.add(historyNode);
                nodeTitleList.add(historyVo.getKpiProcessNodeType() != null ? historyVo.getKpiProcessNodeType().name() : "上级评价");
                nodeUserNameList.add((historyVo.getAssigneeUserId() != null && userBasicInfoVoMap.get(historyVo.getAssigneeUserId()) != null && userBasicInfoVoMap.get(historyVo.getAssigneeUserId()).getNickname() != null) ? userBasicInfoVoMap.get(historyVo.getAssigneeUserId()).getNickname() : "");
                examUserNameList.add((historyVo.getExamUserId() != null && userBasicInfoVoMap.get(historyVo.getExamUserId()) != null && userBasicInfoVoMap.get(historyVo.getExamUserId()).getNickname() != null) ? userBasicInfoVoMap.get(historyVo.getExamUserId()).getNickname() : "");
                nodeUserKpiDetailIdList.add(historyVo.getId());
                
                // 收集历史节点的指标与分类关系
                List<KpiIndicatorTemplatesWeightVo> historyIndicatorList = historyVo.getIndicatorTemplatesWeightList();
                if (historyIndicatorList != null) {
                    for (KpiIndicatorTemplatesWeightVo category : historyIndicatorList) {
                        if (category.getIndicatorTemplatesWeightVoList() != null) {
                            for (KpiIndicatorTemplatesWeightVo indicator : category.getIndicatorTemplatesWeightVoList()) {
                                if (indicator != null && indicator.getId() != null) {
                                    if (!indicatorCategoryMap.containsKey(indicator.getId())) {
                                        indicatorCategoryMap.put(indicator.getId(), category.getName());
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        
        // 添加当前节点到最后位置
        nodeList.add(currentNode);
        nodeTitleList.add(currentNodeTitle);
        nodeUserNameList.add(currentNodeUserName);
        examUserNameList.add(currentExamUserName);
        nodeUserKpiDetailIdList.add(userKpiDetail.getId());

        // ========== 2. 收集所有出现过的权重ID及基础信息 ==========
        class IndicatorRowBase {
            String indicatorName;
            BigDecimal weightValue;
            String description;
            Long weightId;
            String categoryName;  // 新增分类名称
            BigDecimal categoryWeightValue;  // 新增分类权重值
            Integer scoreMin; // 分值范围下限，默认0
            Integer scoreMax;  // 分值范围上限，默认100
        }
        Map<Long, IndicatorRowBase> indicatorBaseMap = new LinkedHashMap<>();
        
        // 按分类ID对指标进行分组
        Map<Long, List<Long>> categoryIndicatorMap = new HashMap<>();
        
        // 先处理当前节点的数据 - 现在当前节点在最后一个位置
        List<KpiIndicatorTemplatesWeightVo> currentNodeCategoryList = (List<KpiIndicatorTemplatesWeightVo>) nodeList.get(nodeList.size() - 1).get("indicatorTemplatesWeightVoList");
        if (currentNodeCategoryList != null) {
            for (KpiIndicatorTemplatesWeightVo category : currentNodeCategoryList) {
                if (category.getIndicatorTemplatesWeightVoList() != null) {
                    for (KpiIndicatorTemplatesWeightVo indicator : category.getIndicatorTemplatesWeightVoList()) {
                        if (indicator != null && !indicatorBaseMap.containsKey(indicator.getId())) {
                            IndicatorRowBase base = new IndicatorRowBase();
                            base.indicatorName = indicator.getName();
                            base.weightValue = indicator.getWeightValue();
                            base.description = indicator.getDescription();
                            base.weightId = indicator.getId();
                            base.categoryName = category.getName(); // 设置分类名称
                            base.categoryWeightValue = category.getWeightValue();
                            base.scoreMin = indicator.getScoreMin();
                            base.scoreMax = indicator.getScoreMax();
                            indicatorBaseMap.put(indicator.getId(), base);
                            
                            // 按分类ID收集指标
                            categoryIndicatorMap.computeIfAbsent(category.getId(), k -> new ArrayList<>()).add(indicator.getId());
                        }
                    }
                }
            }
        }
        
        // 再处理历史节点的数据
        for (int i = 1; i < nodeList.size(); i++) {
            List<KpiIndicatorTemplatesWeightVo> historyNodeCategoryList = (List<KpiIndicatorTemplatesWeightVo>) nodeList.get(i).get("indicatorTemplatesWeightVoList");
            if (historyNodeCategoryList != null) {
                for (KpiIndicatorTemplatesWeightVo category : historyNodeCategoryList) {
                    if (category.getIndicatorTemplatesWeightVoList() != null) {
                        for (KpiIndicatorTemplatesWeightVo indicator : category.getIndicatorTemplatesWeightVoList()) {
                            if (indicator != null && !indicatorBaseMap.containsKey(indicator.getId())) {
                                IndicatorRowBase base = new IndicatorRowBase();
                                base.indicatorName = indicator.getName();
                                base.weightValue = indicator.getWeightValue();
                                base.description = indicator.getDescription();
                                base.weightId = indicator.getId();
                                base.categoryName = category.getName(); // 设置分类名称
                                base.categoryWeightValue = category.getWeightValue();
                                base.scoreMin = indicator.getScoreMin();
                                base.scoreMax = indicator.getScoreMax();
                                indicatorBaseMap.put(indicator.getId(), base);
                                
                                // 按分类ID收集指标
                                categoryIndicatorMap.computeIfAbsent(category.getId(), k -> new ArrayList<>()).add(indicator.getId());
                            }
                        }
                    }
                }
            }
        }

        // ========== 3. 组装titleList ==========
        List<Map<String, Object>> titleList = new ArrayList<>();
        // 固定列 - 三列结构：指标分类、指标名称、指标权重
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "指标分类");
            m.put("dataIndex", "categoryName");
            m.put("width", 150);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "指标名称");
            m.put("dataIndex", "indicatorName");
            m.put("width", 200);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "指标权重");
            m.put("dataIndex", "weightValue");
            m.put("width", 100);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "指标说明");
            m.put("dataIndex", "description");
            m.put("width", 200);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            m.put("hidden", true);  // 隐藏该列
            titleList.add(m);
        }
        {
            Map<String, Object> m = new HashMap<>();
            m.put("title", "权重ID");
            m.put("dataIndex", "weightId");
            m.put("width", 120);
            m.put("notExist", false);
            m.put("sorterEnable", false);
            m.put("sorter", false);
            m.put("children", null);
            m.put("attachment", false);
            m.put("hidden", true);  // 隐藏该列
            titleList.add(m);
        }
        // 动态列
        int colIndex = 1;
        for (int i = 0; i < nodeList.size(); i++) {
            String nodeTitle = nodeTitleList.get(i);
            String userName = nodeUserNameList.get(i);  // 输入分数的人
            String examUserName = examUserNameList.get(i); // 被输入分数的人
            // 获取节点的权重
            BKpiExamineProcess bKpiExamineProcess = kpiExamineSortProcessMap.get(i + 1);// sort是从1开始的
            String nodeWeight = "";
            ExamProcessNodeEnum nodeType = bKpiExamineProcess.getNodeType();
            if (bKpiExamineProcess != null) {
                BigDecimal weight = bKpiExamineProcess.getWeight();
                if(Objects.nonNull(weight)){
                    nodeWeight = weight.toString();
                }
            }
            List<Map<String, Object>> children = new ArrayList<>();
            {
                Map<String, Object> c = new HashMap<>();
                c.put("title", "评分");
                c.put("dataIndex", "score_" + colIndex);
                c.put("dataEditableIndex", "editable_score_" + colIndex);
                c.put("width", 100);
                c.put("notExist", false);
                c.put("sorterEnable", false);
                c.put("sorter", false);
                c.put("children", null);
                c.put("attachment", false);
                children.add(c);
            }
            {
                Map<String, Object> c = new HashMap<>();
                if(ExamProcessNodeEnum.SELF_EVALUATION.equals(nodeType)){
                    c.put("title", "完成情况");
                } else {
                    c.put("title", "评语");
                }
                c.put("dataIndex", "desc_" + colIndex);
                c.put("dataEditableIndex", "editable_desc_" + colIndex);
                c.put("width", 150);
                c.put("notExist", false);
                c.put("sorterEnable", false);
                c.put("sorter", false);
                c.put("children", null);
                c.put("attachment", false);
                children.add(c);
            }
            {
                Map<String, Object> c = new HashMap<>();
                c.put("title", userName + "附件");
                c.put("dataIndex", "attachments_" + colIndex);
                c.put("dataEditableIndex", "editable_attachments_" + colIndex);
                c.put("width", 120);
                c.put("notExist", false);
                c.put("sorterEnable", false);
                c.put("sorter", false);
                c.put("children", null);
                c.put("attachment", true);
                children.add(c);
            }
            Map<String, Object> parent = new HashMap<>();
            parent.put("title", nodeTitle + (userName.isEmpty() ? "" : ("(" + userName + ")")) + (nodeWeight.isEmpty() ? "" : ("(权重：" + nodeWeight + ")")));
            parent.put("dataIndex", "");
            parent.put("dataEditableIndex", "");
            parent.put("width", null);
            parent.put("notExist", false);
            parent.put("sorterEnable", false);
            parent.put("sorter", false);
            parent.put("children", children);
            parent.put("attachment", false);
            titleList.add(parent);
            colIndex++;
        }

        // ========== 4. 组装detailList ==========
        List<Map<String, Object>> detailList = new ArrayList<>();
        
        // 按分类ID组织数据，先按照分类ID进行排序
        List<Long> sortedCategoryIds = new ArrayList<>(categoryIndicatorMap.keySet());
        Collections.sort(sortedCategoryIds);
        
        // 计算每个分类下有多少指标，用于设置rowspan
        Map<Long, Integer> categoryRowspanMap = new HashMap<>();
        for (Long categoryId : sortedCategoryIds) {
            List<Long> indicatorIds = categoryIndicatorMap.get(categoryId);
            categoryRowspanMap.put(categoryId, indicatorIds.size());
        }
        
        for (Long categoryId : sortedCategoryIds) {
            // 获取该分类下的所有指标
            List<Long> indicatorIds = categoryIndicatorMap.get(categoryId);
            int rowspan = categoryRowspanMap.get(categoryId);
            
            // 为每个指标创建一行
            for (int i = 0; i < indicatorIds.size(); i++) {
                Long weightId = indicatorIds.get(i);
                IndicatorRowBase base = indicatorBaseMap.get(weightId);
                Map<String, Object> row = new HashMap<>();
                
                // 获取分类名称
                String categoryName = base.categoryName;
                
                // 只在该分类的第一行显示分类名称
                if (i == 0) {
                    row.put("categoryName", categoryName);
                    row.put("categoryRowspan", rowspan); // 设置合并单元格的行数
                    row.put("isFirstCategoryRow", true); // 标记为分类的第一行
                } else {
                    row.put("categoryName", categoryName);
                    row.put("isFirstCategoryRow", false);
                }
                
                row.put("indicatorName", base.indicatorName != null ? base.indicatorName : "");
                row.put("weightValue", base.weightValue != null ? base.weightValue : "");
                row.put("description", base.description != null ? base.description : "");
                row.put("weightId", base.weightId != null ? base.weightId : "");
                row.put("categoryId", categoryId);
                row.put("scoreMax", base.scoreMax != null ? base.scoreMax : "");
                row.put("scoreMin", base.scoreMin != null ? base.scoreMin : "");
                row.put("categoryWeightValue", base.categoryWeightValue != null ? base.categoryWeightValue : "");
                
                // 标记是否为当前节点可编辑的指标
                boolean isCurrentEditable = currentEditableWeightIds.contains(weightId);
                row.put("isEditable", isCurrentEditable);
                row.put("isCategory", false);
                
                // 添加样式和层级信息
                row.put("style", "indicator");
                row.put("parentCategory", categoryId);
                row.put("level", 0); // 不再使用层级缩进
                
                int nodeColIndex = 1;
                for (int j = 0; j < nodeList.size(); j++) {
                    Map<String, Object> node = nodeList.get(j);
                    // 查找该节点下该权重ID的评分等
                    KpiUserKpiDetailIndicatorCommentVo commentVo = null;
                    
                    // 从indicatorTemplatesWeightVoList获取数据
                    List<KpiIndicatorTemplatesWeightVo> categoryList = (List<KpiIndicatorTemplatesWeightVo>) node.get("indicatorTemplatesWeightVoList");
                    if (categoryList != null) {
                        for (KpiIndicatorTemplatesWeightVo category : categoryList) {
                            if (category.getIndicatorTemplatesWeightVoList() != null) {
                                for (KpiIndicatorTemplatesWeightVo indicator : category.getIndicatorTemplatesWeightVoList()) {
                                    if (indicator != null && indicator.getId() != null && indicator.getId().equals(weightId)) {
                                        commentVo = indicator.getUserKpiDetailIndicatorCommentVo();
                                        break;
                                    }
                                }
                                if (commentVo != null) break;
                            }
                        }
                    }
                    
                    // 添加数据值
                    row.put("score_" + nodeColIndex, commentVo != null ? commentVo.getScore() : null);
                    row.put("desc_" + nodeColIndex, commentVo != null ? commentVo.getCompleteDescription() : null);
                    row.put("attachments_" + nodeColIndex, commentVo != null && commentVo.getAttachments() != null ? JacksonUtil.jsonToList(commentVo.getAttachments(), String.class) : new ArrayList<>());

                    KpiCommentUserKpiDetailVo commentUserKpiDetailVoIn = (KpiCommentUserKpiDetailVo)node.get("userKpiDetailVo");
                    KpiUserKpiDetailStatusEnum detailStatus = commentUserKpiDetailVoIn.getStatus();
                    if(KpiUserKpiDetailStatusEnum.REVIEW.equals(detailStatus) || KpiUserKpiDetailStatusEnum.USER_DISAGREE.equals(detailStatus)
                        || KpiUserKpiDetailStatusEnum.TO_BE_USER_CONFIRM.equals(detailStatus)){
                        isCurrentEditable = false;
                    }

                    // 添加编辑标记 - 只有当前节点的最后一列(对应历史+当前的顺序)且在当前可编辑指标中才可编辑
                    boolean isEditable = (nodeColIndex == nodeList.size()) && isCurrentEditable;
                    row.put("editable_score_" + nodeColIndex, isEditable);
                    row.put("editable_desc_" + nodeColIndex, isEditable);
                    row.put("editable_attachments_" + nodeColIndex, isEditable);
                    
                    nodeColIndex++;
                }
                detailList.add(row);
            }
        }

        // ========== 5. 组装footList ==========
        List<String> footList = new ArrayList<>();
        for (int i = 0; i < nodeList.size(); i++) {
            Map<String, Object> node = nodeList.get(i);
            KpiCommentUserKpiDetailVo commentUserKpiDetailVoIn = (KpiCommentUserKpiDetailVo) node.get("userKpiDetailVo");
            String userName = nodeUserNameList.get(i);
            String nodeTitle = nodeTitleList.get(i);
            String comment = commentUserKpiDetailVoIn.getComment();
            footList.add(userName + "(" + nodeTitle + ")" + (comment != null ? comment : "-"));
        }

        // ========== 6. set到KpiCommentVo ==========
        ScoreTableVoByPerson scoreTableVoByPerson = new ScoreTableVoByPerson();
        scoreTableVoByPerson.setTitleList(titleList);
        scoreTableVoByPerson.setDetailList(detailList);
        scoreTableVoByPerson.setFootList(footList);
        kpiCommentVo.setScoreTableVoByPerson(scoreTableVoByPerson);
    }

    private List<KpiIndicatorTemplatesWeightSnapshotVo> makeVoTemplateData(List<RKpiIndicatorTemplatesWeightSnapshot> indicatorTemplatesWeightSnapshotList, Map<Long, KpiUserKpiDetailIndicatorCommentVo> userKpiDetailIndicatorCommentVoMap) {
        List<KpiIndicatorTemplatesWeightSnapshotVo> categoryWeightSnapshotList = new ArrayList<>();
        // 取出分类权重
        List<RKpiIndicatorTemplatesWeightSnapshot> categoryWeightList = indicatorTemplatesWeightSnapshotList.stream().filter(indicatorTemplatesWeight -> indicatorTemplatesWeight.getWeightType() == KpiWeightTypeEnum.INDICATOR_CATEGORY).toList();
        // 取出指标权重
        List<RKpiIndicatorTemplatesWeightSnapshot> indicatorWeightList = indicatorTemplatesWeightSnapshotList.stream().filter(indicatorTemplatesWeight -> indicatorTemplatesWeight.getWeightType() == KpiWeightTypeEnum.INDICATOR_DETAIL).toList();
        // 指标权重按照分类id进行分组
        Map<Long, List<RKpiIndicatorTemplatesWeightSnapshot>> indicatorWeightMap = indicatorWeightList.stream().collect(Collectors.groupingBy(RKpiIndicatorTemplatesWeightSnapshot::getCategoryId));
        categoryWeightList.forEach(categoryWeight -> {
            // 分类数据组装
            KpiIndicatorTemplatesWeightSnapshotVo categoryWeightSnapshot = new KpiIndicatorTemplatesWeightSnapshotVo();
            BeanUtil.copyProperties(categoryWeight, categoryWeightSnapshot);
            categoryWeightSnapshotList.add(categoryWeightSnapshot);

            // 指标数据组装
            List<RKpiIndicatorTemplatesWeightSnapshot> indicatorWeightListIn = indicatorWeightMap.get(categoryWeight.getId());
            if(CollectionUtil.isNotEmpty(indicatorWeightListIn)){
                List<KpiIndicatorTemplatesWeightSnapshotVo> indicatorWeightSnapshotList = new ArrayList<>();
                indicatorWeightListIn.forEach(indicatorWeight -> {
                    KpiIndicatorTemplatesWeightSnapshotVo indicatorWeightSnapshot = new KpiIndicatorTemplatesWeightSnapshotVo();
                    BeanUtil.copyProperties(indicatorWeight, indicatorWeightSnapshot);
                    indicatorWeightSnapshotList.add(indicatorWeightSnapshot);
                    // 指标评价信息
                    indicatorWeightSnapshot.setUserKpiDetailIndicatorCommentVo(userKpiDetailIndicatorCommentVoMap.get(indicatorWeight.getId()));
                });
                categoryWeightSnapshot.setIndicatorTemplatesWeightSnapshotVoList(indicatorWeightSnapshotList);
            } else {
                categoryWeightSnapshot.setIndicatorTemplatesWeightSnapshotVoList(Collections.emptyList());
            }
        });
        return categoryWeightSnapshotList;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> submit(KpiUserCommentDTO kpiUserCommentDTO) {

        // 自校验
        kpiUserCommentDTO.valid();

        KpiUserKpiDetailStatusEnum status = kpiUserCommentDTO.getStatus();

        // 查询userKpiDetail是否存在
        RUserKpiDetail userKpiDetailOld = this.lambdaQuery().eq(RUserKpiDetail::getId, kpiUserCommentDTO.getId()).one();
        if(userKpiDetailOld == null){
            throw new InvalidParamException("用户绩效考核详情不存在，请联系管理员！");
        }

/*        // 如果sort不是1，抛出异常
        if(userKpiDetailOld.getKpiProcessNodeSort() != 1){
            throw new InvalidParamException("当前操作只适合自己评价，请联系管理员！");
        }*/

        // 检查是否有权限评价
        Long assigneeUserId = userKpiDetailOld.getAssigneeUserId();
        // 如果指定用户为空，就是非法操作
        if(Objects.isNull(assigneeUserId)){
            throw new InvalidParamException("非法操作！");
        }
        if(!SpaceFusionStpUtil.getLoginId().equals(assigneeUserId)){
            throw new InvalidParamException("您没有权限评价！");
        }

        // 校验原来的状态
        KpiUserKpiDetailStatusEnum oldStatus = userKpiDetailOld.getStatus();
        // 如果原来的是已评估，则不能再次评估或者变成草稿
        if(oldStatus.equals(KpiUserKpiDetailStatusEnum.EVALUATED)){
           throw new InvalidParamException("用户绩效考核详情已评估，不能再次评估！");
        }

        // 获取总评记录
        BUserKpi userKpiOld = userKpiService.lambdaQuery().eq(BUserKpi::getId, userKpiDetailOld.getUserKpiId()).one();
        // 是否存在
        if(userKpiOld == null){
            throw new InvalidParamException("用户绩效考核不存在，请联系管理员！");
        }

        // 获取计划信息
        BKpiExaminePlan kpiExaminePlan = kpiExaminePlanService.lambdaQuery().eq(BKpiExaminePlan::getId, userKpiOld.getKpiPlanId()).one();
        if(kpiExaminePlan == null){
            throw new InvalidParamException("用户绩效考核计划不存在，请联系管理员！");
        }

        // 如果计划已经归档，则不能再提交
        if(kpiExaminePlan.getPushStatus().equals(KpiExaminePlanStatusEnum.ARCHIVE)){
            throw new InvalidParamException("用户绩效考核计划已经归档，不能再提交！");
        }

        // 获取模板信息
        BKpiIndicatorTemplate kpiIndicatorTemplate = kpiIndicatorTemplateService.lambdaQuery().eq(BKpiIndicatorTemplate::getId, userKpiDetailOld.getIndicatorTemplateId()).one();
        if(kpiIndicatorTemplate == null){
            throw new InvalidParamException("用户绩效考核模板不存在，请联系管理员！");
        }

        // 根据planId查List
        List<BKpiExamineProcess> kpiExamineProcessList = kpiExamineProcessService.lambdaQuery().eq(BKpiExamineProcess::getExamPlanId, kpiExaminePlan.getId()).list();
        if(CollectionUtil.isEmpty(kpiExamineProcessList)){
            throw new InvalidParamException("用户绩效考核计划流程不存在1，请联系管理员！");
        }

        // 找到process
//        BKpiExamineProcess kpiExamineProcess = kpiExamineProcessService.lambdaQuery().eq(BKpiExamineProcess::getId, userKpiDetailOld.getKpiProcessId()).one();
        Optional<BKpiExamineProcess> kpiExamineProcessFirstOptional = kpiExamineProcessList.stream().filter(process -> process.getId().equals(userKpiDetailOld.getKpiProcessId())).findFirst();
        if(!kpiExamineProcessFirstOptional.isPresent()){
            throw new InvalidParamException("用户绩效考核计划流程不存在2，请联系管理员！");
        }
        BKpiExamineProcess kpiExamineProcess = kpiExamineProcessFirstOptional.get();

        // 获取用户钉钉id
        CommonResponse<Map<Long, UserBasicInfoVo>> userMapResp = spaceFusionBasicFeignService.userBasicMap();
        Map<Long, UserBasicInfoVo> userMap = userMapResp.getInfo();

        // 查出所有节点
        List<RUserKpiDetail> userKpiDetailList = this.lambdaQuery().eq(RUserKpiDetail::getUserKpiId, userKpiDetailOld.getUserKpiId()).list();
        // 获取最大排序序号
        int maxSort = userKpiDetailList.stream().mapToInt(RUserKpiDetail::getKpiProcessNodeSort).max().orElse(0);
        Integer currentSort = userKpiDetailOld.getKpiProcessNodeSort();
        // 判断是否为最后一个节点
        boolean isLastNode = currentSort.equals(maxSort);
        // 下一个节点
        Integer nextSort = isLastNode ? null : currentSort + 1;
        RUserKpiDetail nextUserKpiDetail = null;
        Long parentId = null;
        if(KpiUserKpiDetailStatusEnum.EVALUATED.equals(status) && !isLastNode){
            // 获取下一个节点
            nextUserKpiDetail = userKpiDetailList.stream().filter(userKpiDetail -> userKpiDetail.getKpiProcessNodeSort().equals(nextSort)).findFirst().orElse(null);
            if(nextUserKpiDetail == null){
                throw new InvalidParamException("无法自动指定上级评分人1，请联系管理员！");
            }
            // 获取下一节点的process
            Optional<BKpiExamineProcess> nextKpiExamineProcessOptional = kpiExamineProcessList.stream().filter(process -> process.getSort().equals(nextSort)).findFirst();
            if(!nextKpiExamineProcessOptional.isPresent()){
                throw new InvalidParamException("无法自动指定上级评分人2，请联系管理员！");
            }
            BKpiExamineProcess nextKpiExamineProcess = nextKpiExamineProcessOptional.get();
            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            // 获取当前被评价人信息
            UserBasicInfoVo nextUserBasicInfoVo = userBasicInfoVoMap.get(userKpiDetailOld.getAssigneeUserId());
            // 根据nodeType判断是用什么方式
            switch (nextKpiExamineProcess.getNodeType()){
                case SELF_EVALUATION:
                    throw new InvalidParamException("下一层节点指定类型有误！，请联系管理员！");
                case SUPERVISOR_EVALUATION:
                    // 获取上级id
                    parentId = nextUserBasicInfoVo.getParentId();
                    if(parentId == null){
                        throw new InvalidParamException("无法自动指定行政上级评分人，请联系管理员！");
                    }
                    break;
                case BUS_SUPERVISOR_EVALUATION:
                    // 获取上级bu id
                    parentId = nextUserBasicInfoVo.getBuParentId();
                    if(parentId == null){
                        throw new InvalidParamException("无法自动指定业务上级评分人，请联系管理员！");
                    }
                    break;
                    case ASSESS_USER_ID:
                        parentId = nextKpiExamineProcess.getAssessUserId();
                        if(parentId == null){
                            throw new InvalidParamException("无法自动指定指定负责人，请联系管理员！");
                        }
                    break;
                default:
                    throw new InvalidParamException("无法自动指定上级评分人，指定类型异常，请联系管理员！");
            }
        }



        List<KpiUserCommentWeightDTO> commentWeightList = kpiUserCommentDTO.getCommentWeightList();

        // 自校验
        commentWeightList.forEach(commentWeight -> commentWeight.valid());

        // 校验所有权重
        Long indicatorTemplateId = userKpiDetailOld.getIndicatorTemplateId();
        List<RKpiIndicatorTemplatesWeight> indicatorTemplatesWeightList = kpiIndicatorTemplatesWeightService.lambdaQuery().eq(RKpiIndicatorTemplatesWeight::getTemplateId, indicatorTemplateId).eq(RKpiIndicatorTemplatesWeight::getDelFlag, DeleteFlagEnum.NORMAL).list();
        if(CollectionUtil.isEmpty(indicatorTemplatesWeightList)){
            throw new InvalidParamException("用户对应模板绩效指标不存在，请联系管理员！");
        }
        // 校验每个KpiUserCommentWeightDTO的templatesWeightId是否和模板权重idList一致
        if(!indicatorTemplatesWeightList.stream().map(RKpiIndicatorTemplatesWeight::getId).toList()
                .containsAll(commentWeightList.stream().map(KpiUserCommentWeightDTO::getTemplatesWeightId).toList())){
            throw new InvalidParamException("用户对应模板绩效指标未全匹配，请联系管理员！");
        }
        // 数量不一致
        if(indicatorTemplatesWeightList.size() != commentWeightList.size()){
            throw new InvalidParamException("用户对应模板绩效指标数量与提交不一致，请联系管理员！");
        }

        // 模板idList
//        List<Long> templatesWeightIdList = commentWeightList.stream().map(KpiUserCommentWeightDTO::getTemplatesWeightId).toList();
        List<RKpiIndicatorTemplatesWeight> templatesWeightList = indicatorTemplatesWeightList;
        // 获取所有的指标分类
        List<RKpiIndicatorTemplatesWeight> categoryList = templatesWeightList.stream().filter(templatesWeight -> templatesWeight.getWeightType().equals(KpiWeightTypeEnum.INDICATOR_CATEGORY)).toList();
        // 转成id 对象Map
        Map<Long, RKpiIndicatorTemplatesWeight> templatesWeightCategoryMap = categoryList.stream().collect(Collectors.toMap(RKpiIndicatorTemplatesWeight::getId, templatesWeight -> templatesWeight));
        // 获取所有的详细指标
        List<RKpiIndicatorTemplatesWeight> indicatorList = templatesWeightList.stream().filter(templatesWeight -> templatesWeight.getWeightType().equals(KpiWeightTypeEnum.INDICATOR_DETAIL)).toList();
        // 转成id 对象Map
        Map<Long, RKpiIndicatorTemplatesWeight> templatesWeightIndicatorMap = templatesWeightList.stream().collect(Collectors.toMap(RKpiIndicatorTemplatesWeight::getId, templatesWeight -> templatesWeight));


        // 用于组装快照数据
        // 获取分类的id List
        List<Long> categoryAllIdList = templatesWeightList.stream().filter(indicatorTemplatesWeight -> indicatorTemplatesWeight.getWeightType() == KpiWeightTypeEnum.INDICATOR_CATEGORY).map(RKpiIndicatorTemplatesWeight::getRefId).distinct().toList();
        // 获取指标的id List
        List<Long> indicatorAllIdList = templatesWeightList.stream().filter(indicatorTemplatesWeight -> indicatorTemplatesWeight.getWeightType() == KpiWeightTypeEnum.INDICATOR_DETAIL).map(RKpiIndicatorTemplatesWeight::getRefId).distinct().toList();
        // 获取分类数据
        List<BLevelDict> levelDictList = levelDictService.lambdaQuery().in(BLevelDict::getId, categoryAllIdList).list();
        // 转成id 对象Map
        Map<Long, BLevelDict> levelDictMap = levelDictList.stream().collect(Collectors.toMap(BLevelDict::getId, levelDict -> levelDict));
        // 获取指标数据
        List<BKpiIndicator> kpiIndicatorTemplateList = kpiIndicatorService.lambdaQuery().in(BKpiIndicator::getId, indicatorAllIdList).list();
        // 转成id 对象Map
        Map<Long, BKpiIndicator> kpiIndicatorMap = kpiIndicatorTemplateList.stream().collect(Collectors.toMap(BKpiIndicator::getId, x -> x));

        // 如果是提交
        String kpiGradeJson = null;
        if(status.equals(KpiUserKpiDetailStatusEnum.EVALUATED)){
            kpiGradeJson = customDictService.getValue("KPI_GRADE");
            if(StrUtil.isBlank(kpiGradeJson)){
                throw new InvalidParamException("请联系管理员，配置KPI等级！");
            }
        }

        // 循环计算详细指标的权重
        List<RUserKpiDetailIndicatorComment> indicatorCommentList = new ArrayList<>();
        // 总分
        BigDecimal totalScore = BigDecimal.ZERO;
        // 快照
//        List<RKpiIndicatorTemplatesWeightSnapshot> indicatorTemplatesWeightSnapshotList = new ArrayList<>();
        for (KpiUserCommentWeightDTO commentWeightDTO : commentWeightList) {
            RKpiIndicatorTemplatesWeight indicatorTemplatesWeight = templatesWeightIndicatorMap.get(commentWeightDTO.getTemplatesWeightId());
            if(Objects.isNull(indicatorTemplatesWeight)){
                throw new InvalidParamException("用户对应模板绩效指标不存在2，请联系管理员！id:" + commentWeightDTO.getTemplatesWeightId());
            }
            Long indicatorCommentId = null;
            if(KpiWeightTypeEnum.INDICATOR_DETAIL.equals(indicatorTemplatesWeight.getWeightType())){
                RUserKpiDetailIndicatorComment indicatorComment = new RUserKpiDetailIndicatorComment();

                // 都是新增，因为先删除再新增
                indicatorComment.setId(IdUtil.getSnowflakeNextId());

                indicatorCommentId = indicatorComment.getId();
                indicatorComment.setTemplateId(indicatorTemplatesWeight.getTemplateId());
                indicatorComment.setTemplatesWeightId(indicatorTemplatesWeight.getId());
                indicatorComment.setScore(commentWeightDTO.getScore().intValue());
                indicatorComment.setCompleteDescription(commentWeightDTO.getCompleteDescription());
                List<String> attachmentList = commentWeightDTO.getAttachmentList();
                if(CollectionUtil.isNotEmpty(attachmentList)){
                    indicatorComment.setAttachments(JacksonUtil.toJsonString(attachmentList));
                } else {
                    indicatorComment.setAttachments(JacksonUtil.toJsonString(new ArrayList<>()));
                }
                indicatorComment.setUserKpiDetailId(kpiUserCommentDTO.getId());
                indicatorComment.setUserKpiId(userKpiDetailOld.getUserKpiId());
                indicatorCommentList.add(indicatorComment);

                BKpiIndicator bKpiIndicatorIn = kpiIndicatorMap.get(indicatorTemplatesWeight.getRefId());
                Integer scoreMax = bKpiIndicatorIn.getScoreMax();
                Integer scoreMin = bKpiIndicatorIn.getScoreMin();
                String bKpiIndicatorInName = bKpiIndicatorIn.getName();

                // 计算总分
                BigDecimal score = commentWeightDTO.getScore();

                // 先校验必须在范围内
                if(score.compareTo(BigDecimal.valueOf(scoreMin)) < 0 || score.compareTo(BigDecimal.valueOf(scoreMax)) > 0){
                    throw new InvalidParamException(bKpiIndicatorInName + "，指标评分必须在" + scoreMin + "~" + scoreMax + "之间");
                }

                Long categoryId = indicatorTemplatesWeight.getCategoryId();
                RKpiIndicatorTemplatesWeight categoryIn = templatesWeightCategoryMap.get(categoryId);

                KpiScoreCalcTypeEnum scoringMethod = kpiIndicatorTemplate.getScoringMethod();
                BigDecimal HUNDRED = BigDecimal.valueOf(100);
                if(KpiScoreCalcTypeEnum.PURE_SUM.equals(scoringMethod)){
                    // PURE_SUM 0: Sum(指标分数)，默认方式，不显示权重设置
                    totalScore = totalScore.add(score);
                } else if(KpiScoreCalcTypeEnum.INDEX_WEIGHTED_SUM.equals(scoringMethod)){
                    // INDEX_WEIGHTED_SUM 1: Sum(指标分数 * 指标权重)，显示指标权重设置
                    BigDecimal weighted = indicatorTemplatesWeight.getWeightValue()
                            .divide(HUNDRED);
                    totalScore = totalScore.add(score.multiply(weighted));
                } else if(KpiScoreCalcTypeEnum.CATEGORY_WEIGHTED_SUM.equals(scoringMethod)){
                    // CATEGORY_WEIGHTED_SUM 2:  Sum(指标分数 * 指标所在分类权重)，显示分类权重设置
                    BigDecimal categoryWeight = categoryIn.getWeightValue()
                            .divide(HUNDRED);
                    totalScore = totalScore.add(score.multiply(categoryWeight));
                } else if(KpiScoreCalcTypeEnum.FULL_WEIGHTED_SUM.equals(scoringMethod)){
                    // FULL_WEIGHTED_SUM 3: Sum(指标分数 * 指标权重 * 指标所在分类权重)，显示分类权重设置
                    BigDecimal indicatorWeight = indicatorTemplatesWeight.getWeightValue()
                            .divide(HUNDRED);
                    BigDecimal categoryWeight = categoryIn.getWeightValue()
                            .divide(HUNDRED);
                    totalScore =totalScore.add(score.multiply(indicatorWeight).multiply(categoryWeight));
                } else {
                    throw new InvalidParamException("未知的指标计算方式！");
                }
            }

            // 提交的情况，需要组装快照数据
/*            if(KpiUserKpiDetailStatusEnum.EVALUATED.equals(status)){
                RKpiIndicatorTemplatesWeightSnapshot indicatorTemplatesWeightSnapshot = new RKpiIndicatorTemplatesWeightSnapshot();
                indicatorTemplatesWeightSnapshot.setBusUserKpiDetailId(kpiUserCommentDTO.getId());

                BeanUtil.copyProperties(indicatorTemplatesWeight, indicatorTemplatesWeightSnapshot);
                if(indicatorTemplatesWeight.getWeightType() == KpiWeightTypeEnum.INDICATOR_CATEGORY){
                    BLevelDict bLevelDict = levelDictMap.get(indicatorTemplatesWeight.getRefId());
                    indicatorTemplatesWeightSnapshot.setBusWeightName(bLevelDict.getName());
                    indicatorTemplatesWeightSnapshot.setBusWeightDescription(bLevelDict.getDescription());
                }
                if(indicatorTemplatesWeight.getWeightType() == KpiWeightTypeEnum.INDICATOR_DETAIL){
                    BKpiIndicator bKpiIndicator = kpiIndicatorMap.get(indicatorTemplatesWeight.getRefId());
                    indicatorTemplatesWeightSnapshot.setBusWeightName(bKpiIndicator.getName());
                    indicatorTemplatesWeightSnapshot.setBusWeightDescription(bKpiIndicator.getDescription());
                    // 只有指标有，分类没有
                    indicatorTemplatesWeightSnapshot.setBusUserKpiDetailIndicatorCommentId(indicatorCommentId);
                }
                indicatorTemplatesWeightSnapshot.setBusUserKpiId(userKpiDetailOld.getUserKpiId());
                indicatorTemplatesWeightSnapshotList.add(indicatorTemplatesWeightSnapshot);
            }*/
        }

        if(Objects.nonNull(kpiIndicatorTemplate.getConversionFactor()) && kpiIndicatorTemplate.getConversionFactor().compareTo(BigDecimal.ZERO) > 0){
            totalScore = totalScore.multiply(kpiIndicatorTemplate.getConversionFactor());
        }
        totalScore = totalScore.setScale(0, RoundingMode.DOWN);

/*        BigDecimal processWeight = kpiExamineProcess.getWeight().divide(BigDecimal.valueOf(100));
        totalScore = totalScore.multiply(processWeight).setScale(0, RoundingMode.DOWN);*/

        // 如果是试算，到这里就返回
        if(kpiUserCommentDTO.getSubmitType() == KpiCommentSubmitTypeEnum.TEST_CALC){
            return CommonResponse.success(totalScore);
        }

        // 提交的情况
        if(KpiUserKpiDetailStatusEnum.EVALUATED.equals(status) || KpiUserKpiDetailStatusEnum.DRAFT.equals(status)){
            // 先删除老法人评分数据，再新增
            userKpiDetailIndicatorCommentService.lambdaUpdate().eq(RUserKpiDetailIndicatorComment::getUserKpiDetailId, kpiUserCommentDTO.getId()).remove();


            // 保存评分数据
            boolean saveBatch = userKpiDetailIndicatorCommentService.saveBatch(indicatorCommentList);
            if(!saveBatch){
                throw new InvalidParamException("保存评分数据失败2");
            }
            // 更新当前记录数据
            RUserKpiDetail userKpiDetail = new RUserKpiDetail();
            userKpiDetail.setId(kpiUserCommentDTO.getId());
            userKpiDetail.setScore(totalScore.intValue());

            // 最后一次节点的话，已评估，自动变成待复核，待计划负责人复核
            if(isLastNode && KpiUserKpiDetailStatusEnum.EVALUATED.equals(status)) {
                userKpiDetail.setStatus(KpiUserKpiDetailStatusEnum.REVIEW);
            } else {
                userKpiDetail.setStatus(status);
            }
            userKpiDetail.setComment(kpiUserCommentDTO.getComment());
            userKpiDetail.setHandleAt(LocalDateTime.now());
            userKpiDetail.setHandleBy(SpaceFusionStpUtil.getLoginId());
            List<String> attachmentList = kpiUserCommentDTO.getAttachmentList();
            if(CollectionUtil.isNotEmpty(attachmentList)){
                userKpiDetail.setAttachments(JacksonUtil.toJsonString(attachmentList));
            } else {
                userKpiDetail.setAttachments(JacksonUtil.toJsonString(new ArrayList<>()));
            }
            boolean update = this.lambdaUpdate().eq(RUserKpiDetail::getId, kpiUserCommentDTO.getId())
                    .in(RUserKpiDetail::getStatus, KpiUserKpiDetailStatusEnum.DRAFT, KpiUserKpiDetailStatusEnum.INIT).update(userKpiDetail);
            if(!update){
                throw new InvalidParamException("更新总分数据失败");
            }
        }
        if(KpiUserKpiDetailStatusEnum.EVALUATED.equals(status)){
            if (!isLastNode) {
                // 指定下一个节点的人
                boolean update = this.lambdaUpdate().eq(RUserKpiDetail::getId, nextUserKpiDetail.getId()).set(RUserKpiDetail::getAssigneeUserId, parentId).update();
                if(!update){
                    throw new InvalidParamException("指定下一个节点失败");
                }
            }

            // 最后一个节点
            if(isLastNode) {
                // 去掉当前评价数据
                List<RUserKpiDetail> userKpiDetailNotCurrentList = userKpiDetailList.stream().filter(userKpiDetail -> !userKpiDetail.getId().equals(kpiUserCommentDTO.getId())).toList();
                // 全部分数分别成以对应节点权重再相加
//                BigDecimal totalScoreBefore = userKpiDetailNotCurrentList.stream().map(rUserKpiDetail -> BigDecimal.valueOf(rUserKpiDetail.getScore())).reduce(BigDecimal.ZERO, BigDecimal::add);

                BigDecimal totalScoreBefore = BigDecimal.ZERO;
                for(RUserKpiDetail rUserKpiDetailIn : userKpiDetailNotCurrentList){
                    Optional<BKpiExamineProcess> kpiExamineProcessFirstOptionalNotCurrent = kpiExamineProcessList.stream().filter(process -> process.getId().equals(rUserKpiDetailIn.getKpiProcessId())).findFirst();
                    if(!kpiExamineProcessFirstOptionalNotCurrent.isPresent()){
                        throw new InvalidParamException("用户绩效考核计划流程不存在NotCurrent，请联系管理员！userKpiDetailId：" + rUserKpiDetailIn.getId());
                    }
                    BKpiExamineProcess kpiExamineProcessNotCurrent = kpiExamineProcessFirstOptionalNotCurrent.get();
                    totalScoreBefore = totalScoreBefore.add(BigDecimal.valueOf(rUserKpiDetailIn.getScore()).multiply(kpiExamineProcessNotCurrent.getWeight().divide(BigDecimal.valueOf(100))));
                }


                // 这一次的需要乘以节点权重
                BigDecimal processWeight = kpiExamineProcess.getWeight().divide(BigDecimal.valueOf(100));
                totalScore = totalScore.multiply(processWeight);
                totalScore = totalScore.add(totalScoreBefore).setScale(0, RoundingMode.DOWN);

                // 更新总分和评级
                String gradeNameByScore = KpiGradeScaleDTO.getGradeNameByScore(kpiGradeJson, totalScore);
                boolean update = userKpiService.lambdaUpdate().eq(BUserKpi::getId, userKpiOld.getId())
                        .set(BUserKpi::getScore, totalScore.intValue())
                        .set(BUserKpi::getLevel, gradeNameByScore)
                        .update();
                if (!update) {
                    throw new InvalidParamException("更新总分和评级失败");
                }
            }

            // 先删除所有快照数据
//            kpiIndicatorTemplatesWeightSnapshotService.lambdaUpdate().eq(RKpiIndicatorTemplatesWeightSnapshot::getUserKpiDetailId, kpiUserCommentDTO.getId()).remove();

            // 保存快照数据
/*            boolean saveBatch = kpiIndicatorTemplatesWeightSnapshotService.saveBatch(indicatorTemplatesWeightSnapshotList);
            if(!saveBatch){
                throw new InvalidParamException("保存快照数据失败");
            }*/

            if(!isLastNode) {
                final RUserKpiDetail finalNextUserKpiDetail = nextUserKpiDetail;
                finalNextUserKpiDetail.setAssigneeUserId(parentId);
                // 异步发送卡片消息
                VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                    if (!isLastNode) {
                        userKpiService.sendKpiNotifyCard(kpiExaminePlan, Arrays.asList(finalNextUserKpiDetail), userMap, KpiSendKpiNotifyCardTypeEnum.EVALUATE_CARD);
                    }
                });
            }
        }
        return CommonResponse.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> withdraw(Long id) {
        // 查询数据
        RUserKpiDetail userKpiDetailOld = this.lambdaQuery().eq(RUserKpiDetail::getId, id).one();
        if(Objects.isNull(userKpiDetailOld)){
            throw new InvalidParamException("数据不存在");
        }
        // 只有以已评估才能撤回
        if(!KpiUserKpiDetailStatusEnum.EVALUATED.equals(userKpiDetailOld.getStatus())
            && !KpiUserKpiDetailStatusEnum.REVIEW.equals(userKpiDetailOld.getStatus())
            && !KpiUserKpiDetailStatusEnum.TO_BE_USER_CONFIRM.equals(userKpiDetailOld.getStatus())
            && !KpiUserKpiDetailStatusEnum.USER_DISAGREE.equals(userKpiDetailOld.getStatus())){
            throw new InvalidParamException("只有已评估、待复核、待被评人确认、被评人有异议才能撤回");
        }
        // 只有自己才能撤回
        if(!SpaceFusionStpUtil.getLoginId().equals(userKpiDetailOld.getAssigneeUserId())){
            throw new InvalidParamException("没有撤回权限，请联系评分人撤回！");
        }
        List<RUserKpiDetail> userKpiDetailList = this.lambdaQuery().eq(RUserKpiDetail::getUserKpiId, userKpiDetailOld.getUserKpiId()).list();
        // 获取最大排序序号
        int maxSort = userKpiDetailList.stream().mapToInt(RUserKpiDetail::getKpiProcessNodeSort).max().orElse(0);
        Integer currentSort = userKpiDetailOld.getKpiProcessNodeSort();
        // 判断是否为最后一个节点
        boolean isLastNode = currentSort.equals(maxSort);

        BUserKpi userKpiOld = userKpiService.lambdaQuery().eq(BUserKpi::getId, userKpiDetailOld.getUserKpiId()).one();

        // 查询计划
        BKpiExaminePlan kpiExaminePlan = kpiExaminePlanService.lambdaQuery().eq(BKpiExaminePlan::getId, userKpiOld.getKpiPlanId()).one();
        if(Objects.isNull(kpiExaminePlan)){
            throw new InvalidParamException("计划不存在");
        }
        // 如果已经归档，则不能撤回
        if(KpiExaminePlanStatusEnum.ARCHIVE.equals(kpiExaminePlan.getPushStatus())){
            throw new InvalidParamException("计划已归档，不能撤回");
        }

        List<Long> needWithdrawUserKpiDetailIdList = new ArrayList<>();
        if(!isLastNode){
            // 需要判断所有上级是否已评价，评价了的才能撤回
            List<RUserKpiDetail> userKpiDetailListParent = userKpiDetailList.stream().filter(userKpiDetail -> userKpiDetail.getKpiProcessNodeSort() > currentSort).toList();
            List<Long> parentUserKpiDetailIdList = userKpiDetailListParent.stream().filter(userKpiDetail ->
                    KpiUserKpiDetailStatusEnum.EVALUATED.equals(userKpiDetail.getStatus())
                            || KpiUserKpiDetailStatusEnum.REVIEW.equals(userKpiDetail.getStatus())
                            || KpiUserKpiDetailStatusEnum.TO_BE_USER_CONFIRM.equals(userKpiDetail.getStatus())
                            || KpiUserKpiDetailStatusEnum.USER_DISAGREE.equals(userKpiDetail.getStatus())).map(RUserKpiDetail::getId).toList();
            if(CollectionUtil.isNotEmpty(parentUserKpiDetailIdList)){
                needWithdrawUserKpiDetailIdList.addAll(parentUserKpiDetailIdList);
            }
        }

        // 先撤回自己
        boolean updateCurrent = this.lambdaUpdate().eq(RUserKpiDetail::getId, id)
                .in(RUserKpiDetail::getStatus, Arrays.asList(KpiUserKpiDetailStatusEnum.EVALUATED
                        , KpiUserKpiDetailStatusEnum.REVIEW
                        , KpiUserKpiDetailStatusEnum.TO_BE_USER_CONFIRM
                        , KpiUserKpiDetailStatusEnum.USER_DISAGREE))
                .set(RUserKpiDetail::getStatus, KpiUserKpiDetailStatusEnum.DRAFT)
                .set(RUserKpiDetail::getHandleBy, null)
                .set(RUserKpiDetail::getHandleAt, null)
                .update();
        if(!updateCurrent){
            throw new InvalidParamException("撤回失败Current!");
        }

        if(CollectionUtil.isNotEmpty(needWithdrawUserKpiDetailIdList)){
            // 一次性撤回其他上级
            boolean update = this.lambdaUpdate().in(RUserKpiDetail::getId, needWithdrawUserKpiDetailIdList)
                    .in(RUserKpiDetail::getStatus, Arrays.asList(KpiUserKpiDetailStatusEnum.EVALUATED
                            , KpiUserKpiDetailStatusEnum.REVIEW
                            , KpiUserKpiDetailStatusEnum.TO_BE_USER_CONFIRM
                            , KpiUserKpiDetailStatusEnum.USER_DISAGREE))
                    .set(RUserKpiDetail::getStatus, KpiUserKpiDetailStatusEnum.DRAFT)
                    .set(RUserKpiDetail::getAssigneeUserId, null)
                    .set(RUserKpiDetail::getHandleBy, null)
                    .set(RUserKpiDetail::getHandleAt, null)
                    .update();
            if(!update){
                throw new InvalidParamException("撤回失败1!");
            }
        }

        // 删除评价
/*        boolean removeComment = userKpiDetailIndicatorCommentService.lambdaUpdate().in(RUserKpiDetailIndicatorComment::getUserKpiDetailId, needWithdrawUserKpiDetailIdList).remove();
        if(!removeComment){
            throw new InvalidParamException("撤回失败2!");
        }*/

        // 不管谁撤回，删除总分和评级
        userKpiService.lambdaUpdate().eq(BUserKpi::getId, userKpiOld.getId()).set(BUserKpi::getScore, null).set(BUserKpi::getLevel, null).update();



        // 删除快照数据
/*        boolean removeSnapshot = kpiIndicatorTemplatesWeightSnapshotService.lambdaUpdate().in(RKpiIndicatorTemplatesWeightSnapshot::getBusUserKpiDetailId, needWithdrawUserKpiDetailIdList).remove();
        if(!removeSnapshot){
            throw new InvalidParamException("撤回失败3!");
        }*/

        return CommonResponse.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> submitParent(KpiUserCommentParentDTO kpiUserCommentParentDTO) {

        KpiUserKpiDetailStatusEnum status = kpiUserCommentParentDTO.getStatus();

        // 查询userKpiDetail是否存在
        RUserKpiDetail userKpiDetailOld = this.lambdaQuery().eq(RUserKpiDetail::getId, kpiUserCommentParentDTO.getId()).one();
        if(userKpiDetailOld == null){
            throw new InvalidParamException("用户绩效考核详情不存在，请联系管理员！");
        }

        // 如果sort是1，抛出异常
        if(userKpiDetailOld.getKpiProcessNodeSort() == 1){
            throw new InvalidParamException("当前操作只适合评价他人，请联系管理员！");
        }

        // 检查是否有权限评价
        Long assigneeUserId = userKpiDetailOld.getAssigneeUserId();
        if(!SpaceFusionStpUtil.getLoginId().equals(assigneeUserId)){
            throw new InvalidParamException("您没有权限评价！");
        }

        // 校验原来的状态
        KpiUserKpiDetailStatusEnum oldStatus = userKpiDetailOld.getStatus();
        // 如果原来的是已评估，则不能再次评估或者变成草稿
        if(oldStatus.equals(KpiUserKpiDetailStatusEnum.EVALUATED)){
            throw new InvalidParamException("用户绩效考核详情已评估，不能再次评估！");
        }

        // 获取总评记录
        BUserKpi userKpiOld = userKpiService.lambdaQuery().eq(BUserKpi::getId, userKpiDetailOld.getUserKpiId()).one();
        // 是否存在
        if(userKpiOld == null){
            throw new InvalidParamException("用户绩效考核不存在，请联系管理员！");
        }

        // 获取计划信息
        BKpiExaminePlan kpiExaminePlan = kpiExaminePlanService.lambdaQuery().eq(BKpiExaminePlan::getId, userKpiOld.getKpiPlanId()).one();
        if(kpiExaminePlan == null){
            throw new InvalidParamException("用户绩效考核计划不存在，请联系管理员！");
        }

        // 如果计划已经归档，则不能再提交
        if(kpiExaminePlan.getPushStatus().equals(KpiExaminePlanStatusEnum.ARCHIVE)){
            throw new InvalidParamException("用户绩效考核计划已经归档，不能再提交！");
        }

        // 获取模板信息
        BKpiIndicatorTemplate kpiIndicatorTemplate = kpiIndicatorTemplateService.lambdaQuery().eq(BKpiIndicatorTemplate::getId, userKpiDetailOld.getIndicatorTemplateId()).one();
        if(kpiIndicatorTemplate == null){
            throw new InvalidParamException("用户绩效考核模板不存在，请联系管理员！");
        }

        // 获取用户钉钉id
        CommonResponse<Map<Long, UserBasicInfoVo>> userMapResp = spaceFusionBasicFeignService.userBasicMap();
        Map<Long, UserBasicInfoVo> userMap = userMapResp.getInfo();

        // 查出所有节点
        List<RUserKpiDetail> userKpiDetailList = this.lambdaQuery().eq(RUserKpiDetail::getUserKpiId, userKpiDetailOld.getUserKpiId()).list();
        // 获取最大排序序号
        int maxSort = userKpiDetailList.stream().mapToInt(RUserKpiDetail::getKpiProcessNodeSort).max().orElse(0);
        Integer currentSort = userKpiDetailOld.getKpiProcessNodeSort();
        // 判断是否为最后一个节点
        boolean isLastNode = currentSort.equals(maxSort);
        // 下一个节点
        Integer nextSort = isLastNode ? null : currentSort + 1;
        RUserKpiDetail nextUserKpiDetail = null;
        Long parentId = null;
        if(KpiUserKpiDetailStatusEnum.EVALUATED.equals(status) && !isLastNode){
            // 获取下一个节点
            nextUserKpiDetail = userKpiDetailList.stream().filter(userKpiDetail -> userKpiDetail.getKpiProcessNodeSort().equals(nextSort)).findFirst().orElse(null);
            if(nextUserKpiDetail == null){
                throw new InvalidParamException("无法自动指定上级评分人1，请联系管理员！");
            }
            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            // 获取当前被评价人信息
            UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(userKpiDetailOld.getAssigneeUserId());
            // 获取上级id
            parentId = userBasicInfoVo.getParentId();
            if(parentId == null){
                throw new InvalidParamException("无法自动指定上级评分人2，请联系管理员！");
            }
        }

        String kpiGradeJson = null;
        if(KpiUserKpiDetailStatusEnum.EVALUATED.equals(status) && isLastNode){
            // 如果是提交
            if(status.equals(KpiUserKpiDetailStatusEnum.EVALUATED)){
                kpiGradeJson = customDictService.getValue("KPI_GRADE");
                if(StrUtil.isBlank(kpiGradeJson)){
                    throw new InvalidParamException("请联系管理员，配置KPI等级！");
                }
            }
        }

        // 提交的情况
        if(KpiUserKpiDetailStatusEnum.EVALUATED.equals(status) || KpiUserKpiDetailStatusEnum.DRAFT.equals(status)){
            // 更新当前记录数据
            RUserKpiDetail userKpiDetail = new RUserKpiDetail();
            userKpiDetail.setId(kpiUserCommentParentDTO.getId());
            userKpiDetail.setScore(kpiUserCommentParentDTO.getScore());
            userKpiDetail.setStatus(status);
            userKpiDetail.setComment(kpiUserCommentParentDTO.getComment());
            userKpiDetail.setHandleAt(LocalDateTime.now());
            userKpiDetail.setHandleBy(SpaceFusionStpUtil.getLoginId());
            List<String> attachmentList = kpiUserCommentParentDTO.getAttachmentList();
            if(CollectionUtil.isNotEmpty(attachmentList)){
                userKpiDetail.setAttachments(JacksonUtil.toJsonString(attachmentList));
            } else {
                userKpiDetail.setAttachments(JacksonUtil.toJsonString(new ArrayList<>()));
            }
            boolean update = this.lambdaUpdate().eq(RUserKpiDetail::getId, kpiUserCommentParentDTO.getId())
                    .in(RUserKpiDetail::getStatus, KpiUserKpiDetailStatusEnum.DRAFT, KpiUserKpiDetailStatusEnum.INIT).update(userKpiDetail);
            if(!update){
                throw new InvalidParamException("更新总分数据失败");
            }
        }

        if(KpiUserKpiDetailStatusEnum.EVALUATED.equals(status)) {
            if (!isLastNode) {
                // 指定下一个节点的人
                boolean update = this.lambdaUpdate().eq(RUserKpiDetail::getId, nextUserKpiDetail.getId()).set(RUserKpiDetail::getAssigneeUserId, parentId).update();
                if (!update) {
                    throw new InvalidParamException("指定下一个节点失败");
                }
            }

            // 最后一个节点
            if (isLastNode) {
                // 更新总分和评级
                String gradeNameByScore = KpiGradeScaleDTO.getGradeNameByScore(kpiGradeJson, new BigDecimal(kpiUserCommentParentDTO.getScore()));
                boolean update = userKpiService.lambdaUpdate().eq(BUserKpi::getId, userKpiOld.getId())
                        .set(BUserKpi::getScore, kpiUserCommentParentDTO.getScore().intValue())
                        .set(BUserKpi::getLevel, gradeNameByScore)
                        .update();
                if (!update) {
                    throw new InvalidParamException("更新总分和评级失败");
                }
            }

            final RUserKpiDetail finalNextUserKpiDetail = nextUserKpiDetail;
            finalNextUserKpiDetail.setAssigneeUserId(parentId);
            // 异步发送卡片消息
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                if(!isLastNode){
                    userKpiService.sendKpiNotifyCard(kpiExaminePlan, Arrays.asList(finalNextUserKpiDetail), userMap, KpiSendKpiNotifyCardTypeEnum.EVALUATE_CARD);
                }
            });
        }

        return CommonResponse.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitReview(KpiUserCommentReviewDTO dto) {
        // 校验更改的等级
        KpiUserCommentReviewTypeEnum reviewType = dto.getReviewType();
        if(KpiUserCommentReviewTypeEnum.MODIFY_GRADE.equals(reviewType)) {
            String kpiGradeJson = customDictService.getValue("KPI_GRADE");
            if (StrUtil.isBlank(kpiGradeJson)) {
                throw new InvalidParamException("请联系管理员，配置KPI等级！");
            }
            boolean inRange = KpiGradeScaleDTO.hadGradeNameInRange(kpiGradeJson, dto.getReviewLevel());
            if (!inRange) {
                throw new InvalidParamException("请选择正确的复核等级");
            }
        }
        // 查数据
        RUserKpiDetail userKpiDetailOld = this.lambdaQuery().eq(RUserKpiDetail::getId, dto.getId()).one();
        if(Objects.isNull(userKpiDetailOld)){
            throw new InvalidParamException("记录不存在");
        }
        // 如果当前不是待复核和有异议状态，抛出异常
        KpiUserKpiDetailStatusEnum status = userKpiDetailOld.getStatus();

        if(!KpiUserKpiDetailStatusEnum.REVIEW.equals(status) && !KpiUserKpiDetailStatusEnum.USER_DISAGREE.equals(status)){
            throw new InvalidParamException("当前状态无法进行复核");
        }
        // 查询主记录
        BUserKpi userKpiOld = userKpiService.lambdaQuery().eq(BUserKpi::getId, userKpiDetailOld.getUserKpiId()).one();
        if(Objects.isNull(userKpiOld)){
            throw new InvalidParamException("评级记录不存在");
        }
        // 查询计划
        BKpiExaminePlan kpiExaminePlan = kpiExaminePlanService.lambdaQuery().eq(BKpiExaminePlan::getId, userKpiOld.getKpiPlanId()).one();
        if(Objects.isNull(kpiExaminePlan)){
            throw new InvalidParamException("计划不存在");
        }
        // 计划已归档无法复核
        if(KpiExaminePlanStatusEnum.ARCHIVE.equals(kpiExaminePlan.getPushStatus())){
            throw new InvalidParamException("计划已归档，无法进行复核");
        }

        // 校验操作权限
        String ownerIds = kpiExaminePlan.getOwnerIds();
        List<Long> onwerIdList = JacksonUtil.jsonToList(ownerIds, Long.class);
        if(CollectionUtil.isEmpty(onwerIdList)){
            throw new InvalidParamException("当前计划没有负责人！");
        }
        // 判断当前用户是不是计划负责人，如果不是则无权限
        if(!onwerIdList.contains(SpaceFusionStpUtil.getLoginId())){
            throw new InvalidParamException("当前用户不是计划负责人，无操作权限");
        }

        // 获取用户钉钉id
        CommonResponse<Map<Long, UserBasicInfoVo>> userMapResp = spaceFusionBasicFeignService.userBasicMap();
        Map<Long, UserBasicInfoVo> userMap = userMapResp.getInfo();

        if(KpiUserCommentReviewTypeEnum.MODIFY_GRADE.equals(reviewType)) {
            if(userKpiOld.getLevel().equals(dto.getReviewLevel())){
                throw new InvalidParamException("复核等级不能与当前等级一致，提交类型不正确，请联系管理员！");
            }
        }
        boolean updateStatus = this.lambdaUpdate().eq(RUserKpiDetail::getId, dto.getId())
                .set(RUserKpiDetail::getStatus, KpiUserKpiDetailStatusEnum.TO_BE_USER_CONFIRM)
                .in(RUserKpiDetail::getStatus, KpiUserKpiDetailStatusEnum.REVIEW, KpiUserKpiDetailStatusEnum.USER_DISAGREE)
                .update();
        if(!updateStatus){
            throw new InvalidParamException("更新状态失败");
        }
        if(KpiUserCommentReviewTypeEnum.MODIFY_GRADE.equals(reviewType)){
            LambdaUpdateWrapper<BUserKpi> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(BUserKpi::getId, userKpiOld.getId())
                    .set(BUserKpi::getWhetherManualAdjusted, true)
                    .set(BUserKpi::getLevel, dto.getReviewLevel());
            if(!userKpiOld.getWhetherManualAdjusted()){
                updateWrapper.set(BUserKpi::getOriginalLevel, userKpiOld.getLevel());
            }
            boolean updateLevel = userKpiService.update(updateWrapper);
            if(!updateLevel){
                throw new InvalidParamException("更新评级失败");
            }
        }

        // 异步发送卡片消息
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            userKpiService.sendKpiNotifyCard(kpiExaminePlan, Arrays.asList(userKpiDetailOld), userMap, KpiSendKpiNotifyCardTypeEnum.CONFIRM_CARD);
        });
    }

    @Override
    public CommonResponse<?> userConfirm(KpiUserCommentUserConfirmDTO dto) {
        dto.valid();
        RUserKpiDetail userKpiDetail = this.lambdaQuery().eq(RUserKpiDetail::getId, dto.getId()).one();
        if(Objects.isNull(userKpiDetail)){
            throw new InvalidParamException("记录不存在");
        }
        // 校验当前用户是否为被考核用户，如果不是则无权限
        if(!SpaceFusionStpUtil.getLoginId().equals(userKpiDetail.getExamUserId())){
            throw new InvalidParamException("当前用户不是被考核用户，无操作权限");
        }
        // 如果当前不是待确认状态，抛出异常
        KpiUserKpiDetailStatusEnum status = userKpiDetail.getStatus();
        if(!KpiUserKpiDetailStatusEnum.TO_BE_USER_CONFIRM.equals(status)){
            throw new InvalidParamException("当前状态无法进行确认");
        }
        // 查询userKpi
        BUserKpi userKpi = userKpiService.lambdaQuery().eq(BUserKpi::getId, userKpiDetail.getUserKpiId()).one();
        if(Objects.isNull(userKpi)){
            throw new InvalidParamException("评级记录不存在");
        }
        // 查询计划
        BKpiExaminePlan kpiExaminePlan = kpiExaminePlanService.lambdaQuery().eq(BKpiExaminePlan::getId, userKpi.getKpiPlanId()).one();
        if(Objects.isNull(kpiExaminePlan)){
            throw new InvalidParamException("计划不存在");
        }
        // 计划已归档无法确认
        if(KpiExaminePlanStatusEnum.ARCHIVE.equals(kpiExaminePlan.getPushStatus())){
            throw new InvalidParamException("计划已归档，无法进行确认");
        }
        boolean update = this.lambdaUpdate().eq(RUserKpiDetail::getId, dto.getId())
                .eq(RUserKpiDetail::getStatus, KpiUserKpiDetailStatusEnum.TO_BE_USER_CONFIRM)
                .set(RUserKpiDetail::getStatus, dto.getStatus())
                .update();
        if(!update){
            throw new InvalidParamException("提交失败！");
        }
        return CommonResponse.success();
    }

    public List<KpiUserKpiDetailReviewToRemindVo> listReviewToRemind(){
        QueryKpiUserKpiDetailReviewToRemindDTO dto = new QueryKpiUserKpiDetailReviewToRemindDTO();
        dto.setStatusList(Arrays.asList(KpiUserKpiDetailStatusEnum.REVIEW, KpiUserKpiDetailStatusEnum.USER_DISAGREE));
        return userKpiDetailMapper.listReviewToRemind(dto);
    }
}
