package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.plan.AdjustPlanDTO;
import com.ht.cloud.model.dto.plan.CompletePlanDTO;
import com.ht.cloud.model.dto.plan.QueryPlanDTO;
import com.ht.cloud.model.entity.BAssessmentPlans;
import com.ht.cloud.dao.mapper.BAssessmentPlansMapper;
import com.ht.cloud.model.enums.PlanStatusEnum;
import com.ht.cloud.model.enums.PlanTypeEnum;
import com.ht.cloud.model.enums.ProcessTypeEnum;
import com.ht.cloud.service.IBAssessmentPlansService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IBModelService;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.service.feign.SpaceFusionOfficePlatformFeignService;
import com.ht.cloud.util.ServiceUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.utils.ThreadUtil;
import com.sf.mq.service.IRocketMQService;
import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.bo.process.SubmitProcessBO;
import com.sf.core.model.enums.DingCardRedirectEnum;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 统一考核计划主表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-07-14
 */
@Slf4j
@Service
public class BAssessmentPlansServiceImpl extends ServiceImpl<BAssessmentPlansMapper, BAssessmentPlans> implements IBAssessmentPlansService {

    @Autowired
    private BAssessmentPlansMapper assessmentPlansMapper;


    @Autowired
    public IBModelService modelService;

    @Autowired
    public IRocketMQService rocketMQService;

    @Autowired
    public SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    public SpaceFusionOfficePlatformFeignService spaceFusionOfficePlatformFeignService;


    @Override
    public void notifyDelayUser(PlanTypeEnum type, LocalDate date, boolean overdue) {
        List<BAssessmentPlans> assessmentPlansList = lambdaQuery()
                .eq(overdue,BAssessmentPlans::getStatus, PlanStatusEnum.OVERDUE)
                .eq(!overdue,BAssessmentPlans::getStatus, PlanStatusEnum.IN_PROGRESS)
                .le(BAssessmentPlans::getEndDate, date)
                .isNotNull(BAssessmentPlans::getResponsiblePersonId)
                .eq(BAssessmentPlans::isDataLock, Boolean.TRUE)
                .eq(BAssessmentPlans::getDelFlag, DeleteFlagEnum.NORMAL)
                .eq(BAssessmentPlans::isProcessLock, Boolean.FALSE)
                .eq(ObjectUtil.isNotNull(type), BAssessmentPlans::getPlanType, type)
                .list();
        //卡片通知到负责人，已经逾期了
        if (CollectionUtil.isNotEmpty(assessmentPlansList)) {
            sendCardInfo(assessmentPlansList, overdue ? PlanStatusEnum.OVERDUE : PlanStatusEnum.NOT_STARTED);
        }
    }

    /**
     * 发送卡片通知
     * @param assessmentPlansList
     */

    @Override
    public void sendCardInfo(List<BAssessmentPlans> assessmentPlansList, PlanStatusEnum planStatus) {
        assessmentPlansList.forEach(assessmentPlans->{
            String notifyContent = null;
            switch (planStatus) {
                case IN_PROGRESS -> {
                    notifyContent =  String.format("[%s]任务下发: [%s], 时间: %s至%s,请留意！！！",assessmentPlans.getPlanType().getDesc()
                            ,assessmentPlans.getPlanContent()
                            ,LocalDateTimeUtil.formatNormal(assessmentPlans.getStartDate())
                            ,LocalDateTimeUtil.formatNormal(assessmentPlans.getEndDate()));
                }
                case OVERDUE -> {
                    notifyContent =  String.format("[%s]任务逾期：[%s], 时间: %s至%s,请及时完成！！！",assessmentPlans.getPlanType().getDesc()
                            ,assessmentPlans.getPlanContent()
                            ,LocalDateTimeUtil.formatNormal(assessmentPlans.getStartDate())
                            ,LocalDateTimeUtil.formatNormal(assessmentPlans.getEndDate()));
                }
                case NOT_STARTED -> {
                    notifyContent =  String.format("[%s]任务即将逾期：[%s], 时间: %s至%s,请及时完成！！！",assessmentPlans.getPlanType().getDesc()
                            ,assessmentPlans.getPlanContent()
                            ,LocalDateTimeUtil.formatNormal(assessmentPlans.getStartDate())
                            ,LocalDateTimeUtil.formatNormal(assessmentPlans.getEndDate()));
                }
                case STOP -> {
                    notifyContent =  String.format("[%s]任务已取消：[%s]",assessmentPlans.getPlanType().getDesc()
                            ,assessmentPlans.getPlanContent());
                }
            }
            log.info("dingCardNotifyBO {}",notifyContent);
            DingCardNotifyBO dingCardNotifyBO =  DingCardNotifyBO.makeNotify(SystemCodeEnum.PRODUCTION_PLANNING,notifyContent,List.of(assessmentPlans.getResponsiblePersonId()),assessmentPlans.getId(), DingCardRedirectEnum.PRODUCTION_PLANNING);
            rocketMQService.asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG,dingCardNotifyBO);
        });
    }

    @Override
    public void generateCallBack(BAssessmentPlans assessmentPlan, AdjustPlanDTO adjustPlanDTO) {
        generateCallBack(assessmentPlan,ProcessTypeEnum.ADJUST,adjustPlanDTO.getNodeVos(),adjustPlanDTO,null);
    }

    @Override
    public void generateCallBack(BAssessmentPlans assessmentPlan, CompletePlanDTO completePlanDTO) {
        generateCallBack(assessmentPlan,ProcessTypeEnum.COMPLETE,completePlanDTO.getNodeVos(),null,completePlanDTO);
    }

    @Override
    public void generateCallBack(BAssessmentPlans assessmentPlan, ProcessTypeEnum processType, List<SfProcessNodeVo> nodeVos){
        generateCallBack(assessmentPlan,processType,nodeVos,null,null);
    }

    @Override
    public Page<BAssessmentPlans> listPage(QueryPlanDTO dataInfo) {
        return assessmentPlansMapper.listPage(dataInfo);
    }

    @Override
    public void setOverdueData(LocalDate now) {
        assessmentPlansMapper.setOverdueData(now,now.plusDays(1));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveExcelList(List<BAssessmentPlans> assessmentPlansList) {
        saveBatch(assessmentPlansList);
        assessmentPlansList.forEach(item->{
            generateCallBack(item,ProcessTypeEnum.CREATE,item.getProcessNodeVos());
        });
    }

    public void generateCallBack(BAssessmentPlans assessmentPlan, ProcessTypeEnum processType,
                                 List<SfProcessNodeVo> nodeVos
            , AdjustPlanDTO adjustPlanDTO,CompletePlanDTO completePlanDTO) {
        SubmitProcessBO submitProcessBO = new SubmitProcessBO(ServiceUtil.TEMPLATE_GROUP_TYPE, ServiceUtil.getTemplateType(assessmentPlan.getPlanType(),processType), nodeVos);
        Map<String, String> cardInfoMap = getCardMap(assessmentPlan);
        cardInfoMap.put("process_type", processType.getDesc());

        if(ProcessTypeEnum.ADJUST.equals(processType) && ObjectUtil.isNotNull(adjustPlanDTO)) {
            cardInfoMap.put("adjust_date_range", LocalDateTimeUtil.formatNormal(adjustPlanDTO.getStartDate()) + " 至 " + LocalDateTimeUtil.formatNormal(adjustPlanDTO.getEndDate()));
//            cardInfoMap.put("adjust_desc", adjustPlanDTO.getDescription());
            submitProcessBO.setCallbackData(JacksonUtil.toJsonString(adjustPlanDTO));
            adjustPlanDTO.setNodeVos(null);
            assessmentPlan.setHandleObj(adjustPlanDTO);
        }
        if(ProcessTypeEnum.COMPLETE.equals(processType) && ObjectUtil.isNotNull(completePlanDTO)) {
            cardInfoMap.put("complete_date_range", LocalDateTimeUtil.formatNormal(completePlanDTO.getStartTime()) + " 至 " + LocalDateTimeUtil.formatNormal(completePlanDTO.getEndTime()));
            if(ObjectUtil.isNotNull(completePlanDTO.getDelayType())){
                cardInfoMap.put("delay_type", completePlanDTO.getDelayType().getDesc());
            }
//            if(StrUtil.isNotBlank(completePlanDTO.getDelayDesc())){
//                cardInfoMap.put("delay_desc", completePlanDTO.getDelayDesc());
//            }
            completePlanDTO.setNodeVos(null);
            assessmentPlan.setHandleObj(completePlanDTO);
            submitProcessBO.setCallbackData(JacksonUtil.toJsonString(completePlanDTO));
        }

        assessmentPlan.setProcessType(processType);
        submitProcessBO.setDataId(assessmentPlan.getId());
        submitProcessBO.setCacheData(JacksonUtil.toJsonString(assessmentPlan));
        submitProcessBO.setCardInfoMap(cardInfoMap);

        submitProcessBO.setSuccessCallbackUrl("space-fusion-production-planning/assessment-plans/successCallBack");
        submitProcessBO.setFailCallbackUrl("space-fusion-production-planning/assessment-plans/failCallBack");
        submitProcessBO.setCancelCallbackUrl("space-fusion-production-planning/assessment-plans/cancelCallBack");

        submitProcessBO.setLoginId(assessmentPlan.getHandleUserId());
        lambdaUpdate()
                .eq(BAssessmentPlans::getId, assessmentPlan.getId())
                .set(BAssessmentPlans::isProcessLock, Boolean.TRUE)
                .set(BAssessmentPlans::getProcessType, processType)
                .set(BAssessmentPlans::getProcessStatus, SfProcessStatusEnum.IN_PROGRESS)
                .update();
        try {
            //后面要记录每次请求结果
            CommonResponse<Long>  response =  spaceFusionOfficePlatformFeignService.processSubmit(submitProcessBO);
            log.info("远程发起OA调用，返回结果 {}", JacksonUtil.toJsonString(response));
            if(!response.isStatus()){
                throw  new InvalidParamException("OA调用失败！！！");
            }
            lambdaUpdate()
                    .eq(BAssessmentPlans::getId, assessmentPlan.getId())
                    .set(BAssessmentPlans::getProcessId, response.getInfo())
                    .update();
        } catch (Exception e) {
            lambdaUpdate()
                    .eq(BAssessmentPlans::getId, assessmentPlan.getId())
                    .eq(BAssessmentPlans::getProcessStatus, assessmentPlan.getProcessStatus())
                    .set(BAssessmentPlans::getProcessId, assessmentPlan.getProcessId())
                    .set(BAssessmentPlans::getProcessType, assessmentPlan.getProcessType())
                    .set(BAssessmentPlans::isProcessLock, Boolean.FALSE)
                    .update();
            throw  new InvalidParamException("发起OA审批失败！！！");
        }
//        CommonResponse<Long>  response =  spaceFusionOfficePlatformFeignService.processSubmit(submitProcessBO);
//        log.info("远程发起OA调用，返回结果 {}", JacksonUtil.toJsonString(response));
//        if(response.isStatus()){
//            lambdaUpdate()
//                    .eq(BAssessmentPlans::getId, assessmentPlan.getId())
//                    .set(BAssessmentPlans::getProcessId, response.getInfo())
//                    .set(BAssessmentPlans::isProcessLock, Boolean.TRUE)
//                    .set(BAssessmentPlans::getProcessType, processType)
//                    .set(BAssessmentPlans::getProcessStatus, SfProcessStatusEnum.IN_PROGRESS)
//                    .update();
//        }
    }

    private   Map<String, String> getCardMap(BAssessmentPlans assessmentPlan){
        Map<String, String> cardInfoMap = new HashMap<>();
//        cardInfoMap.put("title", assessmentPlan.getPlanType().getDesc());
        switch (assessmentPlan.getPlanType()) {
            case ANNUAL, MONTHLY, CONTRACT -> cardInfoMap.put("model_code", modelService.getById(assessmentPlan.getModelId()).showCode());
        }
        cardInfoMap.put("plane_content", assessmentPlan.getPlanContent());
        cardInfoMap.put("plane_date_range", LocalDateTimeUtil.formatNormal(assessmentPlan.getStartDate()) + " 至 " + LocalDateTimeUtil.formatNormal(assessmentPlan.getEndDate()));
        cardInfoMap.put("assign_user", spaceFusionBasicFeignService.userBasicMap().getInfo().get(assessmentPlan.getResponsiblePersonId()).getNickname());
        cardInfoMap.put("assign_department", spaceFusionBasicFeignService.nameMapped().getInfo().get(assessmentPlan.getResponsibleDepartmentId()));
        return cardInfoMap;
    }

}
