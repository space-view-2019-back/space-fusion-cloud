package com.ht.cloud.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.plan.*;
import com.ht.cloud.model.dto.template.QueryProcessTemplateDTO;
import com.ht.cloud.model.entity.BAssessmentPlans;
import com.ht.cloud.model.entity.BFileHistory;
import com.ht.cloud.model.entity.BModel;
import com.ht.cloud.model.entity.SAssessmentPlansLogs;
import com.ht.cloud.model.enums.PlanStatusEnum;
import com.ht.cloud.model.enums.PlanTypeEnum;
import com.ht.cloud.model.enums.ProcessTypeEnum;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.service.feign.SpaceFusionOfficePlatformFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreDictGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.file.RemoteFileCfg;
import com.sf.core.model.bo.process.ProcessCallbackBO;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.enums.OfficeStatusEnum;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.ExcelUtils;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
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
    private ISAssessmentPlansLogsService assessmentPlansLogsService;

    @Autowired
    private IBModelService modelService;

    @Autowired
    private IDCustomDictService customDictService;

    @Autowired
    private IBFileHistoryService fileHistoryService;

    @Autowired
    private IRedisService redisService;

    private final List<String> PLAN_ACCESS_SUFFIX = StrUtil.split("jpg|jpeg|png|gif|bmp|pdf|txt|doc|docx|xls|xlsx|ppt|pptx|csv", "|");

    private final List<String> ACCESS_IMPORT_SUFFIX = StrUtil.split("xls|xlsx", "|");

    @Autowired
    public SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    public SpaceFusionOfficePlatformFeignService spaceFusionOfficePlatformFeignService;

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
        if (!PLAN_ACCESS_SUFFIX.contains(prefix)) {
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
     * 计划模板下载地址
     *
     * @param planType 计划类型
     * @return
     */
    @PostMapping("/planAnalysisDemo")
    @SatPermission(apiDesc = "计划模板下载地址", satellite = false)
    public CommonResponse<String> planAnalysisDemo( @RequestParam PlanTypeEnum planType) {
        try{
         return CommonResponse.success( JacksonUtil.jsonToMap(customDictService.getValue("PLAN_ANALYSIS_DEMO_CONFIG"),PlanTypeEnum.class,String.class).get(planType) ) ;
        }catch (Exception e){
            return CommonResponse.error("暂不支持改类型下载："+ planType.getDesc());
        }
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
     * 计划解析
     *
     * @param file
     * @return
     */
    @PostMapping("/planAnalysis")
    @SatPermission(apiDesc = "计划解析文件上传", satellite = false)
    public CommonResponse<String> planAnalysis(
            @RequestParam PlanTypeEnum planType,
            @RequestParam MultipartFile file) {
        String fileNames = file.getOriginalFilename();
        String redisKey = String.format("%s_%s_%s", "importExcel", fileNames, StpUtil.getLoginIdAsLong());
        if (redisService.hasKey(redisKey)) {
            return CommonResponse.error(fileNames+" 正在导入,请勿重复操作");
        }
        redisService.set(redisKey, Boolean.TRUE.toString());
        //这里后面要根据系统部署在不同位置，要进行不同的存储
        String prefix = FileUtil.getSuffix(file.getOriginalFilename());
        if (!ACCESS_IMPORT_SUFFIX.contains(prefix)) {
            return CommonResponse.error("不支持的文件拓展: " + prefix);
        }
        Long currId = StpUtil.getLoginIdAsLong();
        /* 文件写入  */
        try {
            List<SfProcessNodeVo>  processNodeVos = spaceFusionOfficePlatformFeignService.queryProcessTemplate(QueryProcessTemplateDTO.makeVo(planType,SpaceFusionStpUtil.getLoginId())).getInfo();

            String nodeJson = JacksonUtil.toJsonString(processNodeVos);

            Map<String, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.getNameMapping(OfficeStatusEnum.WORK).getInfo();
            Map<String, Long> deptoVoMap = spaceFusionBasicFeignService.nameIdMapped().getInfo();

            //合同节点
            Map<String, Long>  contractMap = getPlanCodeMap(new QueryModelSelectVO(PlanTypeEnum.CONTRACT));
            Map<String, Long>  modelCodeMap = modelService.modelCodeMap();
            Map<String, Long>  yearCodeMap = getYearCodeMap(modelCodeMap);
            List<BAssessmentPlans> assessmentPlansList = new ArrayList<>();

            log.info("计划解析接收成功 ===>> {}", file.getOriginalFilename());
            List<ImportPlanDto> dataList = ExcelUtils.readerSheetData(file.getInputStream(), "计划列表", ImportPlanDto.class);
            if(CollectionUtil.isEmpty(dataList)){
                return CommonResponse.error("sheet 页码为【计划列表】无计划");
            }
            for (int idx = 0; idx < dataList.size(); idx++) {
                String showIdx = String.format("第几行 %s : ", idx + 1);
                ImportPlanDto importPlanDto = dataList.get(idx);
                try {
                    EntityValidateUtil.valid(importPlanDto);
                    BAssessmentPlans assessmentPlans = importPlanDto.transEty(planType, currId);

                    if (!modelCodeMap.containsKey(importPlanDto.getModelId())) {
                        return CommonResponse.error(String.format("%s %s 异常: %s", showIdx, "所属型号",importPlanDto.getModelId()));
                    }
                    assessmentPlans.setModelId(modelCodeMap.get(importPlanDto.getModelId()));
                    switch (planType) {
                        case ANNUAL -> {
                            if (!contractMap.containsKey(importPlanDto.getContractNode())) {
                                return CommonResponse.error(String.format("%s %s 异常: %s", showIdx, "合同节点",importPlanDto.getContractNode()));
                            }
                            assessmentPlans.setParentId(contractMap.get(importPlanDto.getContractNode()));
                            assessmentPlans.setProcessNodeVos(processNodeVos);
                        }
                        case MONTHLY -> {
                            if (StrUtil.isNotBlank(importPlanDto.getYearNode()) ) {
                                if(!yearCodeMap.containsKey(getYearCode(importPlanDto.getModelId(), importPlanDto.getYearNode()))){
                                    return CommonResponse.error(String.format("%s %s 异常: %s", showIdx, "年度节点", importPlanDto.getYearNode()));
                                }
                                assessmentPlans.setParentId(yearCodeMap.get(importPlanDto.getYearNode()));
                            }
                            if (StrUtil.isNotBlank(importPlanDto.getAddApproveId()) ) {
                                if(!userBasicInfoVoMap.containsKey(importPlanDto.getAddApproveId())){
                                    return CommonResponse.error(String.format("%s %s 异常: %s", showIdx, "添加校对人", importPlanDto.getAddApproveId()));
                                }
                                List<SfProcessNodeVo>  sendProcessNodeVos = JacksonUtil.jsonToList(nodeJson,SfProcessNodeVo.class);
                                sendProcessNodeVos.getLast().setHandleInfos(List.of(userBasicInfoVoMap.get(importPlanDto.getAddApproveId())));
                                assessmentPlans.setProcessNodeVos(sendProcessNodeVos);
                            }
                        }
                    }
                    if (!userBasicInfoVoMap.containsKey(importPlanDto.getCompletionApproveId())) {
                        return CommonResponse.error(String.format("%s %s 异常: %s", showIdx, "完成校对人", importPlanDto.getCompletionApproveId()));
                    }
                    assessmentPlans.setCompletionApproveId(userBasicInfoVoMap.get(importPlanDto.getCompletionApproveId()).getId());

                    if (!userBasicInfoVoMap.containsKey(importPlanDto.getResponsiblePersonId())) {
                        return CommonResponse.error(String.format("%s %s 异常: %s", showIdx, "责任人", importPlanDto.getResponsiblePersonId()));
                    }
                    assessmentPlans.setResponsiblePersonId(userBasicInfoVoMap.get(importPlanDto.getResponsiblePersonId()).getId());

                    if (!deptoVoMap.containsKey(importPlanDto.getResponsibleDepartmentId())) {
                        return CommonResponse.error(String.format("%s %s 异常: %s", showIdx, "责任部门", importPlanDto.getResponsibleDepartmentId()));
                    }
                    assessmentPlans.setResponsibleDepartmentId(deptoVoMap.get(importPlanDto.getResponsibleDepartmentId()));

                    assessmentPlansList.add(assessmentPlans);
                } catch (InvalidParamException e) {
                    return CommonResponse.error(String.format("%s %s", showIdx, e.getMessage()));
                }
            }
            assessmentPlansService.saveExcelList(assessmentPlansList);
            return CommonResponse.success(String.format("导入 %s 条计划成功",assessmentPlansList.size()));
        } catch (Exception e) {
            e.printStackTrace();
            return CommonResponse.error(file.getOriginalFilename() +" 解析失败!!!");
        }finally {
            redisService.del(redisKey);
        }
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
            assessmentPlansService.sendCardInfo(List.of(cacheData), PlanStatusEnum.STOP);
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
        if (SpaceFusionStpUtil.isCommonUser()) {
            dataInfo.setLoginId(StpUtil.getLoginIdAsLong());
        }
        if (dataInfo.isCenter()) {
            dataInfo.setPlanType(null);
            dataInfo.setHandleUserId(StpUtil.getLoginIdAsLong());
        } else if (ObjectUtil.isNull(dataInfo.getPlanType())) {
            return CommonResponse.error("计划类型必传");
        }
        Page<BAssessmentPlans> retPage = assessmentPlansService.listPage(dataInfo);
        if (CollectionUtil.isNotEmpty(retPage.getRecords())) {
            Set<Long> modelIdSet = retPage.getRecords().stream().map(BAssessmentPlans::getModelId).filter(ObjectUtil::isNotNull).collect(Collectors.toSet());
            if (CollectionUtil.isNotEmpty(modelIdSet)) {
                Map<Long, String> modelNameMap = modelService.lambdaQuery().in(BModel::getId, modelIdSet).list().stream().collect(Collectors.toMap(BModel::getId, BModel::getName));
                retPage.getRecords().stream().filter(item -> ObjectUtil.isNotNull(item.getModelId())).forEach(item -> {
                    item.setModelName(modelNameMap.get(item.getId()));
                });
            }
        }
        return CommonResponse.success(retPage);
    }


    public Map<String, Long> getPlanCodeMap(QueryModelSelectVO modelSelectVO) {
        return assessmentPlansService.lambdaQuery().select(BAssessmentPlans::getPlanContent, BAssessmentPlans::getId)
                .eq(BAssessmentPlans::getPlanType, modelSelectVO.getPlanType())
                .eq(ObjectUtil.isNotNull(modelSelectVO.getModelId()), BAssessmentPlans::getModelId, modelSelectVO.getModelId())
                .eq(BAssessmentPlans::isDataLock, Boolean.TRUE)
                .list()
                .stream()
                .collect(Collectors.toMap(BAssessmentPlans::getPlanContent, BAssessmentPlans::getId,(e1,e2)->e1));
    }

    public Map<String, Long> getYearCodeMap(Map<String, Long>  contractMap) {
        Map<Long,String> transMap = new HashMap<>();
        contractMap.forEach((key,val)->{
            transMap.put(val,key);
        });
        Map<String, Long> result = new HashMap<>();
        assessmentPlansService.lambdaQuery().select(BAssessmentPlans::getPlanContent, BAssessmentPlans::getId, BAssessmentPlans::getModelId)
                .eq(BAssessmentPlans::getPlanType, PlanTypeEnum.ANNUAL)
                .eq(BAssessmentPlans::isDataLock, Boolean.TRUE)
                .list()
                .forEach(item->{
                    result.put(getYearCode(transMap.get(item.getModelId()),item.getPlanContent()),item.getId());
                });
        return result;
    }

    public String getYearCode(String c,String y){
      return   String.format("%s@%s",c,y);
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
        completePlanDTO.setStartTime(cacheData.getStartDate());
        completePlanDTO.initDescription();
        completePlanDTO.setEndTime(LocalDate.now());
        cacheData.setHandleUserId(SpaceFusionStpUtil.getLoginId());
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
                        .set(BAssessmentPlans::getStatus, adjustPlanDTO.getEndDate().isAfter(LocalDate.now()) ? PlanStatusEnum.OVERDUE : PlanStatusEnum.IN_PROGRESS)
                        .set(BAssessmentPlans::getStartDate, adjustPlanDTO.getStartDate())
                        .set(BAssessmentPlans::getEndDate, adjustPlanDTO.getEndDate())
                        .update();
            }
            case DELETE -> {
                assessmentPlansService.lambdaUpdate()
                        .eq(BAssessmentPlans::getId, cacheData.getId())
                        .set(BAssessmentPlans::getDelFlag, DeleteFlagEnum.REMOVE)
                        .update();
                assessmentPlansService.sendCardInfo(List.of(cacheData), PlanStatusEnum.STOP);
            }
            case COMPLETE -> {
                assessmentPlansService.lambdaUpdate()
                        .eq(BAssessmentPlans::getId, cacheData.getId())
                        .set(BAssessmentPlans::isProcessLock, Boolean.FALSE)
                        .set(BAssessmentPlans::getProcessStatus, SfProcessStatusEnum.COMPLETED)
                        .set(BAssessmentPlans::getStatus, PlanStatusEnum.IN_PROGRESS.equals(cacheData.getStatus()) ? PlanStatusEnum.COMPLETED_ON_TIME : PlanStatusEnum.COMPLETED_LATE)
                        .update();
                CompletePlanDTO completePlanDTO = JacksonUtil.parseObject(callbackBO.getCallbackData(), CompletePlanDTO.class);
                assessmentPlansService.lambdaUpdate()
                        .set(BAssessmentPlans::isProcessLock, Boolean.FALSE)
                        .eq(BAssessmentPlans::getId, cacheData.getId())
                        .set(BAssessmentPlans::getCompleteStartDate, completePlanDTO.getStartTime())
                        .set(BAssessmentPlans::getCompleteEndDate, LocalDate.now())
                        .set(BAssessmentPlans::getDelayType, completePlanDTO.getDelayType())
                        .set(BAssessmentPlans::getDelayDesc, completePlanDTO.getDelayDesc())
                        .set(PlanStatusEnum.OVERDUE.equals(cacheData.getStatus()), BAssessmentPlans::getOverdueReason, completePlanDTO.overdueReason())
                        .update();
            }
            case CREATE, EDIT -> {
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
        return CommonResponse.success(transMapToSelect(getPlanCodeMap(selectVO)));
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

    /**
     * 添加工作日志
     *
     * @param addPlanLogsDto 工作日子实体
     * @return 添加结果
     */
    @SatPermission(apiDesc = "添加工作日志", satellite = false, type = ApiTypeEnum.PUBLIC_API)
    @PostMapping("addLogs")
    public CommonResponse<?> addLogs(@RequestBody @Valid AddPlanLogsDto addPlanLogsDto) {
        BAssessmentPlans assessmentPlans = assessmentPlansService.getById(addPlanLogsDto.getPlanId());
        if (ObjectUtil.isNull(assessmentPlans)) {
            return CommonResponse.errorID();
        }
        if (PlanStatusEnum.OVERDUE.equals(assessmentPlans.getStatus()) && ObjectUtil.isNull(addPlanLogsDto.getPlanDate())) {
            return CommonResponse.error("计划逾期，计划完成时间必填");
        }
        assessmentPlansLogsService.save(addPlanLogsDto.transEty(assessmentPlans, SpaceFusionStpUtil.getLoginId()));
        return CommonResponse.success();
    }

    /**
     * 工作日志列表
     *
     * @param planId 计划ID
     * @return @see SAssessmentPlansLogs
     */
    @SatPermission(apiDesc = "工作日志列表", satellite = false, type = ApiTypeEnum.PUBLIC_API)
    @PostMapping("logList")
    public CommonResponse<List<SAssessmentPlansLogs>> logList(@RequestParam Long planId) {
        return CommonResponse.success(assessmentPlansLogsService.lambdaQuery()
                .eq(SAssessmentPlansLogs::getPlanId, planId)
                .orderByDesc(SAssessmentPlansLogs::getCreatedAt)
                .list());
    }
}
