package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.model.bo.DingTalkMessage;
import com.ht.cloud.model.dto.*;
import com.ht.cloud.model.entity.BInstructionApplication;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.RTelemetryPlanInstruction;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.ht.cloud.model.vo.ef.*;
import com.ht.cloud.service.IBInstructionApplicationService;
import com.ht.cloud.service.IBInstructionTemplateService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IRTelemetryPlanInstructionService;
import com.ht.cloud.utils.SatHttpUtil;
import com.ht.cloud.utils.SatStpUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.RegexUtil;
import com.sf.core.utils.StrUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;


@Tag(name = "instructionApplicationController", description = "提供指令上注申请的提交、查询、审批、结果查询等功能")
@Slf4j
@RestController
@RequestMapping("/instructionApplication")
public class InstructionApplicationController {

    @Autowired
    public IBInstructionTemplateService instructionTemplateService;
    @Autowired
    private IBInstructionApplicationService instructionApplicationService;
    @Autowired
    private IRTelemetryPlanInstructionService telemetryPlanInstructionService;
    @Autowired
    private InstructionTemplateController instructionTemplateController;
    @Autowired
    private IBSatelliteService satelliteService;

    @Operation(summary = "分页查询指令申请", description = "分页查询指令上注申请列表")
    @PostMapping(value = "/listPage")
    public CommonResponse<Page<BInstructionApplication>> listPage(@RequestBody QueryInsAppDto queryInsAppDto) {
        return CommonResponse.success(instructionApplicationService.listPage(queryInsAppDto));
    }

    @Operation(summary = "获取待处理申请数量", description = "查询未处理的指令上注申请数量")
    @GetMapping(value = "/unHandleCount")
    public CommonResponse<Long> unHandleCount() {
        return CommonResponse.success(instructionApplicationService.lambdaQuery().isNull(BInstructionApplication::getHandleTime).count());
    }


    @Operation(summary = "拒绝指令申请", description = "拒绝指令上注申请，并清除相关指令")
    @PostMapping(value = "/reject")
    public CommonResponse<?> reject(@RequestBody @Valid InsAppRejectDto rejectDto) {
        BInstructionApplication instructionApplication = instructionApplicationService.lambdaQuery().eq(BInstructionApplication::getId, rejectDto.getDataId())
                .isNull(BInstructionApplication::getHandleTime)
                .one();
        if (ObjectUtil.isNull(instructionApplication)) {
            return CommonResponse.error("当前ID不允许拒绝，请检查状态");
        }
        instructionApplicationService.lambdaUpdate()
                .eq(BInstructionApplication::getApplicationId, instructionApplication.getApplicationId())
                .set(BInstructionApplication::getHandleTime, LocalDateTime.now())
                .set(BInstructionApplication::getAcceptStatus, Boolean.FALSE)
                .set(BInstructionApplication::getAcceptDesc, rejectDto.getDescription())
                .set(BInstructionApplication::getHandleUser, SatStpUtil.getLoginInfo().getUsername())
                .update();
        // 清除掉相关指令
        telemetryPlanInstructionService.lambdaUpdate().eq(RTelemetryPlanInstruction::getApplicationId, instructionApplication.getApplicationId()).remove();
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            acceptResult(instructionApplication.getApplicationId(), true);
        });
        return CommonResponse.success();
    }

    /**
     * 指令上注申请结果
     *
     * @param applicationId
     * @return
     */
    @Operation(summary = "获取指令申请审批结果", description = "根据申请ID获取指令上注申请的审批结果")
    @GetMapping(value = "/acceptResult")
    public CommonResponse<AppAcceptResultVo> acceptResult(@RequestParam("applicationId") Long applicationId, @RequestParam("notifyEf") boolean notifyEf) {
        List<BInstructionApplication> instructionApplicationList = instructionApplicationService.lambdaQuery().select(BInstructionApplication::getApplicationId
                        , BInstructionApplication::getAcceptStatus, BInstructionApplication::getAcceptDesc).eq(BInstructionApplication::getApplicationId, applicationId)
                .list();
        if (CollectionUtil.isEmpty(instructionApplicationList)) {
            return CommonResponse.error("未匹配到申请ID");
        }
        AppAcceptResultVo appAcceptResultVo = AppAcceptResultVo.makeResult(instructionApplicationList);
        if (notifyEf) {
            SatHttpUtil.execute(ServiceUtil.instance.getInsAppNotify(), appAcceptResultVo, null);
        }
        return CommonResponse.success(appAcceptResultVo);
    }

    @GetMapping(value = "/sendAcceptResult")
    public CommonResponse<String> sendAcceptResult(@RequestParam("dataId") Long dataId) {
        BInstructionApplication instructionApplication = instructionApplicationService.lambdaQuery().eq(BInstructionApplication::getId, dataId).one();
        if (ObjectUtil.isNull(instructionApplication)) {
            return CommonResponse.error("ID错误");
        }
        List<BInstructionApplication> instructionApplicationList = instructionApplicationService.lambdaQuery().select(BInstructionApplication::getApplicationId
                        , BInstructionApplication::getAcceptStatus, BInstructionApplication::getAcceptDesc)
                .isNull(BInstructionApplication::getHandleTime)
                .eq(BInstructionApplication::getApplicationId, instructionApplication.getApplicationId())
                .list();
        // 全部都处理了再发通知
        if (CollectionUtil.isEmpty(instructionApplicationList)) {
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                acceptResult(instructionApplication.getApplicationId(), true);
            });
        }
        return CommonResponse.success();
    }

    /**
     * 指令上注结果
     *
     * @param applicationId
     * @return
     */
    @GetMapping(value = "/sendResult")
    public CommonResponse<AppSendResultVo> sendResult(@RequestParam("applicationId") Long applicationId, boolean notifyEf) {
        List<BInstructionApplication> instructionApplicationList = instructionApplicationService.lambdaQuery()
                .select(BInstructionApplication::getApplicationId, BInstructionApplication::getSatelliteId)
                .eq(BInstructionApplication::getApplicationId, applicationId).list();
        if (CollectionUtil.isEmpty(instructionApplicationList)) {
            return CommonResponse.error("未匹配到申请ID");
        }
        List<RTelemetryPlanInstruction> planInstructionList = telemetryPlanInstructionService.lambdaQuery().eq(RTelemetryPlanInstruction::getApplicationId, applicationId)
                .orderByDesc(RTelemetryPlanInstruction::getSort)
                .list();
        AppSendResultVo appSendResultVo = AppSendResultVo.makeResult(applicationId, planInstructionList);
        if (notifyEf) {
            SatHttpUtil.execute(ServiceUtil.instance.getInsUploadNotify(), appSendResultVo, null);
        }
        return CommonResponse.success(appSendResultVo);
    }

    /**
     * 指令上注申请提交
     *
     * @param requestDto
     * @return
     */
    @Operation(summary = "提交指令上注申请", description = "提交指令上注申请，支持通过指令模板生成指令并提交申请")
    @PostMapping(value = "/submit")
    public CommonResponse<AppSendResultVo> submit(@RequestBody @Valid SendEfTemplateRequestDto requestDto) {
        // 相同的时间点不允许重复申请
        long count = instructionApplicationService.lambdaQuery()
                .eq(BInstructionApplication::getApplicationId, requestDto.getApplicationId()).count();
        if (count > 0) {
            return CommonResponse.errorMsg("【当前ID】已申请过指令上注！" + requestDto.getApplicationId());
        }
        List<SendEfTemplateRequestDtlDto> templateDetailList = requestDto.getTemplateDetailList();
        com.sf.core.utils.EntityValidateUtil.valid(templateDetailList);
        templateDetailList.forEach(item -> item.calcCheckTime());

        Map<LocalDateTime, List<SendEfTemplateRequestDtlDto>> timeGroupMap = templateDetailList.stream().collect(Collectors.groupingBy(SendEfTemplateRequestDtlDto::getCheckTime));
        for (LocalDateTime checkTime : timeGroupMap.keySet()) {
            List<SendEfTemplateRequestDtlDto> checkTemplateDetailList = timeGroupMap.get(checkTime);
            if (checkTemplateDetailList.size() > 1) {
                return CommonResponse.errorMsg("任务时间存在冲突,模板ID：" +
                        StrUtil.join(StrUtil.COMMA, checkTemplateDetailList.stream().map(SendEfTemplateRequestDtlDto::getTemplateId).collect(Collectors.toList()))
                );
            }
        }

        Set<Long> templateIdSet = templateDetailList.stream().map(SendEfTemplateRequestDtlDto::getTemplateId).collect(Collectors.toSet());
        List<EfInsTempVo> responseList = instructionTemplateController.getAssignList(new QueryEfTemplateDetailDto(templateIdSet)).getInfo();
        Set<Long> satelliteIdSet = responseList.stream().map(EfInsTempVo::getSatelliteId).collect(Collectors.toSet());
        if (satelliteIdSet.size() > 1) {
            log.error("串星ID：{}", satelliteIdSet);
            return CommonResponse.errorMsg("模板ID不能串星使用");
        }

        Map<Long, EfInsTempVo> efInsTempVoMap = responseList.stream().collect(Collectors.toMap(EfInsTempVo::getTemplateId, Function.identity()));
        List<BInstructionApplication> instructionApplicationList = new ArrayList<>();
        AtomicInteger atomicInteger = new AtomicInteger();
        for (SendEfTemplateRequestDtlDto requestDtlDto : templateDetailList) {
            EfInsTempVo efInsTempVo = efInsTempVoMap.get(requestDtlDto.getTemplateId());
            // 这里做输入值的校验
            Map<Long, String> templateOptionMap = requestDtlDto.getTemplateOptionMap();
            String templateOption = JacksonUtil.toJsonString(templateOptionMap);
            for (EfBlockCategoryVo efBlockCategoryVo : efInsTempVo.getTemplateDetailList()) {
                // 指令快校验
                if (CollectionUtil.isNotEmpty(efBlockCategoryVo.getInstructionBlockList())) {
                    for (EfInstructionBlockVo instructionBlockVo : efBlockCategoryVo.getInstructionBlockList()) {
                        if (templateOptionMap.containsKey(instructionBlockVo.getId())) {
                            String selectedOption = templateOptionMap.get(instructionBlockVo.getId());
                            String instructionOption = instructionBlockVo.getInstructionOption();
                            switch (instructionBlockVo.getInstructionType()) {
                                case OPTIONAL_COMMAND: // 可选指令:
                                {
                                    String instructionCode = JacksonUtil.jsonToMap(instructionOption, String.class, String.class).get(selectedOption);
                                    if (StrUtil.isBlank(instructionCode)) {
                                        return CommonResponse.errorMsg("指令块【可选指令】填写异常！" + instructionBlockVo.getId() + "=>" + selectedOption);
                                    }
                                }
                                break;
                                case USER_INPUT_COMMAND: // 用户输入指令:
                                {
                                    if (!selectedOption.matches("([0-9A-Z]{2})+")) {
                                        return CommonResponse.errorMsg("指令块【自定义指令】填写异常！" + instructionBlockVo.getId() + "=>" + selectedOption);
                                    }
                                }
                                break;
                                default:
                                    return CommonResponse.errorMsg("指令块填写异常，不存在的instructionType！" + instructionBlockVo.getInstructionType());
                            }
                        }
                        templateOptionMap.remove(instructionBlockVo.getId());
                    }
                }
                // 数据库快校验
                if (CollectionUtil.isNotEmpty(efBlockCategoryVo.getDataBlockList())) {
                    for (EfDataBlockDetailVo efDataBlockDetailVo : efBlockCategoryVo.getDataBlockList()) {
                        if (CollectionUtil.isNotEmpty(efDataBlockDetailVo.getDataBlockType().getDataBlockTypeDetailList())) {
                            for (EfDataBlockTypeDetailVo efDataBlockTypeDetailVo : efDataBlockDetailVo.getDataBlockType().getDataBlockTypeDetailList()) {
                                if (templateOptionMap.containsKey(efDataBlockTypeDetailVo.getId())) {
                                    String selectedOption = templateOptionMap.get(efDataBlockTypeDetailVo.getId());
                                    String valueOption = efDataBlockTypeDetailVo.getValueOption();
                                    switch (efDataBlockTypeDetailVo.getValueType()) {
                                        case SELECT -> {
                                            // 可选值
                                            String blockData = JacksonUtil.jsonToMap(valueOption, String.class, String.class).get(selectedOption);
                                            if (StrUtil.isBlank(blockData)) {
                                                return CommonResponse.errorMsg("数据域【可选项】填写异常！" + efDataBlockTypeDetailVo.getId());
                                            }
                                        }
                                        case CUSTOM_INPUT, DATA_BLOCK -> {
                                            if (StrUtil.isNotBlank(efDataBlockTypeDetailVo.getValueRegex())) {
                                                if (!selectedOption.matches(efDataBlockTypeDetailVo.getValueRegex())) {
                                                    return CommonResponse.errorMsg("数据域【" + efDataBlockTypeDetailVo.getValueType().getDesc() + "】填写异常！" + efDataBlockTypeDetailVo.getId() + "@" + efDataBlockTypeDetailVo.getValueRegex());
                                                }
                                            } else {
                                                if (!selectedOption.matches("[0-9A-Z]{" + efDataBlockTypeDetailVo.getByteLength() * 2 + "}")) {
                                                    return CommonResponse.errorMsg("数据域【" + efDataBlockTypeDetailVo.getValueType().getDesc() + "】填写异常！" + efDataBlockTypeDetailVo.getId());
                                                }
                                            }

                                        }
                                        case ANGLE_CONVERT -> {
                                            String regex = "-?(?:\\d+|\\d*\\.\\d+)";
                                            if (!RegexUtil.matches(selectedOption, regex)) {
                                                return CommonResponse.errorMsg("数据域【角度转换】填写异常！" + efDataBlockTypeDetailVo.getId());
                                            }
                                        }
                                        default -> {
                                            return CommonResponse.errorMsg("【" + efDataBlockTypeDetailVo.getValueType().getDesc() + "】支持填写异常！" + efDataBlockTypeDetailVo.getId());
                                        }
                                    }
                                    templateOptionMap.remove(efDataBlockTypeDetailVo.getId());
                                }
                            }
                        }
                    }
                }
            }
            if (CollectionUtil.isNotEmpty(templateOptionMap)) {
                return CommonResponse.errorMsg("数据域【ID】填写异常！" + JacksonUtil.toJsonString(templateOptionMap));
            }
            instructionApplicationList.add(new BInstructionApplication(requestDtlDto.getTemplateId(), efInsTempVo.getSatelliteId(), requestDto.getApplicationId()
                    , requestDtlDto.getStartTime(), requestDtlDto.getTaskDuration(), requestDto.getDescription() + "@" + atomicInteger.incrementAndGet() + "____" + requestDtlDto.getDescription(), templateOption));
        }
        instructionApplicationService.saveBatch(instructionApplicationList);
        Long satelliteId = responseList.get(0).getSatelliteId();
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            BSatellite satellite = satelliteService.getById(satelliteId);
            DingTalkMessage dingMsg = new DingTalkMessage(satelliteId, "8511-指令上注申请@" + satellite.getCnName(),
                    "发起原因【" + requestDto.getDescription() + "共计" + instructionApplicationList.size() + "条】，请及时处理！！！", DingTalkLogEnum.INS_UPLOAD_APP);
            ServiceUtil.instance.getRocketMQService().asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(dingMsg.getSatelliteId())), dingMsg);
        });
        return CommonResponse.success();
    }

}
