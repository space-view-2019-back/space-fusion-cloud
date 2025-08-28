package com.ht.cloud.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.plan.*;
import com.ht.cloud.model.entity.BAssessmentPlans;
import com.ht.cloud.model.entity.BFileHistory;
import com.ht.cloud.model.entity.BModel;
import com.ht.cloud.model.enums.PlanStatusEnum;
import com.ht.cloud.model.enums.PlanTypeEnum;
import com.ht.cloud.model.enums.ProcessTypeEnum;
import com.ht.cloud.service.IBAssessmentPlansService;
import com.ht.cloud.service.IBFileHistoryService;
import com.ht.cloud.service.IBModelService;
import com.ht.cloud.service.IDCustomDictService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreDictGlobalConstant;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.file.RemoteFileCfg;
import com.sf.core.model.bo.process.ProcessCallbackBO;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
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

    @Autowired
    private IBModelService modelService;

    @Autowired
    private IDCustomDictService customDictService;

    @Autowired
    private IBFileHistoryService fileHistoryService;

    private final List<String> accessSuffix = StrUtil.split("jpg|jpeg|png|gif|bmp|pdf|txt|doc|docx|xls|xlsx|ppt|pptx|csv", "|");

    /**
     * 文件远程上传
     *
     * @param file
     * @return
     */
    @PostMapping("/addRemoteFile")
    @SatPermission(apiDesc = "远程文件上传", satellite = false)
    public CommonResponse<String> addFile(
            @RequestParam Long planId,
            @RequestParam MultipartFile file) {
        //这里后面要根据系统部署在不同位置，要进行不同的存储
        String prefix = FileUtil.getSuffix(file.getOriginalFilename());
        if (!accessSuffix.contains(prefix)) {
            return CommonResponse.error("不支持的文件拓展: " + prefix);
        }
        long currId = StpUtil.getLoginIdAsLong();
        RemoteFileCfg remoteFileCfg = JacksonUtil.parseObject(customDictService.getValue(SfCoreDictGlobalConstant.REMOTE_FILE_CFG), RemoteFileCfg.class);
        File tempFile = new File(remoteFileCfg.getStoragePath() + IdUtil.getSnowflake().nextIdStr() + "_" + file.getOriginalFilename());
        /* 文件写入  */
        if (ObjectUtil.isNotNull(file)) {
            try {
                file.transferTo(tempFile);
                log.info("接收成功 {} ===>> {}", file.getOriginalFilename(), tempFile.getPath());

                fileHistoryService.save(BFileHistory.builder()
                        .dataId(planId)
                        .fileName(file.getOriginalFilename())
                        .filePath(tempFile.getName())
                        .createTime(LocalDateTime.now())
                        .createId(currId)
                        .build());
            } catch (IOException e) {
                log.error("报告上传失败！", e);
            }
        }
        return CommonResponse.success(remoteFileCfg.getHostPath() + tempFile.getName());
    }


    /**
     * 文件列表
     *
     * @param planId
     * @return
     */
    @PostMapping("/fileList")
    @SatPermission(apiDesc = "文件列表", satellite = false)
    public CommonResponse<List<BFileHistory>> fileList(@RequestParam Long planId) {
        List<BFileHistory> fileHistoryList = fileHistoryService.lambdaQuery().eq(BFileHistory::getDataId, planId).list();
        RemoteFileCfg remoteFileCfg = JacksonUtil.parseObject(customDictService.getValue(SfCoreDictGlobalConstant.REMOTE_FILE_CFG), RemoteFileCfg.class);
        fileHistoryList.forEach(item -> item.setFilePath(remoteFileCfg.getHostPath() + item.getFilePath()));
        return CommonResponse.success(fileHistoryList);
    }

    /**
     * 删除附件
     *
     * @param fileHistoryId
     * @return
     */
    @PostMapping("/removeFile")
    @SatPermission(apiDesc = "删除附件", satellite = false)
    public CommonResponse<Boolean> removeFile(@RequestParam Long fileHistoryId) {
        return CommonResponse.success(fileHistoryService.removeById(fileHistoryId));
    }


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
            cacheData.setHandleUserId(data.getHandleUserId());
            assessmentPlansService.updateById(data);
            assessmentPlansService.generateCallBack(cacheData, ProcessTypeEnum.EDIT, dataInfo.getNodeVos());
        } else {
            assessmentPlansService.save(data);
            //远程调用，发起审批
            assessmentPlansService.generateCallBack(data, ProcessTypeEnum.CREATE, dataInfo.getNodeVos());
        }
        return CommonResponse.success();
    }


    /**
     * 计划列表
     *
     * @param dataInfo
     * @return
     */
    @SatPermission(apiDesc = "计划列表", satellite = false)
    @PostMapping("/listPage")
    public CommonResponse<Page<BAssessmentPlans>> listPage(@Valid @RequestBody QueryPlanDTO dataInfo) {
        if(!SpaceFusionStpUtil.isCommonUser()){
            dataInfo.setLoginId(StpUtil.getLoginIdAsLong());
        }
        if(dataInfo.isCenter()){
            dataInfo.setPlanType(null);
            dataInfo.setHandleUserId(StpUtil.getLoginIdAsLong());
        }else if(ObjectUtil.isNull(dataInfo.getPlanType())){
            return CommonResponse.error("计划类型必传");
        }
        Page<BAssessmentPlans> retPage = assessmentPlansService.listPage(dataInfo);
        if (CollectionUtil.isNotEmpty(retPage.getRecords())) {
            Set<Long> modelIdSet = retPage.getRecords().stream().map(BAssessmentPlans::getModelId).filter(ObjectUtil::isNotNull).collect(Collectors.toSet());
            if(CollectionUtil.isNotEmpty(modelIdSet)){
                Map<Long, String> modelNameMap = modelService.lambdaQuery().in(BModel::getId, modelIdSet).list().stream().collect(Collectors.toMap(BModel::getId, BModel::getName));
                retPage.getRecords().stream().filter(item -> ObjectUtil.isNotNull(item.getModelId())).forEach(item -> {
                    item.setModelName(modelNameMap.get(item.getId()));
                });
            }
        }
        return CommonResponse.success(assessmentPlansService.listPage(dataInfo));
    }


    public Map<String, Long> getModelCodeMap(PlanTypeEnum planType) {
        return assessmentPlansService.lambdaQuery().select(BAssessmentPlans::getPlanContent, BAssessmentPlans::getId)
                .eq(BAssessmentPlans::getPlanType, planType)
                .eq(BAssessmentPlans::isDataLock, Boolean.TRUE)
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
        if (cacheData.isDataLock()) {
            EntityValidateUtil.valid(deletePlanDto.getNodeVos());
            cacheData.setHandleUserId(SpaceFusionStpUtil.getLoginId());
            assessmentPlansService.generateCallBack(cacheData, ProcessTypeEnum.DELETE, deletePlanDto.getNodeVos());
        } else {
            assessmentPlansService.lambdaUpdate()
                    .eq(BAssessmentPlans::getId, deletePlanDto.getDataId())
                    .set(BAssessmentPlans::getDelFlag, DeleteFlagEnum.REMOVE)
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
        if (!cacheData.isDataLock()) {
            return CommonResponse.error("该任务未下发，禁止调整");
        }
        cacheData.setHandleUserId(SpaceFusionStpUtil.getLoginId());
        EntityValidateUtil.valid(adjustPlanDTO.getNodeVos());
        adjustPlanDTO.initDescription();
        assessmentPlansService.generateCallBack(cacheData, adjustPlanDTO);
        return CommonResponse.success();
    }

    /**
     * 计划完成
     *
     * @param completePlanDTO
     * @return
     */
    @SatPermission(apiDesc = "计划完成", satellite = false)
    @PostMapping("/complete")
    public CommonResponse<?> complete(@Valid @RequestBody CompletePlanDTO completePlanDTO) {
        BAssessmentPlans cacheData = assessmentPlansService.getById(completePlanDTO.getDataId());
        if (ObjectUtil.isNull(cacheData)) {
            return CommonResponse.errorID();
        }
        if (!cacheData.isDataLock()) {
            return CommonResponse.error("该任务未下发，禁止完成");
        }
        if (!PlanStatusEnum.IN_PROGRESS.equals(cacheData.getStatus()) && !PlanStatusEnum.OVERDUE.equals(cacheData.getStatus())) {
            return CommonResponse.error("节点状态异常：" + completePlanDTO.getDataId());
        }
        if (PlanStatusEnum.OVERDUE.equals(cacheData.getStatus())
                && ObjectUtil.isNull(completePlanDTO.getDelayType())) {
            return CommonResponse.error("节点延期，必须选择延期原因：" + completePlanDTO.getDataId());
        }
        completePlanDTO.initDescription();
        cacheData.setHandleUserId(SpaceFusionStpUtil.getLoginId());
        assessmentPlansService.lambdaUpdate()
                .eq(BAssessmentPlans::getId, cacheData.getId())
                .set(BAssessmentPlans::getCompleteStartDate, completePlanDTO.getStartTime())
                .set(BAssessmentPlans::getCompleteEndDate, LocalDate.now())
                .set(BAssessmentPlans::getDelayType, completePlanDTO.getDelayType())
                .set(BAssessmentPlans::getDelayDesc, completePlanDTO.getDelayDesc())
                .set(PlanStatusEnum.OVERDUE.equals(cacheData.getStatus()), BAssessmentPlans::getOverdueReason, completePlanDTO.overdueReason())
                .update();
        assessmentPlansService.generateCallBack(cacheData, completePlanDTO);
        return CommonResponse.success();
    }

    /**
     * 流程处理回调(成功)
     *
     * @return
     */
    @SatPermission(apiDesc = "流程处理回调(成功)", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/successCallBack")
    public CommonResponse<?> successCallBack(@RequestBody @Valid ProcessCallbackBO callbackBO) {
        log.info("流程处理回调(成功) {}", callbackBO);
        //只有成功了，才会回调过来
        BAssessmentPlans cacheData = assessmentPlansService.lambdaQuery().eq(BAssessmentPlans::getProcessId, callbackBO.getProcessId()).one();
        if (ObjectUtil.isNull(cacheData)) {
            return CommonResponse.errorID();
        }
        switch (cacheData.getProcessType()) {
            case ADJUST -> {
                AdjustPlanDTO adjustPlanDTO = JacksonUtil.parseObject(callbackBO.getCallbackData(), AdjustPlanDTO.class);
                assessmentPlansService.lambdaUpdate()
                        .eq(BAssessmentPlans::getId, cacheData.getId())
                        .set(BAssessmentPlans::isProcessLock, Boolean.FALSE)
                        .set(BAssessmentPlans::getProcessStatus, SfProcessStatusEnum.COMPLETED)
                        .set(BAssessmentPlans::getStartDate, adjustPlanDTO.getStartDate())
                        .set(BAssessmentPlans::getEndDate, adjustPlanDTO.getEndDate())
                        .update();
            }
            case DELETE -> {
                assessmentPlansService.lambdaUpdate()
                        .eq(BAssessmentPlans::getId, cacheData.getId())
                        .set(BAssessmentPlans::getDelFlag, DeleteFlagEnum.REMOVE)
                        .update();
            }
            case COMPLETE -> {
                assessmentPlansService.lambdaUpdate()
                        .eq(BAssessmentPlans::getId, cacheData.getId())
                        .set(BAssessmentPlans::isProcessLock, Boolean.FALSE)
                        .set(BAssessmentPlans::getProcessStatus,  SfProcessStatusEnum.COMPLETED)
                        .set(BAssessmentPlans::getStatus, PlanStatusEnum.IN_PROGRESS.equals(cacheData.getStatus()) ? PlanStatusEnum.COMPLETED_ON_TIME : PlanStatusEnum.COMPLETED_LATE)
                        .update();
            }
            case CREATE,EDIT -> {
                assessmentPlansService.lambdaUpdate()
                        .eq(BAssessmentPlans::getId, cacheData.getId())
                        .set(BAssessmentPlans::isDataLock, Boolean.TRUE)
                        .set(BAssessmentPlans::isProcessLock, Boolean.FALSE)
                        .set(BAssessmentPlans::getProcessStatus, SfProcessStatusEnum.COMPLETED)
                        .update();
                assessmentPlansService.sendCardInfo(List.of(cacheData), PlanStatusEnum.IN_PROGRESS);
            }
        }
        return CommonResponse.success();
    }


    /**
     * 流程处理回调(失败)
     *
     * @return
     */
    @SatPermission(apiDesc = "流程处理回调(失败)", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/failCallBack")
    public CommonResponse<?> failCallBack(@RequestBody @Valid ProcessCallbackBO callbackBO) {
        return cancelCallBack(callbackBO, SfProcessStatusEnum.REJECTED);
    }

    /**
     * 流程处理回调(取消)
     *
     * @return
     */
    @SatPermission(apiDesc = "流程处理回调(取消)", satellite = false, type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/cancelCallBack")
    public CommonResponse<?> cancelCallBack(@RequestBody @Valid ProcessCallbackBO callbackBO) {
        return cancelCallBack(callbackBO, SfProcessStatusEnum.REVOKED);
    }

    public CommonResponse<?> cancelCallBack(ProcessCallbackBO callbackBO, SfProcessStatusEnum processStatus) {
        log.info("流程处理回调({}) {}", callbackBO, processStatus.getDesc());
        //只有成功了，才会回调过来
        BAssessmentPlans cacheData = assessmentPlansService.lambdaQuery().eq(BAssessmentPlans::getProcessId, callbackBO.getProcessId()).one();
        if (ObjectUtil.isNull(cacheData)) {
            return CommonResponse.errorID();
        }
        assessmentPlansService.lambdaUpdate()
                .eq(BAssessmentPlans::getId, cacheData.getId())
                .set(BAssessmentPlans::isProcessLock, Boolean.FALSE)
                .set(BAssessmentPlans::getProcessStatus, processStatus)
                .update();
        return CommonResponse.success();
    }

    /*===========下拉列表=============*/

    /**
     * 计划下拉列表
     *
     * @return
     */
    @SatPermission(apiDesc = "计划下拉列表", satellite = false)
    @PostMapping("/planSelectList")
    public CommonResponse<List<VueSelectVO>> planSelectList(@RequestBody @Valid QueryModelSelectVO selectVO) {
        return CommonResponse.success(transMapToSelect(getModelCodeMap(selectVO.getPlanType())));
    }

    /**
     * 型号+年度 下拉列表
     *
     * @return
     */
    @SatPermission(apiDesc = "型号+年度 下拉列表", satellite = false)
    @PostMapping("yearSelectList")
    public CommonResponse<List<VueSelectVO>> yearSelectList() {
        List<VueSelectVO> vueSelectVOS = new ArrayList<>();
        Map<Long, List<BAssessmentPlans>> plansGroupMap =
                assessmentPlansService.lambdaQuery()
                        .eq(BAssessmentPlans::getPlanType, PlanTypeEnum.ANNUAL)
                        .eq(BAssessmentPlans::isDataLock, Boolean.TRUE)
                        .list().stream().collect(Collectors.groupingBy(BAssessmentPlans::getModelId));
        modelService.list().forEach(model -> {
            List<BAssessmentPlans> plansList = plansGroupMap.get(model.getId());

            if (CollectionUtil.isNotEmpty(plansList)) {
                VueSelectVO vo1 = VueSelectVO.makeDtl(model.getName(), model.getId());
                plansList.forEach(plans -> {
                    vo1.getChildren().add(VueSelectVO.makeVo(plans.getPlanContent(), plans.getId()));
                });
                vueSelectVOS.add(vo1);
            }
        });
        return CommonResponse.success(vueSelectVOS);
    }

}
