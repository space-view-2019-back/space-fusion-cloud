package com.ht.cloud.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.thread.ThreadUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.bo.plan.EqualPlanBO;
import com.ht.cloud.model.dto.excel.*;
import com.ht.cloud.model.dto.plan.*;
import com.ht.cloud.model.dto.template.QueryProcessTemplateDTO;
import com.ht.cloud.model.entity.BAssessmentPlans;
import com.ht.cloud.model.entity.BFileHistory;
import com.ht.cloud.model.entity.BModel;
import com.ht.cloud.model.entity.SAssessmentPlansLogs;
import com.ht.cloud.model.vo.ContractPlanVO;
import com.ht.cloud.model.enums.PlanStatusEnum;
import com.ht.cloud.model.enums.PlanTypeEnum;
import com.ht.cloud.model.enums.ProcessTypeEnum;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.service.feign.SpaceFusionOfficePlatformFeignService;
import com.ht.cloud.util.ServiceUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfCoreDictGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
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
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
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
    @SatPermission(apiDesc = "远程文件上传")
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
    @SatPermission(apiDesc = "计划模板下载地址")
    public CommonResponse<String> planAnalysisDemo(@RequestParam PlanTypeEnum planType) {
        try {
            return CommonResponse.success(JacksonUtil.jsonToMap(customDictService.getValue("PLAN_ANALYSIS_DEMO_CONFIG"), PlanTypeEnum.class, String.class).get(planType));
        } catch (Exception e) {
            return CommonResponse.error("暂不支持改类型下载：" + planType.getDesc());
        }
    }


    /**
     * 文件列表
     *
     * @param planId
     * @return
     */
    @PostMapping("/fileList")
    @SatPermission(apiDesc = "文件列表")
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
    @SatPermission(apiDesc = "计划解析文件上传")
    public CommonResponse<String> planAnalysis(
            @RequestParam PlanTypeEnum planType,
            @RequestParam MultipartFile file) {
        String fileNames = file.getOriginalFilename();
        String redisKey = String.format("%s_%s_%s", "importExcel", fileNames, StpUtil.getLoginIdAsLong());
        if (redisService.hasKey(redisKey)) {
            return CommonResponse.error(fileNames + " 正在导入,请勿重复操作");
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
            List<SfProcessNodeVo> processNodeVos = spaceFusionOfficePlatformFeignService.queryProcessTemplate(QueryProcessTemplateDTO.makeVo(planType, SpaceFusionStpUtil.getLoginId())).getInfo();

            String nodeJson = JacksonUtil.toJsonString(processNodeVos);

            Map<String, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.getUserNameMapping(OfficeStatusEnum.WORK).getInfo();
            Map<String, Long> deptoVoMap = spaceFusionBasicFeignService.nameIdMapped().getInfo();

            //合同节点
            Map<String, Long> contractMap = getPlanCodeMap(new QueryModelSelectVO(PlanTypeEnum.CONTRACT));
            Map<String, Long> modelCodeMap = modelService.modelCodeMap();
            Map<String, Long> yearCodeMap = getYearCodeMap(modelCodeMap);
            List<BAssessmentPlans> assessmentPlansList = new ArrayList<>();

            log.info("计划解析接收成功 ===>> {}", file.getOriginalFilename());
            List<?> dataList = ExcelUtils.readerSheetData(file.getInputStream(), "计划列表", planType.getCls());
            if (CollectionUtil.isEmpty(dataList)) {
                return CommonResponse.error("sheet 页码为【计划列表】无计划");
            }
            for (int idx = 0; idx < dataList.size(); idx++) {
                String showIdx = String.format("第 %s 行 : ", idx + 1);
                ImportPlanBaseDto importPlanBaseDto = (ImportPlanBaseDto) dataList.get(idx);
                try {
                    EntityValidateUtil.valid(importPlanBaseDto);
                    BAssessmentPlans assessmentPlans = importPlanBaseDto.transEty(planType, currId);
                    assessmentPlans.setProcessNodeVos(processNodeVos);
                    switch (planType) {
                        case ANNUAL -> {
                            ImportAnnualDto transDto = (ImportAnnualDto) importPlanBaseDto;
                            EntityValidateUtil.valid(transDto);
                            if (!modelCodeMap.containsKey(transDto.getModelId())) {
                                return CommonResponse.error(String.format("%s %s 异常: %s", showIdx, "所属型号", transDto.getModelId()));
                            }
                            assessmentPlans.setModelId(modelCodeMap.get(transDto.getModelId()));
                            if (!contractMap.containsKey(transDto.getContractNode())) {
                                return CommonResponse.error(String.format("%s %s 异常: %s", showIdx, "合同节点", transDto.getContractNode()));
                            }
                            assessmentPlans.setParentId(contractMap.get(transDto.getContractNode()));
                        }
                        case MONTHLY -> {
                            ImportMonthlyDto transDto = (ImportMonthlyDto) importPlanBaseDto;
                            EntityValidateUtil.valid(transDto);
                            if (!modelCodeMap.containsKey(transDto.getModelId())) {
                                return CommonResponse.error(String.format("%s %s 异常: %s", showIdx, "所属型号", transDto.getModelId()));
                            }
                            assessmentPlans.setModelId(modelCodeMap.get(transDto.getModelId()));
                            if (StrUtil.isNotBlank(transDto.getYearNode())) {
                                if (!yearCodeMap.containsKey(getYearCode(transDto.getModelId(), transDto.getYearNode()))) {
                                    return CommonResponse.error(String.format("%s %s 异常: %s", showIdx, "年度节点", transDto.getYearNode()));
                                }
                                assessmentPlans.setParentId(yearCodeMap.get(transDto.getYearNode()));
                            }
                            if (!userBasicInfoVoMap.containsKey(transDto.getAddApproveId())) {
                                return CommonResponse.error(String.format("%s %s 异常: %s", showIdx, "创建校对人", transDto.getAddApproveId()));
                            }
                            List<SfProcessNodeVo> sendProcessNodeVos = JacksonUtil.jsonToList(nodeJson, SfProcessNodeVo.class);
                            UserBasicInfoVo basicInfoVo = userBasicInfoVoMap.get(transDto.getAddApproveId());
                            sendProcessNodeVos.getLast().setHandleInfos(List.of(basicInfoVo));
                            assessmentPlans.setProcessNodeVos(sendProcessNodeVos);
                            assessmentPlans.setUpdateApproveId(basicInfoVo.getId());
                        }
                        case CONTRACT -> {
                            ImportContractDto transDto = (ImportContractDto) importPlanBaseDto;
                            EntityValidateUtil.valid(transDto);
                            if (!modelCodeMap.containsKey(transDto.getModelId())) {
                                return CommonResponse.error(String.format("%s %s 异常: %s", showIdx, "所属型号", transDto.getModelId()));
                            }
                            assessmentPlans.setModelId(modelCodeMap.get(transDto.getModelId()));
                        }
                        case AEROSPACE -> {
                            EntityValidateUtil.valid((ImportAerospaceDto) importPlanBaseDto);
                        }
                        case DEPARTMENT -> {
                            EntityValidateUtil.valid((ImportDepartmentDto) importPlanBaseDto);
                        }
                    }
                    if (!userBasicInfoVoMap.containsKey(importPlanBaseDto.getCompletionApproveId())) {
                        return CommonResponse.error(String.format("%s %s 异常: %s", showIdx, "完成校对人", importPlanBaseDto.getCompletionApproveId()));
                    }
                    assessmentPlans.setCompletionApproveId(userBasicInfoVoMap.get(importPlanBaseDto.getCompletionApproveId()).getId());

                    if (!userBasicInfoVoMap.containsKey(importPlanBaseDto.getResponsiblePersonId())) {
                        return CommonResponse.error(String.format("%s %s 异常: %s", showIdx, "责任人", importPlanBaseDto.getResponsiblePersonId()));
                    }
                    assessmentPlans.setResponsiblePersonId(userBasicInfoVoMap.get(importPlanBaseDto.getResponsiblePersonId()).getId());

                    if (!deptoVoMap.containsKey(importPlanBaseDto.getResponsibleDepartmentId())) {
                        return CommonResponse.error(String.format("%s %s 异常: %s", showIdx, "责任部门", importPlanBaseDto.getResponsibleDepartmentId()));
                    }
                    assessmentPlans.setResponsibleDepartmentId(deptoVoMap.get(importPlanBaseDto.getResponsibleDepartmentId()));
                    assessmentPlansList.add(assessmentPlans);
                } catch (InvalidParamException e) {
                    return CommonResponse.error(String.format("%s %s", showIdx, e.getMessage()));
                }
            }
            assessmentPlansService.saveExcelList(assessmentPlansList);
            return CommonResponse.success(String.format("导入 %s 条计划成功", assessmentPlansList.size()));
        } catch (Exception e) {
            e.printStackTrace();
            return CommonResponse.error(file.getOriginalFilename() + " 解析失败!!!");
        } finally {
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
    @SatPermission(apiDesc = "删除附件")
    public CommonResponse<Boolean> removeFile(@RequestParam Long fileHistoryId) {
        return CommonResponse.success(fileHistoryService.removeById(fileHistoryId));
    }


    /**
     * 保存计划信息
     *
     * @param dataInfo
     * @return
     */
    @SatPermission(apiDesc = "编辑计划信息")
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

            Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.getBasicInfoAll().getInfo();
            Map<Long, String> userDeptInfo = spaceFusionBasicFeignService.nameMapped().getInfo();

            List<EqualPlanBO> equalPlanBOS = ServiceUtil.equalPlan(cacheData.equalPlanBos(userBasicInfoVoMap, userDeptInfo), data.equalPlanBos(userBasicInfoVoMap, userDeptInfo));
            if (CollectionUtil.isEmpty(equalPlanBOS)) {
                return CommonResponse.error("计划未发生改变");
            }
            dataInfo.getNodeVos().getFirst().setDescription(toDesc(equalPlanBOS));
            cacheData.setHandleUserId(data.getHandleUserId());
            assessmentPlansService.sendCardInfo(List.of(cacheData), PlanStatusEnum.STOP);
            assessmentPlansService.updateById(data);
            aerospaceHandle(cacheData, data.getProcessNodeVos());
            assessmentPlansService.generateCallBack(data, ProcessTypeEnum.EDIT, dataInfo.getNodeVos());
        } else {
            assessmentPlansService.save(data);
            //远程调用，发起审批
            assessmentPlansService.generateCallBack(data, ProcessTypeEnum.CREATE, dataInfo.getNodeVos());
        }
        return CommonResponse.success();
    }

    private String toDesc(List<EqualPlanBO> equalPlanBOS) {
        StringBuilder desc = new StringBuilder("计划修改，原数据内容如下 </br>");
        equalPlanBOS.forEach(item -> {
            desc.append(item.getFiled()).append(":").append(item.getVal()).append("</br>");
        });
        return desc.toString();
    }


    private void aerospaceHandle(BAssessmentPlans assessmentPlans, List<SfProcessNodeVo> nodeVos) {
        //如果是【部门管理专用】，所有的审批人一定是计划的创建人
        if (PlanTypeEnum.AEROSPACE.equals(assessmentPlans.getPlanType())) {
            nodeVos.getLast().setHandleInfos(List.of(spaceFusionBasicFeignService.getBasicInfoAll().getInfo().get(assessmentPlans.getCreatedBy())));
        }
    }

    /**
     * 计划列表
     *
     * @param dataInfo
     * @return
     */
    @SatPermission(apiDesc = "计划列表")
    @PostMapping("/listPage")
    public CommonResponse<Page<BAssessmentPlans>> listPage(@Valid @RequestBody QueryPlanDTO dataInfo) {
//        if (SpaceFusionStpUtil.isCommonUser()) {
//            dataInfo.setLoginId(StpUtil.getLoginIdAsLong());
//        }
        if (dataInfo.isCenter()) {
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
            Set<Long> logsSet = retPage.getRecords().stream().map(BAssessmentPlans::getLastLogId).filter(ObjectUtil::isNotNull).collect(Collectors.toSet());
            if (CollectionUtil.isNotEmpty(logsSet)) {
                Map<Long, SAssessmentPlansLogs> logsMap = assessmentPlansLogsService.lambdaQuery().in(SAssessmentPlansLogs::getId, logsSet).list().stream().collect(Collectors.toMap(SAssessmentPlansLogs::getId, Function.identity()));
                retPage.getRecords().stream().filter(item -> ObjectUtil.isNotNull(item.getLastLogId())).forEach(item -> {
                    SAssessmentPlansLogs logs = logsMap.get(item.getLastLogId());
                    if (ObjectUtil.isNotNull(logs)) {
                        StringBuilder sb = new StringBuilder();
                        sb.append("描述：").append(logs.getPlanDesc());
                        if (ObjectUtil.isNotNull(logs.getPlanDate())) {
                            sb.append("</br> 预计完成时间：").append(LocalDateTimeUtil.formatNormal(logs.getPlanDate()));
                        }
                        item.setLastLog(sb.toString());
                    }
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
                .eq(BAssessmentPlans::getDelFlag, DeleteFlagEnum.NORMAL)
                .list()
                .stream()
                .collect(Collectors.toMap(BAssessmentPlans::getPlanContent, BAssessmentPlans::getId, (e1, e2) -> e1));
    }

    public Map<String, Long> getYearCodeMap(Map<String, Long> contractMap) {
        Map<Long, String> transMap = new HashMap<>();
        contractMap.forEach((key, val) -> {
            transMap.put(val, key);
        });
        Map<String, Long> result = new HashMap<>();
        assessmentPlansService.lambdaQuery().select(BAssessmentPlans::getPlanContent, BAssessmentPlans::getId, BAssessmentPlans::getModelId)
                .eq(BAssessmentPlans::getPlanType, PlanTypeEnum.ANNUAL)
                .eq(BAssessmentPlans::isDataLock, Boolean.TRUE)
                .list()
                .forEach(item -> {
                    result.put(getYearCode(transMap.get(item.getModelId()), item.getPlanContent()), item.getId());
                });
        return result;
    }

    public String getYearCode(String c, String y) {
        return String.format("%s@%s", c, y);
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
    @SatPermission(apiDesc = "删除计划信息")
    @PostMapping("/remove")
    public CommonResponse<?> remove(@RequestBody @Valid DeletePlanDto deletePlanDto) {
        BAssessmentPlans cacheData = assessmentPlansService.getById(deletePlanDto.getDataId());
        if (ObjectUtil.isNull(cacheData)) {
            return CommonResponse.errorID();
        }
        //任务锁定，必须走流程
        if (cacheData.isDataLock()) {
            aerospaceHandle(cacheData, deletePlanDto.getNodeVos());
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
    @SatPermission(apiDesc = "计划调整")
    @PostMapping("/adjust")
    public CommonResponse<?> adjust(@RequestBody @Valid AdjustPlanDTO adjustPlanDTO) {
        BAssessmentPlans cacheData = assessmentPlansService.getById(adjustPlanDTO.getId());
        if (ObjectUtil.isNull(cacheData)) {
            return CommonResponse.errorID();
        }
        if (!cacheData.isDataLock()) {
            return CommonResponse.error("该任务未下发，禁止调整");
        }
        aerospaceHandle(cacheData, adjustPlanDTO.getNodeVos());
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
    @SatPermission(apiDesc = "计划完成")
    @PostMapping("/complete")
    public CommonResponse<?> complete(@Valid @RequestBody CompletePlanDTO completePlanDTO) {
        BAssessmentPlans cacheData = assessmentPlansService.getById(completePlanDTO.getDataId());
        if (ObjectUtil.isNull(cacheData)) {
            return CommonResponse.errorID();
        }
        if (!cacheData.isDataLock()) {
            return CommonResponse.error("该任务未下发，禁止完成");
        }
        if (!PlanStatusEnum.IN_PROGRESS.equals(cacheData.getStatus()) && !PlanStatusEnum.OVERDUE.equals(cacheData.getStatus())
                && !PlanStatusEnum.NOT_STARTED.equals(cacheData.getStatus())) {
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
    @SatPermission(apiDesc = "流程处理回调(成功)", type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/successCallBack")
    public CommonResponse<?> successCallBack(@RequestBody @Valid ProcessCallbackBO callbackBO) {
        log.info("流程处理回调(成功) {}", callbackBO);

        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            ThreadUtil.sleep(1000 * 3);
            //只有成功了，才会回调过来
            BAssessmentPlans cacheData = assessmentPlansService.getById(callbackBO.getRefId());
            if (ObjectUtil.isNull(cacheData)) {
                log.error("回调REF_ID异常");
                return;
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
                            .set(BAssessmentPlans::getDelayType, null)
                            .set(BAssessmentPlans::getDelayDesc, null)
                            .set(BAssessmentPlans::getOverdueReason, null)
                            .set(BAssessmentPlans::getOverdueMinute, 0)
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
                    CompletePlanDTO completePlanDTO = JacksonUtil.parseObject(callbackBO.getCallbackData(), CompletePlanDTO.class);
                    PlanStatusEnum statusEnum =  PlanStatusEnum.COMPLETED_LATE;
                    Integer overdueMinute = null;
                    switch (cacheData.getStatus()) {
                        case IN_PROGRESS -> {
                            statusEnum = PlanStatusEnum.COMPLETED_ON_TIME;
                        }
                        case NOT_STARTED -> {
                            statusEnum = PlanStatusEnum.COMPLETE_IN_ADVANCE;
                            overdueMinute = (int)LocalDateTimeUtil.between(completePlanDTO.getEndTime().atStartOfDay(),cacheData.getEndDate().atStartOfDay(), ChronoUnit.MINUTES) ;
                        }
                    }
                    assessmentPlansService.lambdaUpdate()
                            .eq(BAssessmentPlans::getId, cacheData.getId())
                            .set(BAssessmentPlans::isProcessLock, Boolean.FALSE)
                            .set(BAssessmentPlans::getCompleteStartDate, completePlanDTO.getStartTime())
                            .set(BAssessmentPlans::getCompleteEndDate, completePlanDTO.getEndTime())
                            .set(BAssessmentPlans::getDelayType, completePlanDTO.getDelayType())
                            .set(BAssessmentPlans::getDelayDesc, completePlanDTO.getDelayDesc())
                            .set(ObjectUtil.isNotNull(overdueMinute), BAssessmentPlans::getOverdueMinute, overdueMinute)
                            .set(BAssessmentPlans::getProcessStatus, SfProcessStatusEnum.COMPLETED)
                            .set(BAssessmentPlans::getStatus, statusEnum)
                            .set(PlanStatusEnum.OVERDUE.equals(cacheData.getStatus()), BAssessmentPlans::getOverdueReason, completePlanDTO.overdueReason())
                            .update();
                }
                case CREATE, EDIT -> {
                    assessmentPlansService.lambdaUpdate()
                            .eq(BAssessmentPlans::getId, cacheData.getId())
                            .set(BAssessmentPlans::isDataLock, Boolean.TRUE)
                            .set(BAssessmentPlans::isProcessLock, Boolean.FALSE)
                            .set(BAssessmentPlans::getProcessStatus, SfProcessStatusEnum.COMPLETED)
                            .set(BAssessmentPlans::getDelayType, null)
                            .set(BAssessmentPlans::getDelayDesc, null)
                            .set(BAssessmentPlans::getOverdueReason, null)
                            .update();
                    assessmentPlansService.sendCardInfo(List.of(cacheData), PlanStatusEnum.IN_PROGRESS);
                }
            }
        });

        return CommonResponse.success();
    }


    /**
     * 流程处理回调(失败)
     *
     * @return
     */
    @SatPermission(apiDesc = "流程处理回调(失败)", type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/failCallBack")
    public CommonResponse<?> failCallBack(@RequestBody @Valid ProcessCallbackBO callbackBO) {
        return cancelCallBack(callbackBO, SfProcessStatusEnum.REJECTED);
    }

    /**
     * 流程处理回调(取消)
     *
     * @return
     */
    @SatPermission(apiDesc = "流程处理回调(取消)", type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/cancelCallBack")
    public CommonResponse<?> cancelCallBack(@RequestBody @Valid ProcessCallbackBO callbackBO) {
        return cancelCallBack(callbackBO, SfProcessStatusEnum.REVOKED);
    }

    public CommonResponse<?> cancelCallBack(ProcessCallbackBO callbackBO, SfProcessStatusEnum processStatus) {
        log.info("流程处理回调({}) {}", callbackBO, processStatus.getDesc());
        //只有成功了，才会回调过来
        BAssessmentPlans cacheData = assessmentPlansService.lambdaQuery().eq(BAssessmentPlans::getId, callbackBO.getRefId()).one();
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
    @SatPermission(apiDesc = "计划下拉列表")
    @PostMapping("/planSelectList")
    public CommonResponse<List<VueSelectVO>> planSelectList(@RequestBody @Valid QueryModelSelectVO selectVO) {
        return CommonResponse.success(transMapToSelect(getPlanCodeMap(selectVO)));
    }

    /**
     * 型号+年度 下拉列表
     *
     * @return
     */
    @SatPermission(apiDesc = "型号+年度 下拉列表")
    @PostMapping("yearSelectList")
    public CommonResponse<List<VueSelectVO>> yearSelectList() {
        List<VueSelectVO> vueSelectVOS = new ArrayList<>();
        Map<Long, List<BAssessmentPlans>> plansGroupMap =
                assessmentPlansService.lambdaQuery()
                        .eq(BAssessmentPlans::getPlanType, PlanTypeEnum.ANNUAL)
                        .eq(BAssessmentPlans::isDataLock, Boolean.TRUE)
                        .eq(BAssessmentPlans::getDelFlag, DeleteFlagEnum.NORMAL)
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
     * 财务合同计划查询
     *
     * @param selectVO 查询条件
     * @return 合同计划列表
     */
    @SatPermission(apiDesc = "财务合同计划查询")
    @PostMapping("/contractPlanList")
    public CommonResponse<List<ContractPlanVO>> contractPlanList(@RequestBody @Valid QueryModelSelectVO selectVO) {
        // 查询合同计划列表
        List<BAssessmentPlans> plansList = assessmentPlansService.lambdaQuery()
                .eq(BAssessmentPlans::getPlanType, PlanTypeEnum.CONTRACT)
                .eq(ObjectUtil.isNotNull(selectVO.getModelId()), BAssessmentPlans::getModelId, selectVO.getModelId())
                .in(CollectionUtil.isNotEmpty(selectVO.getModelIds()), BAssessmentPlans::getModelId, selectVO.getModelIds())
                .eq(BAssessmentPlans::isDataLock, Boolean.TRUE)
                .eq(BAssessmentPlans::getDelFlag, DeleteFlagEnum.NORMAL)
                .list();

        if (CollectionUtil.isEmpty(plansList)) {
            return CommonResponse.success(new ArrayList<>());
        }

        // 获取所有计划ID用于查询附件
        Set<Long> planIds = plansList.stream().map(BAssessmentPlans::getId).collect(Collectors.toSet());
        
        // 查询所有相关的附件
        List<BFileHistory> allFileHistories = fileHistoryService.lambdaQuery()
                .in(BFileHistory::getDataId, planIds)
                .list();
        
        // 按计划ID分组附件
        Map<Long, List<BFileHistory>> fileHistoryMap = allFileHistories.stream()
                .collect(Collectors.groupingBy(BFileHistory::getDataId));
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.getBasicInfoAll().getInfo();

        RemoteFileCfg remoteFileCfg = JacksonUtil.parseObject(customDictService.getValue(SfCoreDictGlobalConstant.REMOTE_FILE_CFG), RemoteFileCfg.class);
        // 转换为VO
        List<ContractPlanVO> contractPlanVOList = plansList.stream().map(plan -> {
            ContractPlanVO vo = new ContractPlanVO();
            vo.setId(plan.getId());
            vo.setModelId(plan.getModelId());
            vo.setPlanContent(plan.getPlanContent());
            vo.setEndDate(plan.getEndDate());
            vo.setCompleteEndDate(plan.getCompleteEndDate());
            vo.setResponsiblePersonId(plan.getResponsiblePersonId());
            vo.setResponsiblePersonUser(userBasicInfoVoMap.get(plan.getResponsiblePersonId()).getNickname());
            List<BFileHistory> fileHistoryList =  fileHistoryMap.getOrDefault(plan.getId(), new ArrayList<>());
            vo.setFileHistoryList( fileHistoryList.stream().map(item -> remoteFileCfg.getHostPath() + item.getFilePath()).toList());
            return vo;
        }).collect(Collectors.toList());

        return CommonResponse.success(contractPlanVOList);
    }

    /**
     * 添加工作日志
     *
     * @param addPlanLogsDto 工作日子实体
     * @return 添加结果
     */
    @SatPermission(apiDesc = "添加工作日志", type = ApiTypeEnum.PUBLIC_API)
    @PostMapping("addLogs")
    public CommonResponse<?> addLogs(@RequestBody @Valid AddPlanLogsDto addPlanLogsDto) {
        BAssessmentPlans assessmentPlans = assessmentPlansService.getById(addPlanLogsDto.getPlanId());
        if (ObjectUtil.isNull(assessmentPlans)) {
            return CommonResponse.errorID();
        }
        if (PlanStatusEnum.OVERDUE.equals(assessmentPlans.getStatus()) && ObjectUtil.isNull(addPlanLogsDto.getPlanDate())) {
            return CommonResponse.error("计划逾期，计划完成时间必填");
        }
        SAssessmentPlansLogs sAssessmentPlansLogs = addPlanLogsDto.transEty(assessmentPlans, SpaceFusionStpUtil.getLoginId());
        assessmentPlansLogsService.save(sAssessmentPlansLogs);
        assessmentPlansService.lambdaUpdate().eq(BAssessmentPlans::getId, assessmentPlans.getId())
                .set(BAssessmentPlans::getLastLogId, sAssessmentPlansLogs.getId()).update();
        return CommonResponse.success();
    }

    /**
     * 工作日志列表
     *
     * @param planId 计划ID
     * @return @see SAssessmentPlansLogs
     */
    @SatPermission(apiDesc = "工作日志列表", type = ApiTypeEnum.PUBLIC_API)
    @PostMapping("logList")
    public CommonResponse<List<SAssessmentPlansLogs>> logList(@RequestParam Long planId) {
        return CommonResponse.success(assessmentPlansLogsService.lambdaQuery()
                .eq(SAssessmentPlansLogs::getPlanId, planId)
                .orderByDesc(SAssessmentPlansLogs::getCreatedAt)
                .list());
    }

    public static void main(String[] args) throws FileNotFoundException {
//        PlanTypeEnum planType = PlanTypeEnum.MONTHLY;
//       List<?> importPlanTestDtos =  ExcelUtils.readerSheetData(new FileInputStream(new File("D:\\111\\html\\月度节点模板_V101 - 副本.xlsx")),"计划列表", planType.getCls());
//        ImportPlanBaseDto im =  (ImportPlanBaseDto) importPlanTestDtos.get(0);
//        im.transEty(planType,IdUtil.getSnowflakeNextId());
//       System.out.println(11111);

        System.out.println("2025-09-03 00:00:00".matches("^(\\d{4})-(0[1-9]|1[0-2])-(0[1-9]|[12]\\d|3[01]) (?:[01]\\d|2[0-3]):[0-5]\\d:[0-5]\\d$")
        );
    }
}
