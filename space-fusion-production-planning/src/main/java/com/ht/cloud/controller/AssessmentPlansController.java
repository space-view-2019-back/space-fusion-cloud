package com.ht.cloud.controller;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.plan.*;
import com.ht.cloud.model.entity.BAssessmentPlans;
import com.ht.cloud.model.entity.BModel;
import com.ht.cloud.model.enums.PlanStatusEnum;
import com.ht.cloud.model.enums.PlanTypeEnum;
import com.ht.cloud.model.enums.ProcessTypeEnum;
import com.ht.cloud.service.IBAssessmentPlansService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.process.ProcessCallbackBO;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 计划相关接口
 */
@Slf4j
@RestController
@RequestMapping("/assessment-plans")
@SatPermission(apiDesc = "/计划相关接口")
public class AssessmentPlansController {

    @Autowired
    private IBAssessmentPlansService assessmentPlansService;

    /**
     * 保存计划信息
     *
     * @param dataInfo
     * @return
     */
    @SatPermission(apiDesc = "编辑计划信息", satellite = false)
    @PostMapping("/save")
    public CommonResponse<String> save(@Valid @RequestBody SavePlanDto dataInfo) {
        BAssessmentPlans data = dataInfo.transEty(SpaceFusionStpUtil.getLoginId());
        if (ObjectUtil.isNotNull(dataInfo.getId())) {
            BAssessmentPlans cacheData = assessmentPlansService.getById(data.getId());
            if (ObjectUtil.isNull(cacheData)) {
                return CommonResponse.errorID();
            }
            if (ObjectUtil.isNull(cacheData.getProcessId())) {
                return CommonResponse.error("计划审批中，禁止更新");
            }
            assessmentPlansService.updateById(data);
            assessmentPlansService.generateCallBack(cacheData,ProcessTypeEnum.EDIT,dataInfo.getNodeVos());
        } else {
            assessmentPlansService.save(data);
            //远程调用，发起审批
            assessmentPlansService.generateCallBack(data,ProcessTypeEnum.CREATE,dataInfo.getNodeVos());
        }
        return CommonResponse.success();
    }


    /**
     * 计划列表
     * @param dataInfo
     * @return
     */
    @SatPermission(apiDesc = "计划列表", satellite = false)
    @PostMapping("/listPage")
    public CommonResponse<Page<BAssessmentPlans>> listPage(@Valid @RequestBody QueryPlanDTO dataInfo) {
        return CommonResponse.success(assessmentPlansService.listPage(dataInfo));
    }

    /**
     * 年度计划下拉列表
     *
     * @return
     */
    @SatPermission(apiDesc = "年度计划下拉列表", satellite = false)
    @PostMapping("/selectList")
    public CommonResponse<List<VueSelectVO>> selectList() {
        return CommonResponse.success(transMapToSelect(getModelCodeMap()));
    }

    public Map<String, Long> getModelCodeMap() {
        return assessmentPlansService.lambdaQuery().select(BAssessmentPlans::getPlanContent, BAssessmentPlans::getId)
                .eq(BAssessmentPlans::getPlanType, PlanTypeEnum.ANNUAL)
                .list()
                .stream()
                .collect(Collectors.toMap(BAssessmentPlans::getPlanContent, BAssessmentPlans::getId));
    }

    private List<VueSelectVO> transMapToSelect(Map<String, Long> dataMap) {
        List<VueSelectVO> nameList = new ArrayList<>();
        dataMap.forEach((key, value) -> {
            nameList.add(new VueSelectVO(key, value));
        });
        return nameList;
    }


    /**
     * 删除计划信息
     *
     * @param deletePlanDto
     * @return
     */
    @SatPermission(apiDesc = "删除计划信息", satellite = false)
    @PostMapping("/remove")
    public CommonResponse<?> remove(@RequestBody @Valid DeletePlanDto deletePlanDto) {
        BAssessmentPlans cacheData = assessmentPlansService.getById(deletePlanDto.getDataId());
        if (ObjectUtil.isNull(cacheData)) {
            return CommonResponse.errorID();
        }

        //任务锁定，必须走流程
        if (cacheData.isLock()) {
            EntityValidateUtil.valid(deletePlanDto.getNodeVos());
            cacheData.setHandleUserId(SpaceFusionStpUtil.getLoginId());
            assessmentPlansService.generateCallBack(cacheData,ProcessTypeEnum.DELETE,deletePlanDto.getNodeVos());
        } else {
            assessmentPlansService.lambdaUpdate()
                    .eq(BAssessmentPlans::getId, deletePlanDto.getDataId())
                    .eq(BAssessmentPlans::getDelFlag, DeleteFlagEnum.REMOVE)
                    .update();
        }
        return CommonResponse.success();
    }

    /**
     * 计划调整
     *
     * @param adjustPlanDTO
     * @return
     */
    @SatPermission(apiDesc = "计划调整", satellite = false)
    @PostMapping("/adjust")
    public CommonResponse<?> adjust(@RequestBody @Valid AdjustPlanDTO adjustPlanDTO) {
        BAssessmentPlans cacheData = assessmentPlansService.getById(adjustPlanDTO.getId());
        if (ObjectUtil.isNull(cacheData)) {
            return CommonResponse.errorID();
        }
        if (!cacheData.isLock()) {
            return CommonResponse.error("该任务未下发，禁止调整");
        }
        cacheData.setHandleUserId(SpaceFusionStpUtil.getLoginId());
        EntityValidateUtil.valid(adjustPlanDTO.getNodeVos());
        assessmentPlansService.generateCallBack(cacheData,adjustPlanDTO);
        return CommonResponse.success();
    }


    /**
     * 计划完成
     * @param nodeInfo
     * @return
     */
    @PostMapping("/complete")
    public CommonResponse<?> complete(@Valid @RequestBody CompletePlanDTO nodeInfo) {
        BAssessmentPlans cacheData = assessmentPlansService.getById(nodeInfo.getDataId());
        if (ObjectUtil.isNull(cacheData)) {
            return CommonResponse.errorID();
        }
        if(PlanStatusEnum.IN_PROGRESS.equals(cacheData.getStatus() ) || PlanStatusEnum.OVERDUE.equals(cacheData.getStatus() )){
            return CommonResponse.error("节点状态异常："+nodeInfo.getDataId());
        }
        if(PlanStatusEnum.OVERDUE.equals(cacheData.getStatus()) && ObjectUtil.isNull(nodeInfo.getDelayType())){
            return CommonResponse.error("节点延期，必须选择延期原因："+nodeInfo.getDataId());
        }
        cacheData.setHandleUserId(SpaceFusionStpUtil.getLoginId());
        assessmentPlansService.lambdaUpdate()
                .eq(BAssessmentPlans::getId, cacheData.getId())
                .set(BAssessmentPlans::getCompleteTime, LocalDateTimeUtil.now())
                .set(PlanStatusEnum.OVERDUE.equals(cacheData.getStatus()),BAssessmentPlans::getOverdueReason, nodeInfo.overdueReason())
                .update();
        assessmentPlansService.generateCallBack(cacheData,nodeInfo);
        return CommonResponse.success();
    }

    /**
     * 流程处理回调
     *
     * @return
     */
    @SatPermission(apiDesc = "流程处理回调", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/callBack")
    public CommonResponse<?> callBack(@RequestBody @Valid ProcessCallbackBO callbackBO) {
        //只有成功了，才会回调过来
        BAssessmentPlans cacheData = assessmentPlansService.lambdaQuery().eq(BAssessmentPlans::getProcessId, callbackBO.getProcessId()).one();
        if (ObjectUtil.isNull(cacheData)) {
            return CommonResponse.errorID();
        }
        switch (cacheData.getProcessType()){
            case ADJUST -> {
                AdjustPlanDTO adjustPlanDTO = JacksonUtil.parseObject(callbackBO.getCallbackData(),AdjustPlanDTO.class);
                assessmentPlansService.lambdaUpdate()
                        .eq(BAssessmentPlans::getId, cacheData.getId())
                        .set(BAssessmentPlans::isProcessLock, Boolean.FALSE)
                        .set( BAssessmentPlans::getStartDate, adjustPlanDTO.getStartDate())
                        .set( BAssessmentPlans::getEndDate, adjustPlanDTO.getEndDate())
                        .update();
            }
            case DELETE -> {
                assessmentPlansService.lambdaUpdate()
                        .eq(BAssessmentPlans::getId, cacheData.getId())
                        .set(BAssessmentPlans::getDelFlag, Boolean.TRUE)
                        .update();
            }
            case COMPLETE -> {
                assessmentPlansService.lambdaUpdate()
                        .eq(BAssessmentPlans::getId, cacheData.getId())
                        .set(BAssessmentPlans::isProcessLock, Boolean.FALSE)
                        .set(BAssessmentPlans::getStatus, PlanStatusEnum.IN_PROGRESS.equals(cacheData.getStatus() ) ? PlanStatusEnum.COMPLETED_ON_TIME : PlanStatusEnum.COMPLETED_LATE)
                        .update();
            }
            case CREATE -> {
                assessmentPlansService.lambdaUpdate()
                        .eq(BAssessmentPlans::getId, cacheData.getId())
                        .set(BAssessmentPlans::isLock, Boolean.TRUE)
                        .set(BAssessmentPlans::isProcessLock, Boolean.FALSE)
                        .update();
                assessmentPlansService.sendCardInfo(List.of(cacheData),PlanStatusEnum.STOP);
            }
        }
        return CommonResponse.success();
    }




}
