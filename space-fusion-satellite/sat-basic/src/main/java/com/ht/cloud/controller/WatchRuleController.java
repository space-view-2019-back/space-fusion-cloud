package com.ht.cloud.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.model.bo.watch.AiWatchRuleConfig;
import com.ht.cloud.model.bo.watch.GenerateAnomalyAnalyzeTask;
import com.ht.cloud.model.bo.watch.ResetWatchRule;
import com.ht.cloud.model.dto.InstructionApplyInfoDTO;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.param.QueryParamWatchRuleDTO;
import com.ht.cloud.model.dto.rule.*;
import com.ht.cloud.model.dto.watch.QueryApplyCenterWatchDTO;
import com.ht.cloud.model.dto.watch.WatchRuleAutoAddDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.*;
import com.ht.cloud.model.vo.param.HandleParamVo;
import com.ht.cloud.model.vo.rule.RuleCalcExpVo;
import com.ht.cloud.model.vo.rule.RuleParamVo;
import com.ht.cloud.model.vo.rule.RuleTypeVo;
import com.ht.cloud.model.vo.watch.QueryWatchGroupVo;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SatTelemetryProcessingFeignService;
import com.ht.cloud.thread.AnomalyAnalyzeThread;
import com.ht.cloud.utils.SatHttpUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.*;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 判读规则
 */
@Tag(name = "watchRuleController", description = "判读规则相关的接口，包括规则查询、保存、删除、应用等功能")
@Slf4j
@RestController
@RequestMapping("/watchRule")
@SatPermission(satellite = true, apiDesc = "判读规则")
public class WatchRuleController {

    @Autowired
    private IBWatchRuleService watchRuleService;

    @Autowired
    private IBAnomalyAnalyzeTaskService anomalyAnalyzeTaskService;

    @Autowired
    private IBWatchApplyCacheService watchApplyCacheService;

    @Autowired
    private IBErrorService errorService;

    @Autowired
    private ISWatchRuleLogService watchRuleLogService;

    @Autowired
    private SatTelemetryProcessingFeignService satTelemetryProcessingFeignService;

    @Autowired
    private IBParamService paramService;

    @Autowired
    private IBPackageService packageService;

    /**
     * 获取所有参数判读规则类型，并按类型分组。
     *
     * @return 返回按类型分组的规则类型列表
     */
    @Operation(summary = "获取规则类型列表", description = "获取所有参数判读规则类型，并按类型分组")
    @GetMapping(value = "/ruleTypeList")
    @SatPermission(apiDesc = "获取规则类型列表")
    public CommonResponse<?> ruleTypeList() {
        List<RuleTypeVo> ret = new ArrayList<>();
        for (ParamJudgeTypeEnum ruleEnum : ParamJudgeTypeEnum.values()) {
            ret.add(ruleEnum.toVo());
        }
        return CommonResponse.success(ret.stream().collect(Collectors.groupingBy(RuleTypeVo::getType)));
    }

    /**
     * 将规则表达式转换为中文可读格式。
     *
     * @param expDto 包含表达式信息的请求体
     * @return 返回中文格式的表达式字符串
     */
    @Operation(summary = "规则表达式转中文", description = "将规则表达式转换为中文可读格式")
    @PostMapping(value = "/transToChineseExp")
    @SatPermission(satellite = true, apiDesc = "规则表达式转中文")
    public CommonResponse<String> transToChineseExp(@Valid @RequestBody RuleCalcExpVo expDto) {
        try {
            return CommonResponse.success(watchRuleService.transToChineseExp(expDto));
        } catch (Exception e) {
            CommonResponse.error("JSON解析错误");
        }
        return CommonResponse.error("JSON解析错误");
    }

    /**
     * 将中文可读的表达式转换为系统后台表达式。
     *
     * @param expVo 包含中文表达式信息的请求体
     * @return 返回系统后台表达式字符串
     */
    @Operation(summary = "中文表达式转规则", description = "将中文可读的表达式转换为系统后台表达式")
    @PostMapping(value = "/transToExp")
    @SatPermission(satellite = true, apiDesc = "中文表达式转规则")
    public CommonResponse<String> transToExp(@Valid @RequestBody RuleCalcExpVo expVo) {
        try {
            return CommonResponse.success(watchRuleService.transToExp(expVo));
        } catch (Exception e) {
            log.error("JSON解析错误", e);
        }
        return CommonResponse.error("JSON解析错误");
    }

    /**
     * 解析给定的表达式，返回其结构化表示。
     *
     * @param expDto 包含待解析表达式和卫星ID的请求体
     * @return 返回表达式的结构化视图对象
     */
    @Operation(summary = "解析表达式", description = "解析给定的表达式，返回其结构化表示")
    @PostMapping(value = "/analysisExp")
    @SatPermission(satellite = true, apiDesc = "解析表达式")
    public CommonResponse<RuleCalcExpVo> analysisExp(@Valid @RequestBody TransExpDto expDto) {
        try {
            return CommonResponse.success(watchRuleService.analysisExp(expDto.getExp(), expDto.getSatelliteId()));
        } catch (Exception e) {
            log.error("解析错误" + JacksonUtil.toJsonString(expDto), e);
        }
        return CommonResponse.error("解析错误");
    }


    /**
     * 批量保存或更新判读规则配置。
     *
     * @param batchSaveWatchRuleConfigDTO 包含多个规则配置的列表
     * @return 返回操作结果
     */
    @Operation(summary = "保存或更新规则配置", description = "批量保存或更新判读规则配置")
    @PostMapping(value = "/saveOrUpdateList")
    @SatPermission(satellite = true, apiDesc = "保存或更新规则配置")
    public CommonResponse<?> saveOrUpdateList(@Valid @RequestBody BatchSaveWatchRuleConfigDTO batchSaveWatchRuleConfigDTO) {
        try {
            return watchRuleService.saveOrUpdateConfig(batchSaveWatchRuleConfigDTO.getWatchRuleConfigs(), StpUtil.getLoginIdAsLong());
        } catch (Exception e) {
            log.error("JSON解析错误", e);
            return CommonResponse.error(e.getMessage());
        }
    }

    /**
     * 对规则进行操作（审批/校验）。
     *
     * @param dataDto 包含操作信息（如ID列表，是否成功，描述等）的请求体
     * @return 返回操作结果
     */
    @Operation(summary = "操作（审批/校验）规则", description = "对规则进行操作（审批/校验）")
    @PostMapping("/operateRule")
    @SatPermission(satellite = true, apiDesc = "操作（审批/校验）规则")
    public CommonResponse<?> operateRule(@Valid @RequestBody OperateRuleDTO dataDto) {
        Long curUserId = StpUtil.getLoginIdAsLong();
        dataDto.setLoginId(curUserId);
        List<BWatchApplyCache> dataList = watchRuleService.getOperateList(dataDto);
        if (CollectionUtil.isEmpty(dataList)
                || dataList.size() != dataDto.getVersionIdList().size()) {
            return CommonResponse.error("不存在可以操作的指令！请重新选择");
        }
        LocalDateTime now = LocalDateTime.now();
        // 批量状态设置
        setUserOperateInfo(dataList, dataDto.getSuccess(), curUserId, now, dataDto.getDescription());
        List<BWatchApplyCache> batchUpdateInsList = new ArrayList<>();
        List<SWatchRuleLog> addLogList = new ArrayList<>();
        dataList.forEach(rule -> {
            normalOperate(rule.getApplyStatus(), curUserId, now, rule, batchUpdateInsList, addLogList);
        });

        List<BWatchApplyCache> applyFinishList = dataList.stream().filter(item -> ApplyStatus.APPLY_SUCCESS.equals(item.getApplyStatus())).collect(Collectors.toList());
        if (CollectionUtil.isNotEmpty(batchUpdateInsList)) {
            watchRuleService.updateBatchApply(batchUpdateInsList);
            watchRuleService.updateBatchRule(batchUpdateInsList);
        }
        if (CollectionUtil.isNotEmpty(applyFinishList)) {
            applySuccess(applyFinishList);
        }
        addLogList.forEach(item -> {
            item.setDescription(dataDto.getDescription());
        });
        watchRuleLogService.saveBatch(addLogList);
        return CommonResponse.success();
    }


    /**
     * 规则操作的通用处理逻辑，用于更新实体和记录日志。
     *
     * @param applyStatus        申请状态
     * @param curUserId          当前用户ID
     * @param now                当前时间
     * @param watchRule          判读规则缓存实体
     * @param batchUpdateInsList 待批量更新的实体列表
     * @param addLogList         待批量添加的日志列表
     */
    private void normalOperate(ApplyStatus applyStatus, Long curUserId, LocalDateTime now, BWatchApplyCache watchRule, List<BWatchApplyCache> batchUpdateInsList, List<SWatchRuleLog> addLogList) {
        watchRule.setApplyInfo(JacksonUtil.toJsonString(watchRule.getApplyList()));
        watchRule.setVerifyInfo(JacksonUtil.toJsonString(watchRule.getVerifyList()));
        batchUpdateInsList.add(watchRule);
        SWatchRuleLog addLog = watchRule.newLog(now, curUserId);
        addLogList.add(addLog);
        addLog.setOperateType(applyStatus.getOperateType());
        log.info("{}...{} ", applyStatus.getDesc(), watchRule.getVersionId());
    }

    /**
     * 设置用户操作信息，如审批/校验状态、时间、描述等。
     *
     * @param dataList  待操作的判读规则缓存列表
     * @param success   操作是否成功
     * @param curUserId 当前用户ID
     * @param now       当前时间
     * @param desc      描述信息
     */
    private void setUserOperateInfo(List<BWatchApplyCache> dataList, Boolean success, Long curUserId, LocalDateTime now, String desc) {
        dataList.forEach(data -> {
            data.initApplyInfo();
            if (ApplyStatus.APPLY.equals(data.getApplyStatus())) {
                data.setApplyStatus(success ? ApplyStatus.APPLY_SUCCESS : ApplyStatus.APPLY_FAIL);
                changeApplyStatus(data.getApplyList(), curUserId, data.getApplyStatus(), now, desc);
            } else {
                data.setApplyStatus(success ? ApplyStatus.APPLY : ApplyStatus.VERIFY_FAIL);
                changeApplyStatus(data.getVerifyList(), curUserId, data.getApplyStatus(), now, desc);
            }
            data.setApplyInfo(JacksonUtil.toJsonString(data.getApplyList()));
            data.setVerifyInfo(JacksonUtil.toJsonString(data.getVerifyList()));
            data.setUpdateTime(now);
        });
    }

    /**
     * 在申请信息列表中，为指定用户更新状态。
     *
     * @param applyInfoDTOList 申请信息列表
     * @param userId           用户ID
     * @param status           目标状态
     * @param now              当前时间
     * @param desc             描述
     */
    public void changeApplyStatus(List<InstructionApplyInfoDTO> applyInfoDTOList, Long userId, ApplyStatus status
            , LocalDateTime now, String desc) {
        applyInfoDTOList.stream().filter(item -> item.getUserId().equals(userId)).forEach(item -> {
            item.setStatus(status);
            item.setApplyTime(now);
            item.setDesc(desc);
        });
    }


    /**
     * 处理规则申请成功后的最终逻辑，如删除、禁用、启用规则，并重置缓存。
     *
     * @param applyFinishList 已成功完成申请的判读规则缓存列表
     */
    public void applySuccess(List<BWatchApplyCache> applyFinishList) {
        List<BWatchApplyCache> removeList = applyFinishList.stream().filter(item -> OperateType.DELETE.equals(item.getOperateType())).collect(Collectors.toList());
        List<BWatchApplyCache> disableList = applyFinishList.stream().filter(item -> OperateType.DISABLE.equals(item.getOperateType())).collect(Collectors.toList());
        List<BWatchApplyCache> enableList = applyFinishList.stream().filter(item -> OperateType.ENABLE.equals(item.getOperateType())).collect(Collectors.toList());
        List<Long> ruleIds = applyFinishList.stream().filter(item -> WatchDataType.PARAM.equals(item.getDataType())).map(item -> item.getRuleId()).collect(Collectors.toList());

        /* 删除 */
        if (CollectionUtil.isNotEmpty(removeList)) {
            watchRuleService.lambdaUpdate()
                    .in(BWatchRule::getVersionId, removeList.stream().map(item -> item.getVersionId()).collect(Collectors.toList()))
                    .remove();
        }
        if (CollectionUtil.isNotEmpty(disableList)) {
            watchRuleService.lambdaUpdate()
                    .set(BWatchRule::isDisable, Boolean.TRUE)
                    .in(BWatchRule::getVersionId, disableList.stream().map(item -> item.getVersionId()).collect(Collectors.toList()))
                    .update();
        }
        if (CollectionUtil.isNotEmpty(enableList)) {
            watchRuleService.lambdaUpdate()
                    .set(BWatchRule::isDisable, Boolean.FALSE)
                    .in(BWatchRule::getVersionId, enableList.stream().map(item -> item.getVersionId()).collect(Collectors.toList()))
                    .update();
        }
        if (CollectionUtil.isNotEmpty(ruleIds)) {
            try {
                satTelemetryProcessingFeignService.resetCache(new ResetWatchRule(ruleIds));
            } catch (Exception e) {
                log.error("satTelemetryConsumer 调用失败", e);
            }
        }
    }

    /**
     * 查询判读规则列表。
     *
     * @param query 查询条件
     * @return 返回分页的判读规则列表
     */
    @Operation(summary = "查询判读规则列表", description = "查询判读规则列表")
    @PostMapping(value = "/queryList")
    @SatPermission(satellite = true, apiDesc = "查询判读规则列表")
    public CommonResponse<List<QueryWatchGroupVo>> queryList(@Valid @RequestBody QueryJudeRuleDTO query) {
        query.setQueryInfo(StrUtil.queryAllFmt(query.getQueryInfo()));
        return CommonResponse.success(watchRuleService.queryList(query));
    }

    /**
     * 查询当前登录用户的待处理（待办）规则申请数量。
     *
     * @param query 查询参数（可能未使用）
     * @return 返回待办数量
     */
    @Operation(summary = "查询待办规则数量", description = "查询当前登录用户的待处理（待办）规则申请数量")
    @PostMapping(value = "/unHandleCount")
    @SatPermission(satellite = true, apiDesc = "查询待办规则数量")
    public CommonResponse<?> unHandleCount(@Valid @RequestBody QueryJudeRuleDTO query) {
        String loginId = StpUtil.getLoginIdAsString();
        return CommonResponse.success(watchRuleService.unHandleCount(loginId));
    }

    /**
     * 提交一个删除判读规则的申请。
     *
     * @param versionId 要删除规则的版本ID
     * @return 返回操作结果
     */
    @Operation(summary = "申请删除规则", description = "提交一个删除判读规则的申请")
    @PostMapping(value = "/remove")
    @SatPermission(satellite = true, apiDesc = "申请删除规则")
    public CommonResponse<?> remove(@RequestParam Long versionId) {
        BWatchApplyCache data = watchApplyCacheService.getEditData(versionId);
        if (ObjectUtil.isNull(data)) {
            //如果存在，说明状态是未提交的，可以直接移除
            boolean remove = watchRuleService.lambdaUpdate().eq(BWatchRule::getVersionId, versionId).remove();
            if (remove) {
                return CommonResponse.success();
            }
            return CommonResponse.error("存在不可删除的判读规则，请检查");
        } else {
            long count = watchApplyCacheService.lambdaQuery().eq(BWatchApplyCache::getRuleId, data.getRuleId()).eq(BWatchApplyCache::getApplyStatus, ApplyStatus.APPLY_SUCCESS).count();
            if (count < 1) {
                boolean remove = watchRuleService.lambdaUpdate().eq(BWatchRule::getVersionId, versionId).remove();
                if (remove) {
                    return CommonResponse.success();
                }
            }
        }
        /* 批量删除指令申请 */
        Long curUserId = StpUtil.getLoginIdAsLong();
        LocalDateTime now = LocalDateTime.now();
        data.resetApplyInfo();
        data.setOperateType(OperateType.DELETE);
        data.setApplyStatus(ApplyStatus.VERIFY);
        data.resetVersion(now);
        data.setCommitUserId(curUserId);
        SWatchRuleLog log = data.newLog(now, curUserId);
        log.setDescription("删除申请");
        log.setDataType(data.getDataType());
        log.setOperateType(OperateType.DELETE);

        if (WatchDataType.ERROR.equals(data.getDataType())) {
            BError bError = errorService.lambdaQuery().in(BError::getId, data.getRuleId()).one();
            log.setDataInfo(bError.transLogData());
        }
        watchRuleService.resetVersion(data.getRuleId(), data.getVersionId());
        watchApplyCacheService.save(data);
        watchRuleLogService.save(log);
        return CommonResponse.success();
    }

    /**
     * 提交一个变更规则状态（启用/禁用）的申请。
     *
     * @param useStatusDTO 包含版本ID和目标状态的请求体
     * @return 返回操作结果
     */
    @Operation(summary = "变更规则状态", description = "提交一个变更规则状态（启用/禁用）的申请")
    @PostMapping("/changeStatus")
    @SatPermission(satellite = true, apiDesc = "变更规则状态")
    public CommonResponse<?> changeStatus(@RequestBody UpdateWatchRuleStatusDTO useStatusDTO) {
        OperateType operateType = useStatusDTO.isEnable() ? OperateType.ENABLE : OperateType.DISABLE;
        BWatchApplyCache data = watchApplyCacheService.getEditData(useStatusDTO.getVersionId());
        if (ObjectUtil.isNull(data)) {
            return CommonResponse.error("不可修改状态，请检查");
        }
        /* 批量删除指令申请 */
        Long curUserId = StpUtil.getLoginIdAsLong();
        LocalDateTime now = LocalDateTime.now();

        data.resetApplyInfo();
        data.setOperateType(operateType);
        data.setApplyStatus(ApplyStatus.VERIFY);
        data.resetVersion(now);

        SWatchRuleLog log = data.newLog(now, curUserId);
        log.setDescription(operateType.getDesc() + "-申请");
        log.setOperateType(operateType);
        data.setCommitUserId(curUserId);

        watchApplyCacheService.save(data);
        watchRuleService.resetVersion(data.getRuleId(), data.getVersionId());
        watchRuleLogService.save(log);
        return CommonResponse.success();
    }


    /**
     * 根据错误ID查询并显示错误的详细信息。
     *
     * @param errorId 错误ID
     * @return 返回错误的详细信息
     */
    @Operation(summary = "查询错误信息详情", description = "根据错误ID查询并显示错误的详细信息")
    @GetMapping(value = "/showErrorInfo")
    @SatPermission(apiDesc = "查询错误信息详情")
    public CommonResponse<?> showErrorInfo(@RequestParam Long errorId) {
        return watchRuleService.showErrorInfo(errorId);
    }

    /**
     * 撤销一个处于待校验或待审批状态的规则申请。
     *
     * @param versionId 规则版本ID
     * @return 返回操作结果
     */
    @Operation(summary = "撤销规则申请", description = "撤销一个处于待校验或待审批状态的规则申请")
    @PostMapping(value = "/cancelApply")
    @SatPermission(satellite = true, apiDesc = "撤销规则申请")
    public CommonResponse<?> cancelApply(@RequestParam Long versionId) {
        Long curUserId = StpUtil.getLoginIdAsLong();
        BWatchApplyCache watchApplyCache = watchApplyCacheService.lambdaQuery().eq(BWatchApplyCache::getVersionId, versionId)
                .in(BWatchApplyCache::getApplyStatus, Arrays.asList(ApplyStatus.VERIFY, ApplyStatus.APPLY))
                .one();
        if (ObjectUtil.isNull(watchApplyCache)
                || !watchApplyCache.getCommitUserId().equals(curUserId)) {
            return CommonResponse.error("不支持撤销");
        }
        OperateType operateType = OperateType.CANCEL;
        SWatchRuleLog log = watchApplyCache.newLog(LocalDateTime.now(), curUserId);
        log.setDescription(operateType.getDesc() + "-申请");
        log.setOperateType(operateType);

        watchApplyCache.setOperateType(operateType);
        watchApplyCache.setApplyStatus(ApplyStatus.CANCEL);
        watchRuleService.lambdaUpdate().eq(BWatchRule::getId, watchApplyCache.getRuleId()).set(BWatchRule::getApplyStatus, ApplyStatus.CANCEL).update();
        watchApplyCacheService.updateById(watchApplyCache);
        watchRuleLogService.save(log);
        return CommonResponse.success();
    }

    /**
     * 查询当前登录用户的申请中心（我的待办）列表。
     *
     * @param query 查询条件
     * @return 返回申请中心列表
     */
    @Operation(summary = "查询申请中心", description = "查询当前登录用户的申请中心（我的待办）列表")
    @PostMapping("/applyCenter")
    @SatPermission(satellite = true, apiDesc = "查询申请中心")
    public CommonResponse<Page<BWatchApplyCache>> applyCenter(@Valid @RequestBody QueryApplyCenterWatchDTO query) {
        Long loginId = StpUtil.getLoginIdAsLong();
        query.setLoginId(loginId);
        return CommonResponse.success(watchApplyCacheService.applyCenter(query));
    }


    /**
     * 将一个待处理的规则申请转交给其他用户。
     *
     * @param transmitDTO 包含版本ID、转交用户ID和描述的请求体
     * @return 返回操作结果
     */
    @Operation(summary = "转交规则申请", description = "将一个待处理的规则申请转交给其他用户")
    @PostMapping(value = "/applyTransfer")
    @SatPermission(satellite = true, apiDesc = "转交规则申请")
    public CommonResponse<?> applyTransfer(@Valid @RequestBody RuleApplyTransmitDTO transmitDTO) {
        Long curUserId = StpUtil.getLoginIdAsLong();
        if (ObjectUtil.equals(transmitDTO.getTransmitUserId(), curUserId)) {
            return CommonResponse.error("转交人不能是本人");
        }
        BWatchApplyCache watchApplyCache = watchApplyCacheService.lambdaQuery().eq(BWatchApplyCache::getVersionId, transmitDTO.getVersionId())
                .in(BWatchApplyCache::getApplyStatus, Arrays.asList(ApplyStatus.VERIFY, ApplyStatus.APPLY))
                .one();

        if (ObjectUtil.isNull(watchApplyCache)) {
            return CommonResponse.error("不支持转交");
        }
        watchApplyCache.initApplyInfo();
        OperateType operateType = OperateType.TRANSMIT;

        if (ApplyStatus.VERIFY.equals(watchApplyCache.getApplyStatus())) {
            if (!watchApplyCache.getVerifyInfo().contains(curUserId.toString())) {
                return CommonResponse.error("【校验】无权限转交");
            }
            changeUser(watchApplyCache.getVerifyList(), curUserId, transmitDTO.getTransmitUserId());
        } else {
            if (!watchApplyCache.getApplyInfo().contains(curUserId.toString())) {
                return CommonResponse.error("【审批】无权限转交");
            }
            changeUser(watchApplyCache.getApplyList(), curUserId, transmitDTO.getTransmitUserId());
        }
        SWatchRuleLog log = watchApplyCache.newLog(LocalDateTime.now(), curUserId);
        log.setDescription(operateType.getDesc());
        log.setOperateType(operateType);
        log.setDescription(transmitDTO.getDescription());
        log.setTransmitUserId(transmitDTO.getTransmitUserId());
        watchApplyCache.setOperateType(operateType);
        watchApplyCache.applyInfoToJson();
        watchApplyCache.setUpdateTime(log.getCreateTime());
        watchApplyCacheService.updateById(watchApplyCache);
        watchRuleLogService.save(log);
        return CommonResponse.success();
    }


    /**
     * 异常结果规则应用。
     */
    @Operation(summary = "异常结果规则应用", description = "异常结果规则应用")
    @PostMapping(value = "/useAnomalyResult")
    @SatPermission(satellite = true, apiDesc = "异常结果规则应用")
    public CommonResponse<?> useAnomalyResult(@Valid @RequestBody UseAnomalyResultDTO resultDTO) {
        BWatchRule watchRule = watchRuleService.getById(resultDTO.getWatchRuleId());
        if (ObjectUtil.isNull(watchRule) || watchRule.getHandleFlag() == 1) {
            return CommonResponse.errorID();
        }
        EntityValidateUtil.valid(resultDTO.getNormalRange());
        watchRuleService.userAnomalyResult(watchRule, resultDTO.getNormalRange());
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            ThreadUtil.sleep(1500);
            satTelemetryProcessingFeignService.resetCache(new ResetWatchRule(List.of(resultDTO.getWatchRuleId())));
        });
        return CommonResponse.success();
    }

    /**
     * 异常结果规则生成。
     */
    @Operation(summary = "异常结果规则生成", description = "异常结果规则生成")
    @PostMapping(value = "/generateAnomalyResult")
    @SatPermission(satellite = true, apiDesc = "异常结果规则生成")
    public CommonResponse<?> generateAnomalyResult(@Valid @RequestBody GenerateAnomalyAnalyzeTask generateAnomalyAnalyzeTask) {
        BAnomalyAnalyzeTask anomalyAnalyzeTask = generateAnomalyAnalyzeTask.makeEty(SpaceFusionStpUtil.getLoginId());
        long count = anomalyAnalyzeTaskService.lambdaQuery().eq(BAnomalyAnalyzeTask::getSatelliteId, generateAnomalyAnalyzeTask.getSatelliteId())
                .eq(BAnomalyAnalyzeTask::getCreatedBy, anomalyAnalyzeTask.getCreatedBy())
                .eq(BAnomalyAnalyzeTask::getHandleStatus, TaskProcessStatusEnum.PENDING)
                .count();
        if (count > 0) {
            return CommonResponse.error("当前卫星存在正在生成 异常结果的任务，请稍后尝试！！！");
        }
        anomalyAnalyzeTaskService.save(anomalyAnalyzeTask);
        VirtualThreadExecutorSingleton.getInstance().execute(new AnomalyAnalyzeThread(anomalyAnalyzeTask.getId()));
        return CommonResponse.success();
    }

    /**
     * 根据版本ID查询规则的申请与操作日志。
     *
     * @param logDTO 包含版本ID的请求体
     * @return 返回按时间倒序排列的日志列表
     */
    @Operation(summary = "查询规则申请日志", description = "根据版本ID查询规则的申请与操作日志")
    @PostMapping(value = "/queryApplyLog")
    @SatPermission(satellite = true, apiDesc = "查询规则申请日志")
    public CommonResponse<?> queryApplyLog(@Valid @RequestBody QueryApplyLogDTO logDTO) {
        return CommonResponse.success(watchRuleLogService.lambdaQuery()
                .eq(SWatchRuleLog::getVersionId, logDTO.getVersionId()).orderByDesc(SWatchRuleLog::getCreateTime).list());
    }

    /**
     * 在申请信息列表中，将处理人从当前用户变更为另一个用户。
     *
     * @param applyInfoList 申请信息列表
     * @param curId         当前用户ID
     * @param changeId      变更后的用户ID
     */
    private void changeUser(List<InstructionApplyInfoDTO> applyInfoList, Long curId, Long changeId) {
        applyInfoList.stream().filter(item -> item.getUserId().equals(curId)).forEach(item -> {
            item.setUserId(changeId);
        });
    }


    /**
     * 根据卫星ID获取配置的遥测参数集合
     * <p>
     * 该方法查询指定卫星下的遥测参数信息，并按参数类型ID进行分组，
     * 返回一个以参数类型ID为键，参数公式列表为值的映射集合。
     *
     * @param satelliteDTO 包含卫星ID的请求数据对象
     * @return 包含参数类型ID与公式列表映射关系的响应对象
     */
    @Operation(summary = "根据卫星ID获取配置的遥测参数集合", description = "根据卫星ID获取配置的遥测参数集合，并按参数类型ID进行分组")
    @PostMapping(value = "/querySatelliteParam")
    @SatPermission(satellite = true, apiDesc = "根据卫星ID获取配置的遥测参数集合")
    public CommonResponse<Map<Long, List<String>>> querySatelliteParam(@Valid @RequestBody QuerySatelliteDTO satelliteDTO) {
        Map<Long, List<String>> retMap = new HashMap<>();
        watchRuleService.lambdaQuery().select(BWatchRule::getTypeId, BWatchRule::getChineseFormula)
                .eq(BWatchRule::getSatelliteId, satelliteDTO.getSatelliteId())
                .eq(BWatchRule::getType, WatchTypeEnum.TELEMETRY_PARAM)
                .eq(BWatchRule::getApplyStatus, ApplyStatus.APPLY_SUCCESS)
                .list().stream()
                .collect(Collectors.groupingBy(BWatchRule::getTypeId)).forEach((key, valList) -> {
                    retMap.put(key, valList.stream().map(BWatchRule::getChineseFormula).collect(Collectors.toList()));
                });
        return CommonResponse.success(retMap);
    }

    /**
     * 根据参数ID获取正确的阈值范围
     * <p>
     * <p>
     * *
     */
    @Operation(summary = "根据参数ID获取正确的阈值范围", description = "根据参数ID获取正确的阈值范围")
    @PostMapping(value = "/queryByParam")
    @SatPermission(satellite = true, apiDesc = "根据参数ID获取正确的阈值范围")
    public CommonResponse<Map<Long, List<RuleParamVo>>> querySatelliteParam(@Valid @RequestBody QueryParamWatchRuleDTO watchRuleDTO) {
        Map<Long, List<RuleParamVo>> retMap = new HashMap<>();
        watchRuleService.lambdaQuery().select(BWatchRule::getTypeId, BWatchRule::getFormula, BWatchRule::getFormulaResult)
                .eq(BWatchRule::getSatelliteId, watchRuleDTO.getSatelliteId())
                .eq(BWatchRule::getType, WatchTypeEnum.TELEMETRY_PARAM)
                .eq(BWatchRule::getApplyStatus, ApplyStatus.APPLY_SUCCESS)
                .in(BWatchRule::getTypeId, watchRuleDTO.getParamIds())
                .list().stream().forEach(watchRule -> {
                    RuleCalcExpVo ruleCalcExpVo = watchRuleService.analysisExp(watchRule.getFormula(), watchRule.getSatelliteId());
                    if (ruleCalcExpVo.getChildren().size() == 1) {
                        RuleParamVo paramVo = ruleCalcExpVo.getChildren().getFirst().getForm();
                        if (paramVo.getRuleType().getType().equals("阈值类")) {
                            if (watchRule.getFormulaResult()) {
                                paramVo.setRuleType(paramVo.getRuleType().negate());
                            }
                            retMap.computeIfAbsent(watchRule.getTypeId(), k -> new ArrayList<>()).add(paramVo);
                        }
                    }
                });
        return CommonResponse.success(retMap);
    }

    @Operation(summary = "参数分类", description = "根据参数名称进行参数分类")
    @PostMapping(value = "/paramClassify")
    @SatPermission(satellite = true, apiDesc = "根据参数名称进行参数分类")
    public CommonResponse<String> paramClassify(@Valid @RequestBody QuerySatelliteDTO satelliteDTO) {
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            packageService.lambdaQuery().eq(BPackage::getSatelliteId, satelliteDTO.getSatelliteId()).list().forEach(item -> {
                List<HandleParamVo> paramVoList = paramService.getHandleParamList(item.getId());
                log.info("同步【{}】下的参数分类,共{}个", item.showCode(), paramVoList.size());
                AiWatchRuleConfig aiWatchRuleConfig = JacksonUtil.parseObject(ServiceUtil.instance.getCustomDictService().getValue(SatCustomDictGlobalConstant.AI_WATCH_RULE_NOTIFY_CONFIG), AiWatchRuleConfig.class);
                String retInfo = SatHttpUtil.executePostJson(aiWatchRuleConfig.getParamClassifytUrl(), paramVoList);
                if (StrUtil.isNotBlank(retInfo)) {
                    Map<Long, String> retMap = JacksonUtil.jsonToMap(retInfo, Long.class, String.class);
                    List<HandleParamVo> handleParamVoList = new ArrayList<>();
                    retMap.forEach((key, val) -> {
                        handleParamVoList.add(HandleParamVo.makeHandle(key, ParamTypeEnum.getEnumByType(val)));
                    });
                    log.info("更新【{}】下的参数分类,共{}个", item.showCode(), paramVoList.size());
                    paramService.batchUpdateParams(handleParamVoList);
                }
            });
        });
        return CommonResponse.success();
    }

    /**
     * 判读规则生成
     */
    @Operation(summary = "判读规则生成", description = "根据参数代号文件批量生成判读规则")
    @SatPermission(apiDesc = "判读规则生成", satellite = true)
    @PostMapping("/autoAffWatchRule")
    public CommonResponse<String> autoAffWatchRule(@RequestBody WatchRuleAutoAddDTO watchRuleAutoAddDTO) {
        Map<String, List<BParam>> paramTxt = getParamTxt();
        watchRuleService.lambdaUpdate().in(BWatchRule::getSatelliteId, watchRuleAutoAddDTO.getSatelliteIdList()).remove();
//        watchRuleService.lambdaUpdate().in(BWatchRule::getSatelliteId, watchRuleAutoAddDTO.getSatelliteIdList()).remove();
        watchRuleAutoAddDTO.getSatelliteIdList().forEach(satelliteId -> {
            log.info("移除旧规则 {}", satelliteId);
            watchRuleService.lambdaUpdate().eq(BWatchRule::getSatelliteId, satelliteId).remove();
            Map<String, BPackage> packageMap = packageService.lambdaQuery().in(BPackage::getSatelliteId, satelliteId)
                    .list().stream().collect(Collectors.toMap(BPackage::getPkgFlag, Function.identity()));
            log.info("查找主类包及遥测参数{}", satelliteId);
            Map<String, BParam> paramMap = paramService.lambdaQuery().eq(BParam::getSatelliteId, satelliteId)
                    .list().stream().collect(Collectors.toMap(BParam::getParaCode, Function.identity()));
            //TM代号 ==>> 本系统参数
            Map<String, BParam> transParamMap = new HashMap<>();
            paramTxt.forEach((pkgHex, paramInfos) -> {
                BPackage packageInfo = packageMap.get(pkgHex);
                if (ObjectUtil.isNotNull(packageInfo)) {
                    paramInfos.forEach(item -> {
                        String tranCode = String.format(packageInfo.getPkgCode() + "%03d", item.getParaLen());
                        BParam param = paramMap.get(tranCode);
                        if (ObjectUtil.isNull(param)) {
                            throw new InvalidParamException("参数代号异常 ： " + item.getParaCode());
                        }
                        param.setProcDesc(item.getProcDesc());
                        transParamMap.put(item.getParaCode(), param);
                    });
                }
            });

            List<BWatchRule> watchRuleList = getWatchRuleTxt(transParamMap);
            List<BWatchApplyCache> applyCaches = watchRuleList.stream().map(watchRule -> {
                BWatchApplyCache watchApplyCache = BWatchApplyCache.newApplyCache(watchRule);
                watchApplyCache.setOperateType(OperateType.ADD);
                watchApplyCache.setApplyStatus(ApplyStatus.APPLY_SUCCESS);
                watchApplyCache.setRuleId(watchRule.getId());
                watchApplyCache.setDataType(watchRule.getTarget().getDataType());
                watchApplyCache.setCreateTime(LocalDateTime.now());
                watchApplyCache.setUpdateTime(LocalDateTime.now());
                return watchApplyCache;
            }).collect(Collectors.toList());
            log.info("生成 旧规则 {} # {} 个", satelliteId, watchRuleList.size());
            watchApplyCacheService.saveBatch(applyCaches);
            watchRuleService.saveBatch(watchRuleList);
        });
        return CommonResponse.success();
    }

    public static Map<String, List<BParam>> getParamTxt() {
        List<String> inputList = FileUtil.readLines("D:\\运维工具\\微厘-GNSS测试数据及说明\\参数代号.txt", StandardCharsets.UTF_8);
        // 2. 初始化容器和自增序号
        Map<String, List<BParam>> resultMap = new LinkedHashMap<>();
        // 3. 核心遍历与映射逻辑
        for (String line : inputList) {
            if (line == null || line.trim().isEmpty()) continue;
            line = line.replace(StrUtil.SPACE, StrUtil.EMPTY);
            String[] trimmedLines = line.trim().split("@");
            String currentGroup = trimmedLines[0];
            List<BParam> paramList = resultMap.getOrDefault(currentGroup, new ArrayList<>());
            BParam data = new BParam();
            data.setParaLen(Integer.valueOf(trimmedLines[1]));
            data.setParaCode(trimmedLines[2]);
            data.setProcDesc(trimmedLines[3]);
            paramList.add(data);
            resultMap.putIfAbsent(currentGroup, paramList);
        }
        return resultMap;
    }

    public static List<BWatchRule> getWatchRuleTxt(Map<String, BParam> transParamMap) {

        List<BWatchRule> resultList = new ArrayList<>();
        transParamMap.forEach((tmCode,param)->{
            BWatchRule watchRule = new BWatchRule();
            watchRule.setId(IdUtil.getSnowflakeNextId());
            watchRule.setSatelliteId(param.getSatelliteId());
            watchRule.setTypeId(param.getId());
            watchRule.setType(WatchTypeEnum.TELEMETRY_PARAM);
            watchRule.setFailHandleConfig("{\"autoHandle\":false,\"dingHandleConfig\":{\"open\":true,\"message\":\"\",\"personList\":[\"1896395930899443731\"]}}");
            watchRule.setTarget(WatchTargetEnum.TELEMETRY_PARAM);
            watchRule.setFormulaResult(Boolean.FALSE);
            watchRule.setValidCount(3);
            watchRule.setVersionId(watchRule.getId());
            watchRule.setApplyStatus(ApplyStatus.APPLY_SUCCESS);

            String calcTxt = param.getProcDesc()
                    .replace("W", "")
                    .replace("C", "")
                    .replace("A", "")
                    .replace("V", "")
                    .replace("°/s", "")
                    .replace("°C", "");
            String formula = "", ruleDesc = param.getParaName() + "--异常判断", chineseFormula = "";
            if (calcTxt.contains(",")) {
                //按正常值来配置
                String[] ruleInfos = calcTxt.split(",");
                formula = String.format("%s(%s,%s)", ParamJudgeTypeEnum.IN.getCode(), watchRule.getTypeId(), ruleInfos[0]);
                chineseFormula = String.format("%s_%s" + ParamJudgeTypeEnum.IN.getMsgFmt(), param.getParaCode(), param.getParaName(), calcTxt);
            } else if (calcTxt.contains("~")) {
                //按正常值区间来配置
                String[] ruleInfos = calcTxt.split("~");
                formula = String.format("%s(%s,%s,%s)", ParamJudgeTypeEnum.BETWEEN.getCode(), watchRule.getTypeId(), ruleInfos[0], ruleInfos[1]);
                chineseFormula = String.format("%s_%s" + ParamJudgeTypeEnum.BETWEEN.getMsgFmt(), param.getParaCode(), param.getParaName(), ruleInfos[0] + ruleInfos[1]);
            } else if (calcTxt.contains("＜")) {
                //按正常值区间来配置
                calcTxt = calcTxt.replace("＜", "");
                formula = String.format("%s(%s,%s)", ParamJudgeTypeEnum.LT.getCode(), watchRule.getTypeId(), calcTxt);
                chineseFormula = String.format("%s_%s" + ParamJudgeTypeEnum.LT.getMsgFmt(), param.getParaCode(), param.getParaName(), calcTxt);
            } else if (calcTxt.contains("≤")) {
                //按正常值区间来配置
                calcTxt = calcTxt.replace("≤", "");
                formula = String.format("%s(%s,%s)", ParamJudgeTypeEnum.LE.getCode(), watchRule.getTypeId(), calcTxt);
                chineseFormula = String.format("%s_%s" + ParamJudgeTypeEnum.LE.getMsgFmt(), param.getParaCode(), param.getParaName(), calcTxt);
            } else if ("0".equals(calcTxt) || "-1".equals(calcTxt)) {
                formula = String.format("%s(%s)", ParamJudgeTypeEnum.NOT_UPDATE.getCode(), watchRule.getTypeId());
                chineseFormula = String.format("%s_%s%s", param.getParaCode(), param.getParaName(), ParamJudgeTypeEnum.NOT_UPDATE.getMsgFmt());
            }   else {
//                    formula = String.format("%s(%s)", ParamJudgeTypeEnum.NOT_UPDATE.getCode(),watchRule.getTypeId());
//                    chineseFormula = String.format("%s_%s%s", param.getParaCode(),param.getParaName(),ParamJudgeTypeEnum.NOT_UPDATE.getMsgFmt());
                throw new InvalidParamException("未知类型: " + calcTxt);
            }
            watchRule.setFormula(formula);
            watchRule.setChineseFormula(chineseFormula);
            watchRule.setRuleTitle(ruleDesc);
            watchRule.setRuleDesc(ruleDesc);
            resultList.add(watchRule);
        });
        return resultList;
    }

    public static void main(String[] args) {
        System.out.println("111....".replace("1", "2"));
    }


}
