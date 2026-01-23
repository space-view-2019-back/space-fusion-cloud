package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.net.URLEncodeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.KpiSendKpiNotifyCardTypeEnum;
import com.ht.cloud.enums.KpiSendKpiNotifyCardTypeFrontRedirectIdEnum;
import com.ht.cloud.enums.KpiUserKpiDetailStatusEnum;
import com.ht.cloud.enums.KpiVersionTypeEnum;
import com.ht.cloud.enums.KpiWeightTypeEnum;
import com.ht.cloud.model.dto.kpi.KpiExamPlanRangeInfoDTO;
import com.ht.cloud.model.dto.kpi.KpiExamPlanRangeInfoExtDTO;
import com.ht.cloud.model.dto.kpi.KpiGradeScaleDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiAllReportDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserProcessProgressDTO;
import com.ht.cloud.model.entity.BKpiExaminePlan;
import com.ht.cloud.model.entity.BKpiExamineProcess;
import com.ht.cloud.model.entity.BKpiExamineRange;
import com.ht.cloud.model.entity.BKpiIndicator;
import com.ht.cloud.model.entity.BKpiIndicatorTemplate;
import com.ht.cloud.model.entity.BUserKpi;
import com.ht.cloud.dao.mapper.BUserKpiMapper;
import com.ht.cloud.model.entity.RKpiIndicatorTemplatesWeight;
import com.ht.cloud.model.entity.RUserKpiDetail;
import com.ht.cloud.model.vo.kpi.KpiUserKpiAllReportPageVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiProcessProgressReportPageVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiReportPageVo;
import com.ht.cloud.service.IBKpiExamineRangeService;
import com.ht.cloud.service.IBKpiIndicatorService;
import com.ht.cloud.service.IBKpiIndicatorTemplateService;
import com.ht.cloud.service.IBUserKpiService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.service.IRKpiIndicatorTemplatesWeightService;
import com.ht.cloud.service.IRUserKpiDetailService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.DingDingUtil;
import com.sf.mq.service.IRocketMQService;
import com.sf.core.constant.SfCoreDictGlobalConstant;
import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.ding.CustomCardDataDTO;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.enums.DingCardRedirectEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.core.model.vo.system.SystemApiVo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * <p>
 * 用户绩效考核 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
@Service
public class BUserKpiServiceImpl extends ServiceImpl<BUserKpiMapper, BUserKpi> implements IBUserKpiService {

    @Autowired
    private IRUserKpiDetailService userKpiDetailService;

    @Autowired
    private IBKpiIndicatorService kpiIndicatorService;

    @Autowired
    private IBKpiIndicatorTemplateService kpiIndicatorTemplateService;

    @Autowired
    private IRKpiIndicatorTemplatesWeightService kpiIndicatorTemplatesWeightService;

    @Autowired
    private IDCustomDictService customDictService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private DingDingUtil dingDingUtil;

    @Autowired
    private IBKpiExamineRangeService kpiExamineRangeService;

    @Autowired
    private BUserKpiMapper userKpiMapper;

    @Autowired
    private IRocketMQService rocketMQService;

    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRES_NEW)
    public void makeUserData(BKpiExaminePlan kpiExaminePlan, Map<Long, List<BKpiExamineRange>> kpiExamineRangeMap, Map<Long, List<BKpiExamineProcess>> kpiExamineProcessMap, Map<Long, List<UserBasicInfoVo>> deptUserMap, Map<Long, UserBasicInfoVo> userMap) {
        List<BKpiExamineRange> kpiExamineRangeList = kpiExamineRangeMap.get(kpiExaminePlan.getId());
        if(CollectionUtil.isEmpty(kpiExamineRangeList)){
            throw new InvalidParamException("无考核计划范围,处理发布失败！");
        }
        List<String> assignInfoList = kpiExamineRangeList.stream().map(BKpiExamineRange::getAssignInfo).filter(StrUtil::isNotBlank).toList();
        if(CollectionUtil.isEmpty(assignInfoList)){
            throw new InvalidParamException("考核计划范围assignInfo数据都为空,处理发布失败！");
        }
        List<BKpiExamineProcess> kpiExamineProcessList = kpiExamineProcessMap.get(kpiExaminePlan.getId());
        if(CollectionUtil.isEmpty(kpiExamineProcessList)){
            throw new InvalidParamException("无考核计划流程,处理发布失败！");
        }

        // 去复制数据
        List<Long> templateIds = kpiExamineRangeList.stream().map(BKpiExamineRange::getIndicatorTemplateId).toList();
        // 获取所有模板template kpiIndicatorTemplateService
        List<BKpiIndicatorTemplate> kpiIndicatorTemplateList = kpiIndicatorTemplateService.lambdaQuery().in(BKpiIndicatorTemplate::getId, templateIds).eq(BKpiIndicatorTemplate::getDelFlag, DeleteFlagEnum.NORMAL).list();
        // 查询所有r_kpi_indicator_templates_weight
        List<RKpiIndicatorTemplatesWeight> kpiIndicatorTemplatesWeightList = kpiIndicatorTemplatesWeightService.lambdaQuery().in(RKpiIndicatorTemplatesWeight::getTemplateId, templateIds).eq(RKpiIndicatorTemplatesWeight::getDelFlag, DeleteFlagEnum.NORMAL).list();
        // 获取所有类型是指标的权重
        List<RKpiIndicatorTemplatesWeight> kpiIndicatorTemplatesWeightListIndicator = kpiIndicatorTemplatesWeightList.stream().filter(kpiIndicatorTemplatesWeight -> kpiIndicatorTemplatesWeight.getWeightType() == KpiWeightTypeEnum.INDICATOR_DETAIL).toList();
        // 获取指标id
        List<Long> indicatorIds = kpiIndicatorTemplatesWeightListIndicator.stream().map(RKpiIndicatorTemplatesWeight::getRefId).distinct().toList();
        // 获取指标
        List<BKpiIndicator> kpiIndicatorList = kpiIndicatorService.lambdaQuery().in(BKpiIndicator::getId, indicatorIds).eq(BKpiIndicator::getDelFlag, DeleteFlagEnum.NORMAL).list();

        // 复制数据并修改versionType
        // 1. 创建ID映射关系
        Map<Long, Long> templateIdMap = new HashMap<>();
        Map<Long, Long> indicatorIdMap = new HashMap<>();
        Map<Long, Long> weightIdMap = new HashMap<>();
        
        // 2. 复制指标模板并设置新ID和versionType
        List<BKpiIndicatorTemplate> newKpiIndicatorTemplateList = new ArrayList<>();
        for (BKpiIndicatorTemplate template : kpiIndicatorTemplateList) {
            // 如果源数据是复制数据，直接抛出异常
            if (template.getVersionType() == KpiVersionTypeEnum.COPY) {
                throw new InvalidParamException("template复制数据源数据不能是复制的数据！id:"+template.getId());
            }

            // 复制模板并设置新属性
            BKpiIndicatorTemplate newTemplate = new BKpiIndicatorTemplate();
            // 复制所有属性
            // 这里应该使用适当的方法复制所有属性，例如BeanUtils.copyProperties或手动复制
            try {
                org.springframework.beans.BeanUtils.copyProperties(template, newTemplate);
            } catch (Exception e) {
                throw new InvalidParamException("复制指标模板失败：" + e.getMessage());
            }
            
            // 设置新ID、versionType和versionSourceId
            Long newTemplateId = IdUtil.getSnowflakeNextId();
            newTemplate.setId(newTemplateId);
            newTemplate.setVersionType(KpiVersionTypeEnum.COPY);
            newTemplate.setVersionSourceId(template.getId());  // 设置原始模板ID
            // 置空hr_id
            newTemplate.setHrId(null);
            
            // 记录ID映射关系
            templateIdMap.put(template.getId(), newTemplateId);
            
            newKpiIndicatorTemplateList.add(newTemplate);
        }
        
        // 3. 复制指标并设置新ID和versionType
        List<BKpiIndicator> newKpiIndicatorList = new ArrayList<>();
        for (BKpiIndicator indicator : kpiIndicatorList) {
            // 如果源数据是复制数据，直接抛出异常
            if (indicator.getVersionType() == KpiVersionTypeEnum.COPY) {
                throw new InvalidParamException("indicator复制数据源数据不能是复制的数据！id:"+indicator.getId());
            }
            // 复制指标并设置新属性
            BKpiIndicator newIndicator = new BKpiIndicator();
            try {
                org.springframework.beans.BeanUtils.copyProperties(indicator, newIndicator);
            } catch (Exception e) {
                throw new InvalidParamException("复制指标失败：" + e.getMessage());
            }
            
            // 设置新ID、versionType和versionSourceId
            Long newIndicatorId = IdUtil.getSnowflakeNextId();
            newIndicator.setId(newIndicatorId);
            newIndicator.setVersionType(KpiVersionTypeEnum.COPY);
            newIndicator.setVersionSourceId(indicator.getId());  // 设置原始指标ID
            // 置空hr_id
            newIndicator.setHrId(null);
            
            // 记录ID映射关系
            indicatorIdMap.put(indicator.getId(), newIndicatorId);
            
            newKpiIndicatorList.add(newIndicator);
        }
        
        // 4. 复制权重并设置新ID和关联关系
        List<RKpiIndicatorTemplatesWeight> newKpiIndicatorTemplatesWeightList = new ArrayList<>();
        for (RKpiIndicatorTemplatesWeight weight : kpiIndicatorTemplatesWeightList) {
            // 如果源数据是复制数据，直接抛出异常
            if (weight.getVersionType() == KpiVersionTypeEnum.COPY) {
                throw new InvalidParamException("weight复制数据源数据不能是复制的数据！id:"+weight.getId());
            }
            // 复制权重并设置新属性
            RKpiIndicatorTemplatesWeight newWeight = new RKpiIndicatorTemplatesWeight();
            try {
                org.springframework.beans.BeanUtils.copyProperties(weight, newWeight);
            } catch (Exception e) {
                throw new InvalidParamException("复制指标模板权重失败：" + e.getMessage());
            }
            
            // 设置新ID、versionType和versionSourceId
            Long newWeightId = IdUtil.getSnowflakeNextId();
            newWeight.setId(newWeightId);
            newWeight.setVersionType(KpiVersionTypeEnum.COPY);
            newWeight.setVersionSourceId(weight.getId());  // 设置原始权重ID
            
            // 更新关联ID
            Long oldTemplateId = weight.getTemplateId();
            if (templateIdMap.containsKey(oldTemplateId)) {
                newWeight.setTemplateId(templateIdMap.get(oldTemplateId));
            }
            
            // 如果是指标类型权重，更新指标关联ID
            if (weight.getWeightType() == KpiWeightTypeEnum.INDICATOR_DETAIL) {
                Long oldRefId = weight.getRefId();
                if (indicatorIdMap.containsKey(oldRefId)) {
                    newWeight.setRefId(indicatorIdMap.get(oldRefId));
                }
            }
            
            // 记录ID映射关系
            weightIdMap.put(weight.getId(), newWeightId);
            
            newKpiIndicatorTemplatesWeightList.add(newWeight);
        }

        // 处理group分类id
        for (RKpiIndicatorTemplatesWeight weight : newKpiIndicatorTemplatesWeightList) {
            if (weight.getWeightType() == KpiWeightTypeEnum.INDICATOR_DETAIL) {
                Long groupCategoryId = weight.getCategoryId();
                if (groupCategoryId != null && weightIdMap.containsKey(groupCategoryId)) {
                    weight.setCategoryId(weightIdMap.get(groupCategoryId));
                }
            }
        }
        
        // 5. 保存新数据到数据库
        boolean kpiIndicatorTemplatNewSaveBatch = kpiIndicatorTemplateService.saveBatch(newKpiIndicatorTemplateList);
        if (!kpiIndicatorTemplatNewSaveBatch) {
            throw new InvalidParamException("newKpiIndicatorTemplateList保存指标模板失败");
        }

        boolean kpiIndicatorNewSaveBatch = kpiIndicatorService.saveBatch(newKpiIndicatorList);
        if (!kpiIndicatorNewSaveBatch) {
            throw new InvalidParamException("newKpiIndicatorList保存指标失败");
        }
        
        boolean kpiIndicatorTemplatesWeightNewSaveBatch = kpiIndicatorTemplatesWeightService.saveBatch(newKpiIndicatorTemplatesWeightList);
        if (!kpiIndicatorTemplatesWeightNewSaveBatch) {
            throw new InvalidParamException("newKpiIndicatorTemplatesWeightList保存指标模板权重失败");
        }

        // 6. 更新考核范围中的指标模板ID，指向新复制的模板
        for (BKpiExamineRange examineRange : kpiExamineRangeList) {
            Long oldTemplateId = examineRange.getIndicatorTemplateId();
            if (templateIdMap.containsKey(oldTemplateId)) {
                examineRange.setIndicatorTemplateId(templateIdMap.get(oldTemplateId));
            }
        }
        // 更新考核范围
        boolean updateExamineRange = kpiExamineRangeService.updateBatchById(kpiExamineRangeList);
        if (!updateExamineRange) {
            throw new InvalidParamException("更新考核范围的模板ID失败");
        }

        // 查询
        List<KpiExamPlanRangeInfoExtDTO> kpiExamPlanRangeInfoDTOList = kpiExamineRangeList.stream().map(range -> {
            String assignInfo = range.getAssignInfo();
            Long indicatorTemplateId = range.getIndicatorTemplateId();
            // 反序列化
            List<KpiExamPlanRangeInfoExtDTO> kpiExamPlanRangeInfoDTOIn = JacksonUtil.jsonToList(assignInfo, KpiExamPlanRangeInfoExtDTO.class);
            kpiExamPlanRangeInfoDTOIn.forEach(kpiExamPlanRangeInfoDTO -> kpiExamPlanRangeInfoDTO.setIndicatorTemplateId(indicatorTemplateId));
            return kpiExamPlanRangeInfoDTOIn;
        }).flatMap(List::stream).toList();

        // 处理kpiExamPlanRangeInfoDTOList，用户的话获取用户id，部门的话获取部门id
        List<Long> userIds = kpiExamPlanRangeInfoDTOList.stream().filter(kpiExamPlanRangeInfoDTO -> kpiExamPlanRangeInfoDTO.isUser()).map(KpiExamPlanRangeInfoDTO::getDataIds).filter(Objects::nonNull).flatMap(List::stream).toList();
        List<Long> deptIds = kpiExamPlanRangeInfoDTOList.stream().filter(kpiExamPlanRangeInfoDTO -> !kpiExamPlanRangeInfoDTO.isUser()).map(KpiExamPlanRangeInfoDTO::getDataIds).filter(Objects::nonNull).flatMap(List::stream).toList();
        // 根据部门获取所有用户
        List<UserBasicInfoVo> userBasicInfoVoDeptList = deptIds.stream().map(deptId -> deptUserMap.get(deptId)).filter(Objects::nonNull).flatMap(List::stream).filter(Objects::nonNull).toList();
        List<Long> allDeptUserIds = new ArrayList<>();
        if(CollectionUtil.isNotEmpty(userBasicInfoVoDeptList)){
            allDeptUserIds = userBasicInfoVoDeptList.stream().filter(Objects::nonNull).map(UserBasicInfoVo::getId).toList();
        }
        List<Long> allUserIds = new ArrayList<>();
        if(CollectionUtil.isNotEmpty(userIds)){
            allUserIds.addAll(userIds);
        }
        allUserIds.addAll(allDeptUserIds);
        if(CollectionUtil.isEmpty(allUserIds)){
            throw new InvalidParamException("无考核计划范围用户,处理发布失败！");
        }

        // 处理用户对应的模板id
        // 新建用户-模板映射表
        Map<Long, Long> userTemplateMap = new HashMap<>();
        // 处理每个范围定义
        for (KpiExamPlanRangeInfoExtDTO dto : kpiExamPlanRangeInfoDTOList) {
            List<Long> userIdsInScope = new ArrayList<>();
            if (dto.isUser()) {
                userIdsInScope.addAll(dto.getDataIds());
            } else {
                List<Long> deptIdsInScope = dto.getDataIds();
                List<UserBasicInfoVo> userBasicInfoVoDeptListInScope = deptIdsInScope.stream().map(deptId -> deptUserMap.get(deptId)).flatMap(List::stream).filter(Objects::nonNull).toList();
                List<Long> allDeptUserIdsInScope = new ArrayList<>();
                if(CollectionUtil.isNotEmpty(userBasicInfoVoDeptListInScope)){
                    allDeptUserIdsInScope = userBasicInfoVoDeptListInScope.stream().map(UserBasicInfoVo::getId).toList();
                }
                userIdsInScope.addAll(allDeptUserIdsInScope);
            }
            for (Long userId : userIdsInScope) {
                // 支持覆盖策略（最后一个范围定义为准）
                userTemplateMap.put(userId, dto.getIndicatorTemplateId());
            }
        }
        // 验证所有用户都有模板ID
        if (userTemplateMap.size() != allUserIds.size()) {
            throw new InvalidParamException("部分用户未匹配到模板ID");
        }

        // 保存数据
        List<BUserKpi> userKpiList = new ArrayList<>();
        List<RUserKpiDetail> userKpiDetailList = new ArrayList<>();
        allUserIds.forEach(userId -> {
            BUserKpi userKpi = new BUserKpi();
            userKpi.setId(IdUtil.getSnowflakeNextId());
            userKpi.setKpiPlanId(kpiExaminePlan.getId());
            userKpi.setUserId(userId);
            userKpiList.add(userKpi);
            kpiExamineProcessList.forEach(kpiExamineProcess -> {
                RUserKpiDetail userKpiDetail = new RUserKpiDetail();
                userKpiDetail.setId(IdUtil.getSnowflakeNextId());
                userKpiDetail.setUserKpiId(userKpi.getId());
                userKpiDetail.setKpiProcessId(kpiExamineProcess.getId());
                userKpiDetail.setKpiProcessNodeType(kpiExamineProcess.getNodeType());
                userKpiDetail.setKpiProcessNodeSort(kpiExamineProcess.getSort());
                userKpiDetail.setExamUserId(userId);
                userKpiDetail.setCreatedAt(LocalDateTime.now());
                userKpiDetail.setIndicatorTemplateId(userTemplateMap.get(userId));
                if(Integer.valueOf(1).equals(kpiExamineProcess.getSort())){
                    // 先指定给自己
                    userKpiDetail.setAssigneeUserId(userId);
                }
                userKpiDetail.setStatus(KpiUserKpiDetailStatusEnum.INIT);
                userKpiDetailList.add(userKpiDetail);
            });
        });
        boolean saveUserKpi = this.saveBatch(userKpiList);
        if (!saveUserKpi) {
            throw new InvalidParamException("userKpiList处理发布失败！");
        }
        boolean saveUserKpiDetail = userKpiDetailService.saveBatch(userKpiDetailList);
        if (!saveUserKpiDetail) {
            throw new InvalidParamException("userKpiDetailList处理发布失败！");
        }

        // 异步发送卡片消息
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            // 只给第一层节点发送
            List<RUserKpiDetail> userKpiDetailToSendMsgList = userKpiDetailList.stream().filter(userKpiDetail -> Integer.valueOf(1).equals(userKpiDetail.getKpiProcessNodeSort())).toList();
            sendKpiNotifyCard(kpiExaminePlan, userKpiDetailToSendMsgList, userMap, KpiSendKpiNotifyCardTypeEnum.EVALUATE_CARD);
        });

    }


    /**
     * 发送钉钉考试卡片通知
     * @param kpiExaminePlan
     * @param userKpiDetailToSendMsgList
     * @param userMap
     * @return
     */
    public boolean sendKpiNotifyCard(BKpiExaminePlan kpiExaminePlan, List<RUserKpiDetail> userKpiDetailToSendMsgList, Map<Long, UserBasicInfoVo> userMap, KpiSendKpiNotifyCardTypeEnum kpiSendKpiNotifyCardTypeEnum) {
        try {
            // 发送通知
            if(CollectionUtil.isNotEmpty(userKpiDetailToSendMsgList)){
                for(RUserKpiDetail userKpiDetail : userKpiDetailToSendMsgList) {
                    try {
                        if(KpiSendKpiNotifyCardTypeEnum.EVALUATE_CARD.equals(kpiSendKpiNotifyCardTypeEnum)) {
                            UserBasicInfoVo userBasicInfoVo = userMap.get(userKpiDetail.getAssigneeUserId());
                            if (userBasicInfoVo == null) {
                                log.error(String.format("考试任务%s无有效钉钉用户1，id：%s", kpiExaminePlan.getId(), userKpiDetail.getAssigneeUserId()));
                                continue;
                            }
                            String dingId = userBasicInfoVo.getDingId();
                            if (StrUtil.isBlank(dingId)) {
                                log.error(String.format("考试任务%s无有效钉钉用户2，id：%s", kpiExaminePlan.getId(), userKpiDetail.getAssigneeUserId()));
                                continue;
                            }
                        } else if(KpiSendKpiNotifyCardTypeEnum.CONFIRM_CARD.equals(kpiSendKpiNotifyCardTypeEnum)) {
                            UserBasicInfoVo userBasicInfoVo = userMap.get(userKpiDetail.getExamUserId());
                            if (userBasicInfoVo == null) {
                                log.error(String.format("考试任务%s无有效钉钉用户3，id：%s", kpiExaminePlan.getId(), userKpiDetail.getExamUserId()));
                                continue;
                            }
                            String dingId = userBasicInfoVo.getDingId();
                            if (StrUtil.isBlank(dingId)) {
                                log.error(String.format("考试任务%s无有效钉钉用户4，id：%s", kpiExaminePlan.getId(), userKpiDetail.getExamUserId()));
                                continue;
                            }
                        }
                        UserBasicInfoVo userBasicInfoVoExamUser = userMap.get(userKpiDetail.getExamUserId());
                        if (userBasicInfoVoExamUser == null) {
                            log.error(String.format("考试任务%s无有效钉钉用户5，id：%s", kpiExaminePlan.getId(), userKpiDetail.getExamUserId()));
                            continue;
                        }
                        // 构造钉钉消息内容
                        String title = null;
                        List<Long> receiverUserIds = new ArrayList<>();
                        if(KpiSendKpiNotifyCardTypeEnum.EVALUATE_CARD.equals(kpiSendKpiNotifyCardTypeEnum)){
                            title = "您今天还有一个员工需要您的评估！";
                            receiverUserIds = Arrays.asList(userKpiDetail.getAssigneeUserId());
                        } else if(KpiSendKpiNotifyCardTypeEnum.CONFIRM_CARD.equals(kpiSendKpiNotifyCardTypeEnum)){
                            title = "您今天还有一个评估需要您的确认！";
                            receiverUserIds = Arrays.asList(userKpiDetail.getExamUserId());
                        } else {
                            log.error(String.format("sendKpiNotifyCard kpiSendKpiNotifyCardTypeEnum参数错误，考试任务%s，id：%s", kpiExaminePlan.getId(), userKpiDetail.getExamUserId()));
                            continue;
                        }
                        List<CustomCardDataDTO> cardDataDTOS = new ArrayList<>();
                        cardDataDTOS.add(CustomCardDataDTO.makeDTO("考核人",userBasicInfoVoExamUser.getNickname()));
                        cardDataDTOS.add(CustomCardDataDTO.makeDTO("考核期",kpiExaminePlan.getPeriod()));
                        cardDataDTOS.add(CustomCardDataDTO.makeDTO("评估结束时间",kpiExaminePlan.getCommentEndDate().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))));

                        DingCardNotifyBO dingCardNotifyBO =  DingCardNotifyBO.makeStatusNotify("绩效考核",SystemCodeEnum.KPI,title,cardDataDTOS,receiverUserIds
                                , DingCardRedirectEnum.KPI,userKpiDetail.getId());
                        rocketMQService.asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG,dingCardNotifyBO);
                    } catch (Exception e) {
                        log.error("发送钉钉考试卡片通知失败", e);
                    }
                }
            }


            return true;
        } catch (Exception e) {
            log.error("发送钉钉考试卡片通知失败", e);
            return false;
        }
    }

    public Page<KpiUserKpiReportPageVo> listPageReport(QueryKpiUserDTO dto){
        return userKpiMapper.listPageReport(dto);
    }

    public Page<KpiUserKpiAllReportPageVo> listPageAllReport(QueryKpiUserKpiAllReportDTO dto){
        return userKpiMapper.listPageAllReport(dto);
    }

    public Page<KpiUserKpiProcessProgressReportPageVo> listPageProcessProgressReport(QueryKpiUserProcessProgressDTO dto){
        return userKpiMapper.listPageProcessProgressReport(dto);
    }


    /**
     * 发送钉钉考试卡片通知（发给复核人）
     * @param ownerIdList
     * @param needToReviewUserNum
     * @return
     */
    public boolean sendKpiNotifyCardReview(List<Long> ownerIdList, Integer needToReviewUserNum) {
        try {
            // 发送通知
            try {
                // 构造钉钉消息内容
                String title = "您今天有" + needToReviewUserNum + "个员工需要您的复核！";
                List<CustomCardDataDTO> cardDataDTOS = new ArrayList<>();
                DingCardNotifyBO dingCardNotifyBO =  DingCardNotifyBO.makeStatusNotify("绩效考核复核",SystemCodeEnum.KPI,title,cardDataDTOS,ownerIdList
                        , DingCardRedirectEnum.KPI, KpiSendKpiNotifyCardTypeFrontRedirectIdEnum.REVIEW_LIST.getType()); //
                rocketMQService.asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG,dingCardNotifyBO);
            } catch (Exception e) {
                log.error("发送钉钉考试卡片通知失败", e);
            }
            return true;
        } catch (Exception e) {
            log.error("发送钉钉考试卡片通知失败", e);
            return false;
        }
    }

    @Override
    public List<KpiGradeScaleDTO> getKpiGradeScale() {
        String kpiGradeJson = customDictService.getValue("KPI_GRADE");
        if (StrUtil.isBlank(kpiGradeJson)) {
            throw new InvalidParamException("评分标准不存在，请联系管理员！");
        }
        return JacksonUtil.jsonToList(kpiGradeJson, KpiGradeScaleDTO.class);
    }

    @Override
    public boolean validateLevel(String level, List<KpiGradeScaleDTO> kpiGradeScaleList) {
        return kpiGradeScaleList.stream().anyMatch(grade -> grade.getGradeName().equals(level));
    }

    /**
     * 发送钉钉考试卡片通知（更新了日期，发给评审人）
     * @return
     */
    public void sendKpiNotifyCardUpdateDate(List<RUserKpiDetail> userKpiDetailList, String planName, LocalDate commentStartDate, LocalDate commentEndDate) {
        // 合并指定的同一个人的考核
        List<Long> ownerIdList = userKpiDetailList.stream().map(RUserKpiDetail::getAssigneeUserId).distinct().collect(Collectors.toList());
        // 合并同一个人有多少个detail
        Map<Long, Integer> ownerIdCountMap = userKpiDetailList.stream().collect(Collectors.groupingBy(RUserKpiDetail::getAssigneeUserId, Collectors.summingInt(e -> 1)));
        String titlePrefix = "您需要评价的绩效计划" + "[" + planName + "]" + "已更改评估时间为" + commentStartDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + "到" + commentEndDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        for(Long ownerUserId : ownerIdList) {
            try {
                // 发送通知
                try {
                    // 构造钉钉消息内容
                    String title = titlePrefix + "有" + ownerIdCountMap.get(ownerUserId) + "个员工需要您的评价！";
                    List<CustomCardDataDTO> cardDataDTOS = new ArrayList<>();
                    DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeStatusNotify("绩效考核更改评估时间通知", SystemCodeEnum.KPI, title, cardDataDTOS, Arrays.asList(ownerUserId)
                            , DingCardRedirectEnum.KPI, KpiSendKpiNotifyCardTypeFrontRedirectIdEnum.SELF_EVALUATION_LIST.getType()); //
                    rocketMQService.asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);
                } catch (Exception e) {
                    log.error("发送钉钉考试卡片通知失败", e);
                }
            } catch (Exception e) {
                log.error("发送钉钉考试卡片通知失败", e);
            }
        }
    }
}
