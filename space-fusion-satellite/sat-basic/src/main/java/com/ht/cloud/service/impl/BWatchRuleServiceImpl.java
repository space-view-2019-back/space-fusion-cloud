package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BWatchRuleMapper;
import com.ht.cloud.model.dto.InstructionApplyInfoDTO;
import com.ht.cloud.model.dto.rule.OperateRuleDTO;
import com.ht.cloud.model.dto.rule.QueryJudeRuleDTO;
import com.ht.cloud.model.dto.rule.SaveWatchRuleConfigDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.*;
import com.ht.cloud.model.vo.QueryWatchVo;
import com.ht.cloud.model.vo.param.AnomalyResult;
import com.ht.cloud.model.vo.param.NormalRange;
import com.ht.cloud.model.vo.rule.ErrorInfoVo;
import com.ht.cloud.model.vo.rule.ErrorInsVo;
import com.ht.cloud.model.vo.rule.RuleCalcExpVo;
import com.ht.cloud.model.vo.rule.RuleParamVo;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.*;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.ArrayUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.RegexUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2022-08-11
 */
@Service
public class BWatchRuleServiceImpl extends ServiceImpl<BWatchRuleMapper, BWatchRule> implements IBWatchRuleService {

    @Autowired
    private BWatchRuleMapper watchRuleMapper;
    @Autowired
    private ISWatchRuleLogService watchRuleLogService;

    @Autowired
    private IBErrorService errorService;
    @Autowired
    private IBErrorInstructionService errorInstructionService;

    @Autowired
    private IBWatchApplyCacheService watchApplyCacheService;

    @Autowired
    private IBSatelliteUnitService satelliteUnitService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    private static char LEFT_PAR = '(', RIGHT_PAR = ')';

    public void translateExp(StringBuffer sb, String exp) {
        if (LEFT_PAR == exp.charAt(0)) {
            int leftCount = 0, rightCount = 0, charCount = 0, startIndex = 1;
            boolean hasLogic = false;
            for (char chars : exp.toCharArray()) {
                if (LEFT_PAR == chars) {
                    leftCount++;
                }
                if (RIGHT_PAR == chars) {
                    rightCount++;
                }
                charCount++;
                if (leftCount == rightCount && leftCount != 0) {
                    if (exp.length() == charCount && !hasLogic) {
                        translateExp(sb, exp.substring(1, charCount - 1));
                        break;
                    }
                    int endIndex = charCount - 1;
                    RuleCalcEnum logic = null;
                    if (charCount + 2 < exp.length()) {
                        logic = RuleCalcEnum.getEnum(exp.substring(charCount, charCount + 2));
                        hasLogic = true;
                    } else if (hasLogic) {
                        endIndex = charCount;
                    }
                    translateExp(sb, exp.substring(startIndex, endIndex));
                    sb.append(ObjectUtil.isNotEmpty(logic) ? logic.getDesc() : StrUtil.EMPTY);
                    startIndex = charCount + 2;
                    leftCount = 0;
                    rightCount = 0;
                }
            }
        } else {
            sb.append(LEFT_PAR).append(translateDtlExp(exp)).append(RIGHT_PAR);
        }
    }

    @Override
    public String transToChineseExp(RuleCalcExpVo expVo) {
        StringBuffer buffer = new StringBuffer();
        transToChineseExp(buffer, expVo);
        return buffer.substring(1, buffer.length() - 1);
    }

    @Override
    public String transToChineseExp(String exp, Long satelliteId) {
        RuleCalcExpVo ruleCalcExpVo = analysisExp(exp,satelliteId);
        return transToChineseExp(ruleCalcExpVo);
    }


    private String translateDtlExp(String exp) {
        StringBuilder sb = new StringBuilder();
        List<Integer> posList = RegexUtil.getPosList("[&|]{2}", exp);
        int lastPost = 0, posSize = posList.size() + 1;
        for (int index = 0; index < posSize; index++) {
            Integer pos = 0, nexIndex = index + 1;
            RuleCalcEnum logic = null;
            if (nexIndex != posSize) {
                pos = posList.get(index);
                // 得到运算符
                logic = RuleCalcEnum.getEnum(exp.substring(pos, pos + 2));
            } else {
                pos = exp.length();
            }
            RuleParamVo paramVo = analysisParamExp(exp.substring(lastPost, pos), null, true);
            String[] valArray = paramVo.getValues();
            if (ParamJudgeTypeEnum.IN.equals(paramVo.getRuleType())
                    || ParamJudgeTypeEnum.NOT_IN.equals(paramVo.getRuleType())) {
                valArray[0] = StrUtil.join(",", (Object[]) valArray);
            }
            sb.append(paramVo.getParamCode()).append(StrUtil.EMPTY)
                    .append(String.format(paramVo.getRuleType().getMsgFmt(), (Object[]) valArray))
                    .append(ObjectUtil.isNotEmpty(logic) ? logic.getDesc() : StrUtil.EMPTY);
            lastPost = pos + 2;
        }
        return sb.toString();
    }


    @Override
    public String transToExp(RuleCalcExpVo expVo) {
        return transToExp(expVo, false);
    }

    private String transToExp(RuleCalcExpVo expVo, boolean isSave) {
        StringBuffer buffer = new StringBuffer();
        transToExpIng(buffer, expVo, isSave);
        return buffer.substring(1, buffer.length() - 1);
    }

    private WatchTargetEnum getTarget(Integer type) {
        return WatchTargetEnum.getEnum(type / 10);
    }

    @Override
    @Transactional
    public CommonResponse<?> saveOrUpdateConfig(List<SaveWatchRuleConfigDTO> configDTOList, Long insertUserId) {
        // 审批信息要搞起
        List<BWatchRule> watchRuleList = new ArrayList<>();
        List<BError> errorList = new ArrayList<>();
        List<Long> removeErrorInsList = new ArrayList<>();
        List<BErrorInstruction> errorInstructionList = new ArrayList<>();
        Long versionId = IdUtil.getSnowflakeNextId();
        OperateType operateType = OperateType.ADD;
        for (SaveWatchRuleConfigDTO configDTO : configDTOList) {
            BWatchRule ety = configDTO.tranRule();

            ety.setFormula(transToExp(configDTO.getFormulaInfo(), true));
            ety.setTarget(getTarget(ety.getType().getType()));
            ety.setApplyList(configDTO.getApplyList().stream().map(item -> new InstructionApplyInfoDTO(item, ApplyStatus.APPLY)).collect(Collectors.toList()));
            ety.setVerifyList(configDTO.getApplyList().stream().map(item -> new InstructionApplyInfoDTO(item, ApplyStatus.VERIFY)).collect(Collectors.toList()));
            ety.applyInfoToJson();
            ety.setVersionId(versionId);
            ety.setCommitUserId(insertUserId);
            ety.setFormulaResult(configDTO.getFormulaResult());
            ety.setFormula(transToExp(configDTO.getFormulaInfo(), true));
            ety.setChineseFormula(transToChineseExp(configDTO.getFormulaInfo()));
            ety.setValidCount(configDTO.getValidCount());
            ety.setRuleTitle(configDTO.getRuleTitle());
            ety.setTypeId(configDTO.getTypeId());
            ety.setUnitId(configDTO.getUnitId());
            if (ety.getFormulaResult()) {
                ety.setSuccessHandleConfig(JacksonUtil.toJsonString(configDTO.getHandleConfig()));
            } else {
                ety.setFailHandleConfig(JacksonUtil.toJsonString(configDTO.getHandleConfig()));
            }
            watchRuleList.add(ety);
            if (ObjectUtil.isNull(ety.getId())) {
                ety.setId(IdUtil.getSnowflakeNextId());
            } else {
                operateType = OperateType.UPDATE;
                BWatchRule dbRule = getById(ety.getId());
                if (ObjectUtil.isNull(dbRule)) {
                    return CommonResponse.error(" 配置不存在，请检查");
                }
                BWatchApplyCache bWatchApplyCache = watchApplyCacheService.getEditData(dbRule.getVersionId());
                if (ObjectUtil.isNull(bWatchApplyCache) || bWatchApplyCache.getApplyStatus().unEdit()) {
                    return CommonResponse.error(" 当前状态不可编辑，请检查");
                }
                if (ApplyStatus.UN_COMMIT.equals(bWatchApplyCache.getApplyStatus())) {
                    ety.setVersionId(dbRule.getVersionId());
                }
                if (ObjectUtil.isNotNull(ety.getUnitId())) {
                    ety.setUnitInfo(satelliteUnitService.getById(ety.getUnitId()).getDevice());
                }
                BSatellite satellite = satelliteService.getById(dbRule.getSatelliteId());
                if (ObjectUtil.isNull(satellite) || !satellite.getStatus()) {
                    return CommonResponse.error(" 卫星不可用，请检查");
                }
            }
            if (WatchTargetEnum.DIRECT_INS_COM.equals(ety.getTarget())
                    || WatchTargetEnum.INDIRECT_INS_COM.equals(ety.getTarget())
                    || WatchTargetEnum.PROGRAM_DATA_BLOCK_COM.equals(ety.getTarget())
                    || WatchTargetEnum.PROGRAM_INS_BLOCK_COM.equals(ety.getTarget())
                    || WatchTargetEnum.DIRECT_INS_PRI.equals(ety.getTarget())) {
                if (lambdaQuery()
                        .eq(BWatchRule::getSatelliteId, configDTO.getSatelliteId())
                        .eq(BWatchRule::getType, ety.getType())
                        .ne(ObjectUtil.isNotNull(configDTO.getId()), BWatchRule::getId, configDTO.getId())
                        .count() > 0) {
                    return CommonResponse.error(ety.getTarget().getDesc() + " 配置已存在，请勿重复添加");
                }
            }
            // 指令判断规则，需要特殊处理
            if (WatchTypeEnum.ERROR_RULE.getType().equals(configDTO.getType())) {
                if (ObjectUtil.isEmpty(configDTO.getErrorInfo())) {
                    return CommonResponse.error("缺少故障信息");
                }
                ErrorInfoVo errorInfoVo = configDTO.getErrorInfo();
                if (StrUtil.hasBlank(errorInfoVo.getCode(), errorInfoVo.getName()
                        , errorInfoVo.getMainSystem(), errorInfoVo.getRelatedSystem())) {
                    return CommonResponse.error("故障信息不完整");
                }
                if (ObjectUtil.isEmpty(errorInfoVo.getPriority())
                        || errorInfoVo.getPriority() > 9 || errorInfoVo.getPriority() < 0) {
                    return CommonResponse.error("优先级别为1~9");
                }
                BError bError = configDTO.getErrorInfo().transError();
                if (ObjectUtil.isEmpty(bError.getId())) {
                    bError.setInsertTime(LocalDateTime.now());
                    bError.setSatelliteId(configDTO.getSatelliteId());
                }
                errorList.add(bError);
                // ErrorIns 和 watchrule 直接全部移除
                List<Long> curRemoveErrorInsList = errorInstructionService.lambdaQuery().select(BErrorInstruction::getId).eq(BErrorInstruction::getErrorId, bError.getId()).list().stream().map(removeItem -> removeItem.getId()).collect(Collectors.toList());
                if (CollectionUtil.isNotEmpty(curRemoveErrorInsList)) {
                    removeErrorInsList.addAll(curRemoveErrorInsList);
                    errorInstructionService.lambdaUpdate().in(BErrorInstruction::getId, removeErrorInsList).remove();
                    removeErrorInsList.add(bError.getId());
                    lambdaUpdate().in(BWatchRule::getTypeId, removeErrorInsList).remove();
                }
                analysisErrorIns(configDTO, ety.getSuccessHandleConfig(), errorInstructionList, watchRuleList);
                ety.setSuccessHandleConfig(JacksonUtil.toJsonString(configDTO.getHandleConfig()));
                ety.setTypeId(bError.getId());
                ety.setRuleDesc(WatchTargetEnum.ERROR_RULE.getDesc() + "_" + bError.getName());
                watchRuleList.forEach(rule -> {
                    rule.setTarget(getTarget(rule.getType().getType()));
                });
                if (CollectionUtil.isNotEmpty(errorInstructionList)) {
                    for (BErrorInstruction item : errorInstructionList) {
                        item.setErrorId(bError.getId());
                    }
                    errorInstructionService.saveOrUpdateBatch(errorInstructionList);
                }

            }
            ety.setApplyStatus(ApplyStatus.VERIFY);
        }

        BWatchRule watchRule = watchRuleList.get(0);

        BWatchApplyCache watchApplyCache = BWatchApplyCache.newApplyCache(watchRule);
        watchApplyCache.setOperateType(operateType);
        watchApplyCache.setApplyStatus(ApplyStatus.VERIFY);
        watchApplyCache.setRuleId(watchRule.getId());
        watchApplyCache.setDataType(watchRule.getTarget().getDataType());
        watchApplyCache.setApplyInfo(watchRule.getApplyInfo());
        watchApplyCache.setVerifyInfo(watchRule.getVerifyInfo());
        watchApplyCache.setCreateTime(LocalDateTime.now());
        watchApplyCache.setUpdateTime(LocalDateTime.now());

        SWatchRuleLog log = watchApplyCache.newLog(watchApplyCache.getUpdateTime(), insertUserId);
        log.setDescription(watchApplyCache.getOperateType().getDesc() + "-申请");
        log.setOperateType(watchApplyCache.getOperateType());
        log.setRuleId(watchRule.getId());
        log.setDataType(watchRule.getTarget().getDataType());

        saveOrUpdateBatch(watchRuleList);
        if (CollectionUtil.isNotEmpty(errorList)) {
            errorService.saveBatch(errorList);
            log.setDataInfo(errorList.get(0).transLogData());
        } else {
            log.setDataInfo(watchApplyCache.getTitleInfo());
        }
        watchRuleLogService.save(log);
        watchApplyCacheService.save(watchApplyCache);
        return CommonResponse.success();
    }

    @Override
    public Page<QueryWatchVo> queryList(QueryJudeRuleDTO dto) {
        Page<BWatchRule> page = watchRuleMapper.queryList(dto);
        if (CollectionUtil.isNotEmpty(page.getRecords())) {
            Page<QueryWatchVo> retPage = new Page(page.getCurrent(), page.getSize(), page.getTotal());
            retPage.setRecords(queryListGroup(page.getRecords()));
            return retPage;
        }
        return new Page<>();
    }

    public List<QueryWatchVo> queryListGroup(List<BWatchRule> queryList) {
        if (CollectionUtil.isEmpty(queryList)) {
            return new ArrayList<>();
        }
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();

        queryList.forEach(item -> {
            if(StrUtil.isNotBlank(item.getFormula())){
                item.setFormula(idTrans(item.getFormula()));
            }
            item.initApplyInfo();
        });
        List<BWatchApplyCache> watchApplyCacheList =
                watchApplyCacheService.lambdaQuery().select(BWatchApplyCache::getUpdateTime,BWatchApplyCache::getCommitUserId,  BWatchApplyCache::getVersionId, BWatchApplyCache::getApplyInfo, BWatchApplyCache::getVerifyInfo
                                , BWatchApplyCache::getApplyStatus, BWatchApplyCache::getOperateType)
                        .in(BWatchApplyCache::getVersionId,
                                queryList.stream().map(item -> item.getVersionId()).collect(Collectors.toList())
                        ).list();
        Set<Long> userIdSet = watchApplyCacheList.stream().map(item -> item.getCommitUserId()).collect(Collectors.toSet());

        if (CollectionUtil.isNotEmpty(userIdSet)) {
            // userMap.putAll(userService.lambdaQuery().in(SUser::getId, userIdSet).list().stream().collect(Collectors.toMap(e -> e.getId(), e -> e.getNickname())));
        }
        Map<Long, BWatchApplyCache> applyCacheMap = watchApplyCacheList.stream().collect(Collectors.toMap(BWatchApplyCache::getVersionId, e -> e));

        Set<Long> queryErrorId = queryList.stream().filter(item -> WatchTargetEnum.ERROR_RULE.equals(item.getTarget()))
                .map(item -> item.getTypeId()).collect(Collectors.toSet());
        Map<Long, BError> queryErrorMap = new HashMap<>();

        if (CollectionUtil.isNotEmpty(queryErrorId)) {
            queryErrorMap.putAll(errorService.lambdaQuery().in(BError::getId, queryErrorId).list().stream().collect(Collectors.toMap(BError::getId, e -> e)));
        }
//        Map<String, List<BWatchRule>> groupMap = queryList.stream().collect(Collectors.groupingBy(e -> getGroupKey(e)));
        Map<Long, List<BWatchRule>> groupMap = queryList.stream().collect(Collectors.groupingBy(BWatchRule::getVersionId));
        List<QueryWatchVo> retList = new ArrayList<>();
        groupMap.forEach((versionId, watchRuleList) -> {
            BWatchRule firstRule = watchRuleList.getFirst();
            BWatchApplyCache watchApplyCache = applyCacheMap.get(versionId);
            QueryWatchVo addVo = QueryWatchVo.builder()
                    .watchRuleId(firstRule.getId())
                    .dataId(firstRule.getVersionId())
                    .target(firstRule.getTarget())
                    .disable(firstRule.isDisable())
                    .desc(firstRule.getRuleDesc())
                    .unitId(firstRule.getUnitId())
                    .formulaResult(firstRule.getFormulaResult())
                    .source(firstRule.getSource())
                    .anomalyResultTime(firstRule.getAnomalyResultTime())
                    .versionId(firstRule.getVersionId())
                    .satelliteId(firstRule.getSatelliteId())
                    .handleFlag(firstRule.getHandleFlag())
                    .applyStatus(firstRule.getApplyStatus())
                    .build();
            addVo.setWatchMap(watchRuleList.stream().collect(Collectors.toMap(e -> e.getType().getType(), e -> e)));
            if(ObjectUtil.isNotNull(watchApplyCache)){
                addVo.setUpdateTime(watchApplyCache.getUpdateTime());
                addVo.setUpdateUser(userBasicInfoVoMap.get(watchApplyCache.getCommitUserId()).getNickname());
                addVo.setApplyCache(watchApplyCache);
                addVo.getApplyCache().initApplyInfo();
            }
            if(StrUtil.isNotBlank(firstRule.getAnomalyResult())){
                addVo.setAnomalyResult(JacksonUtil.parseObject(firstRule.getAnomalyResult(), AnomalyResult.class));
            }
            if(WatchTypeEnum.TELEMETRY_PARAM.equals(firstRule.getType())){
                addVo.setParamType(ServiceUtil.instance.getParamMap().get(firstRule.getTypeId()).getParamType());
            }
            retList.add(addVo);
        });
        Collections.sort(retList, Comparator.comparing(QueryWatchVo::getHandleFlag).thenComparing(QueryWatchVo::getVersionId).reversed());
        return retList;
    }


    @Override
    public CommonResponse<?> removeEty(List<Long> removeIds) {
        List<BWatchRule> watchRuleList = lambdaQuery().select(BWatchRule::getTarget, BWatchRule::getTypeId).in(BWatchRule::getId, removeIds).list();
        if (CollectionUtil.isEmpty(watchRuleList)) {
            return CommonResponse.success();
        }
        Set<Long> errorIdSet = watchRuleList.stream().filter(item -> WatchTargetEnum.ERROR_RULE.equals(item.getTarget())).map(item -> item.getTypeId()).collect(Collectors.toSet());
        if (CollectionUtil.isNotEmpty(errorIdSet)) {
            errorInstructionService.lambdaUpdate().in(BErrorInstruction::getErrorId, errorIdSet).remove();
        }
        lambdaUpdate().in(BWatchRule::getId, removeIds).remove();
        return CommonResponse.success();
    }

    private RuleCalcExpVo getEmptyExpVo() {
        RuleCalcExpVo empty = RuleCalcExpVo.builder().fakeId(IdUtil.fastUUID()).isLast(true).type("branch").build();
        RuleCalcExpVo dtl = RuleCalcExpVo.builder().form(RuleParamVo.builder().build()).fakeId(IdUtil.fastUUID()).isLast(true).type("condition").build();
        empty.getChildren().add(dtl);
        return empty;
    }

    @Override
    public CommonResponse<?> showErrorInfo(Long errorId) {
        List<BErrorInstruction> errorInstructionList = errorInstructionService.lambdaQuery().eq(BErrorInstruction::getErrorId, errorId).orderByAsc(BErrorInstruction::getSort).list();
        if (CollectionUtil.isEmpty(errorInstructionList)) {
            return CommonResponse.success();
        }
        List<Long> errorInsId = errorInstructionList.stream().map(item -> item.getId()).collect(Collectors.toList());
        String watchRuleKeyFmt = "%s_%s";
        Map<String, BWatchRule> watchRuleMap = lambdaQuery().in(BWatchRule::getTypeId, errorInsId).list().stream().collect(Collectors.toMap(e -> String.format(watchRuleKeyFmt, e.getType(), e.getTypeId()), e -> e));
        List<BErrorInstruction> mainList = errorInstructionList.stream().filter(item -> ObjectUtil.isEmpty(item.getParentId())).collect(Collectors.toList());
        Map<Long, List<BErrorInstruction>> errorInsGroupMap = errorInstructionList.stream().filter(item -> ObjectUtil.isNotEmpty(item.getParentId())).collect(Collectors.groupingBy(BErrorInstruction::getParentId));
        List<ErrorInsVo> ret = new ArrayList<>();
        mainList.forEach(errorInstruction -> {
            BWatchRule priBeforeWatch = watchRuleMap.get(String.format(watchRuleKeyFmt, WatchTypeEnum.ERROR_INS_PRI_BEFORE, errorInstruction.getId()));
            BWatchRule priAfterWatch = watchRuleMap.get(String.format(watchRuleKeyFmt, WatchTypeEnum.ERROR_INS_PRI_AFTER, errorInstruction.getId()));
            ErrorInsVo instructionVo = ErrorInsVo.builder()
                    .type(RuleNoteTypeEnum.INSTRUCTION)
                    .sort(errorInstruction.getSort())
                    .fakeId(IdUtil.getSnowflake(0, 0).nextId())
                    .instructionId(errorInstruction.getInstructionId())
                    .errorId(errorInstruction.getErrorId())
                    .postFormula(ObjectUtil.isNotEmpty(priAfterWatch) ? idTrans(priAfterWatch.getFormula()) : StrUtil.EMPTY)
                    .postFormulaInfo(ObjectUtil.isNotEmpty(priAfterWatch) ? analysisExp(priAfterWatch.getFormula(), null) : getEmptyExpVo())
                    .preFormula(ObjectUtil.isNotEmpty(priBeforeWatch) ? idTrans(priBeforeWatch.getFormula()) : StrUtil.EMPTY)
                    .preFormulaInfo(ObjectUtil.isNotEmpty(priBeforeWatch) ? analysisExp(priBeforeWatch.getFormula(), null) : getEmptyExpVo())
                    .build();
            ret.add(instructionVo);
            List<BErrorInstruction> subList = errorInsGroupMap.get(errorInstruction.getId());
            if (CollectionUtil.isNotEmpty(subList)) {
                subList.sort(Comparator.comparing(BErrorInstruction::getSort));
                ErrorInsVo branchVo = ErrorInsVo.builder()
                        .type(RuleNoteTypeEnum.BRANCH)
                        .fakeId(IdUtil.getSnowflake(0, 0).nextId())
                        .sort(errorInstruction.getSort())
                        .build();
                ret.add(branchVo);
                subList.forEach(subErrorIns -> {
                    BWatchRule groupPriBeforeWatch = watchRuleMap.get(String.format(watchRuleKeyFmt, WatchTypeEnum.ERROR_INS_GROUP_PRI_BEFORE, subErrorIns.getId()));
                    ErrorInsVo groupVo = ErrorInsVo.builder()
                            .type(RuleNoteTypeEnum.GROUP)
                            .fakeId(IdUtil.getSnowflake(0, 0).nextId())
                            .parentId(branchVo.getFakeId())
                            .sort(subErrorIns.getSort())
                            .preFormula(idTrans(groupPriBeforeWatch.getFormula()))
                            .preFormulaInfo(analysisExp(groupPriBeforeWatch.getFormula(), null))
                            .build();
                    branchVo.getChildren().add(groupVo);
                    List<BErrorInstruction> subDtlList = errorInsGroupMap.get(subErrorIns.getId());
                    if (CollectionUtil.isNotEmpty(subDtlList)) {
                        subDtlList.sort(Comparator.comparing(BErrorInstruction::getSort));
                        subDtlList.forEach(subDtl -> {
                            BWatchRule subPriBeforeWatch = watchRuleMap.get(String.format(watchRuleKeyFmt, WatchTypeEnum.ERROR_INS_GROUP_PRI_BEFORE, subDtl.getId()));
                            BWatchRule subPriAfterWatch = watchRuleMap.get(String.format(watchRuleKeyFmt, WatchTypeEnum.ERROR_INS_GROUP_PRI_AFTER, subDtl.getId()));
                            groupVo.getChildren().add(ErrorInsVo.builder()
                                    .type(RuleNoteTypeEnum.INSTRUCTION)
                                    .sort(subDtl.getSort())
                                    .fakeId(IdUtil.getSnowflake(0, 0).nextId())
                                    .instructionId(subDtl.getInstructionId())
                                    .errorId(subDtl.getErrorId())
                                    .parentId(groupVo.getFakeId())
                                    .postFormula(ObjectUtil.isNotEmpty(subPriAfterWatch) ? idTrans(subPriAfterWatch.getFormula()) : StrUtil.EMPTY)
                                    .postFormulaInfo(ObjectUtil.isNotEmpty(subPriAfterWatch) ? analysisExp(subPriAfterWatch.getFormula(), null) : getEmptyExpVo())
                                    .preFormula(ObjectUtil.isNotEmpty(subPriBeforeWatch) ? idTrans(subPriBeforeWatch.getFormula()) : StrUtil.EMPTY)
                                    .preFormulaInfo(ObjectUtil.isNotEmpty(subPriBeforeWatch) ? analysisExp(subPriBeforeWatch.getFormula(), null) : getEmptyExpVo())
                                    .build());
                        });
                    }
                });
            }
        });
        return CommonResponse.success(ret);
    }

    @Override
    public List<BWatchApplyCache> getOperateList(OperateRuleDTO dataDto) {
        return watchRuleMapper.getOperateList(dataDto);
    }

    @Override
    public void updateBatchApply(List<BWatchApplyCache> batchUpdateInsList) {
        watchRuleMapper.updateBatchApply(batchUpdateInsList, Boolean.FALSE);
    }

    @Override
    public void resetVersion(Long ruleId, Long versionId) {
        lambdaUpdate().eq(BWatchRule::getId, ruleId).set(BWatchRule::getApplyStatus, ApplyStatus.VERIFY).set(BWatchRule::getVersionId, versionId).update();
    }

    @Override
    public Long unHandleCount(String loginId) {
        return watchRuleMapper.unHandleCount(loginId);
    }

    @Override
    public List<QueryWatchVo> assignRuleList(Long unitId) {
        return queryListGroup(watchRuleMapper.assignRuleList(unitId));
    }

    /**
     * 应用规则并发起审批
     * @param watchRule
     * @param normalRange
     */
    @Override
    public void userAnomalyResult(BWatchRule watchRule, NormalRange normalRange) {
        watchRule.setVersionId(IdUtil.getSnowflakeNextId());

        //规则复写 (notBetween(1750408174519513092,-0.1,4.999)&
        String formula  = String.format("notBetween(%s,%s,%s)",watchRule.getTypeId(),normalRange.getLowerBound(),normalRange.getUpperBound()),
                chineseFormula = transToChineseExp(formula, watchRule.getSatelliteId()) ;
        watchRule.setFormula(formula);
        watchRule.setChineseFormula(chineseFormula);
        watchRule.setHandleFlag(1);
        if(!watchRule.getFormulaResult()){
            watchRule.setFormulaResult(Boolean.TRUE);
            watchRule.setSuccessHandleConfig(watchRule.getFailHandleConfig());
        }
        watchRule.setApplyStatus(ApplyStatus.VERIFY);

        OperateType operateType = OperateType.UPDATE;
        BWatchApplyCache watchApplyCache = BWatchApplyCache.newApplyCache(watchRule);
        watchApplyCache.setOperateType(operateType);
        watchApplyCache.setApplyStatus(ApplyStatus.VERIFY);
        watchApplyCache.setRuleId(watchRule.getId());
        watchApplyCache.setDataType(watchRule.getTarget().getDataType());
        watchApplyCache.setApplyInfo(watchRule.getApplyInfo());
        watchApplyCache.setVerifyInfo(watchRule.getVerifyInfo());
        watchApplyCache.setCreateTime(LocalDateTime.now());
        watchApplyCache.setUpdateTime(LocalDateTime.now());
        watchApplyCache.setCommitUserId(SpaceFusionStpUtil.getLoginId());

        SWatchRuleLog log = watchApplyCache.newLog(watchApplyCache.getUpdateTime(), SpaceFusionStpUtil.getLoginId());
        log.setDescription("AI规则应用-申请");
        log.setOperateType(watchApplyCache.getOperateType());
        log.setRuleId(watchRule.getId());
        log.setDataType(watchRule.getTarget().getDataType());
        log.setDataInfo(watchApplyCache.getTitleInfo());




        updateById(watchRule);
        watchRuleLogService.save(log);
        watchApplyCacheService.save(watchApplyCache);
    }

    @Override
    public void updateBatchRule(List<BWatchApplyCache> batchUpdateInsList) {
            watchRuleMapper.updateBatchRule(batchUpdateInsList);
    }

    @Override
    public RuleCalcExpVo analysisExp(String exp, Long satelliteId) {
        RuleCalcExpVo expVo = RuleCalcExpVo.builder()
                .fakeId(IdUtil.fastUUID())
                .isLast(true)
                .type(RuleNoteTypeEnum.BRANCH.getCode()).build();
        analysisExpIng(expVo, satelliteId, exp);
        return expVo;
    }

    private String idTrans(String exp) {
        Map<String, BParam> transMap = new HashMap<>();
        RegexUtil.getSnowflakeIds(exp).stream().collect(Collectors.toSet()).forEach(item -> {
            BParam param = CacheService.getParamCache(item);
            if (ObjectUtil.isNotEmpty(param)) {
                transMap.put(item, param);
            }
        });
        for (String key : transMap.keySet()) {
            exp = exp.replaceAll(key, transMap.get(key).getParaCode());
        }
        return exp;
    }

    private void analysisExpIng(RuleCalcExpVo expVo, Long satelliteId, String exp) {
        if (LEFT_PAR == exp.charAt(0)) {
            int leftCount = 0, rightCount = 0, charCount = 0, startIndex = 1;
            boolean hasLogic = false;
            for (char chars : exp.toCharArray()) {
                if (LEFT_PAR == chars) {
                    leftCount++;
                }
                if (RIGHT_PAR == chars) {
                    rightCount++;
                }
                charCount++;
                if (leftCount == rightCount && leftCount != 0) {
                    if (exp.length() == charCount && !hasLogic) {
                        analysisExpIng(expVo, satelliteId, exp.substring(1, charCount - 1));
                        break;
                    }
                    int endIndex = charCount - 1;
                    RuleCalcEnum logic = null;
                    if (charCount + 2 < exp.length()) {
                        logic = RuleCalcEnum.getEnum(exp.substring(charCount, charCount + 2));
                        hasLogic = true;
                    } else if (hasLogic) {
                        endIndex = charCount;
                    }
                    RuleCalcExpVo addExpVo = RuleCalcExpVo.builder().form(null).fakeId(IdUtil.fastUUID())
                            .isLast(ObjectUtil.isNotEmpty(logic) ? false : true)
                            .logic(ObjectUtil.isNotEmpty(logic) ? logic.getCode() : null).type(RuleNoteTypeEnum.BRANCH.getCode()).build();
                    analysisExpIng(addExpVo, satelliteId, exp.substring(startIndex, endIndex));
                    startIndex = charCount + 3;
                    expVo.getChildren().add(addExpVo);
                    leftCount = 0;
                    rightCount = 0;
                }
            }
        } else {
            expVo.getChildren().addAll(analysisDtlExp(exp, satelliteId));
        }
    }

    /**
     * @param exp
     * @return
     */
    private List<RuleCalcExpVo> analysisDtlExp(String exp, Long satelliteId) {
        List<RuleCalcExpVo> ret = new ArrayList<>();
        List<Integer> posList = RegexUtil.getPosList("[&|]{2}", exp);
        int lastPost = 0, posSize = posList.size() + 1;
        for (int index = 0; index < posSize; index++) {
            Integer pos = 0, nexIndex = index + 1;
            RuleCalcEnum logic = null;
            if (nexIndex != posSize) {
                pos = posList.get(index);
                // 得到运算符
                logic = RuleCalcEnum.getEnum(exp.substring(pos, pos + 2));
            } else {
                pos = exp.length();
            }
            RuleParamVo paramVo = analysisParamExp(exp.substring(lastPost, pos), satelliteId, false);
            ret.add(RuleCalcExpVo.builder().form(paramVo)
                    .fakeId(IdUtil.fastUUID())
                    .isLast(ObjectUtil.isNotEmpty(logic) ? false : true)
                    .logic(ObjectUtil.isNotEmpty(logic) ? logic.getCode() : null)
                    .type(RuleNoteTypeEnum.CONDITION.getCode()).build());
            lastPost = pos + 2;
        }
        return ret;
    }

    private void analysisErrorIns(SaveWatchRuleConfigDTO ruleDto, String config, List<BErrorInstruction> errorInstructions, List<BWatchRule> watchRules) {
//        if (StrUtil.isNotBlank(config)) {
//            JSONArray confgJson = JSONArray.parseArray(config);
//            for (int index = 0; index < confgJson.size(); index++) {
//                JSONObject configObj = confgJson.getJSONObject(index);
//                if (configObj.getBoolean("selected")) {
//                    if ("自动处置".equals(configObj.getString("title"))) {
//                        JSONObject autoConfig = configObj.getJSONArray("children").getJSONObject(0);
//                        String configInfo = autoConfig.getString("config");
//                        List<ErrorInsVo> errorInsVos = JacksonUtil.parseObject(configInfo, new TypeReference<List<ErrorInsVo>>() {
//                        });
//                        List<BErrorInstruction> analysisList = analysisErrorInsJson(errorInsVos, null, ruleDto.getTypeId(), ruleDto.getSatelliteId(), false);
//                        analysisList.forEach(item -> {
//                            if (CollectionUtil.isNotEmpty(item.getWatchRuleList())) {
//                                watchRules.addAll(item.getWatchRuleList());
//                            }
//                        });
//                        errorInstructions.addAll(analysisList);
//                        autoConfig.getJSONArray("config").clear();
//                    }
//                }
//            }
//            ruleDto.setSuccessHandleConfig(JacksonUtil.toJsonString(confgJson));
//        }
    }

    private List<BErrorInstruction> analysisErrorInsJson(List<ErrorInsVo> errorInsVos, Long parentId, Long errorId, Long satelliteId, boolean isGroup) {
        List<BErrorInstruction> ret = new ArrayList<>();
        AtomicInteger sort = new AtomicInteger(1);
        Long nexParentId = parentId;
        for (ErrorInsVo errorInsVo : errorInsVos) {
            RuleNoteTypeEnum nodeType = errorInsVo.getType();
            BErrorInstruction addEty = BErrorInstruction.builder()
                    .errorId(errorId)
                    .parentId(parentId)
                    .id(IdUtil.getSnowflake(0, 0).nextId())
                    .sort(sort.getAndIncrement()).build();
            boolean formGroup = false, fromIns = false, isAdd = true;
            switch (nodeType) {
                case INSTRUCTION:
                    addEty.setType(isGroup ? ErrorInsTypeEnum.GROUP : ErrorInsTypeEnum.ERROR_INS);
                    addEty.setInstructionId(errorInsVo.getInstructionId());
                    if (ObjectUtil.isNotEmpty(errorInsVo.getPostFormulaInfo())) {
                        addWatchEty(satelliteId, addEty, isGroup ? WatchTypeEnum.ERROR_INS_GROUP_PRI_AFTER : WatchTypeEnum.ERROR_INS_PRI_AFTER, transToExp(errorInsVo.getPostFormulaInfo(), true));
                    }
                    if (ObjectUtil.isNotEmpty(errorInsVo.getPreFormulaInfo())) {
                        addWatchEty(satelliteId, addEty, isGroup ? WatchTypeEnum.ERROR_INS_GROUP_PRI_BEFORE : WatchTypeEnum.ERROR_INS_PRI_BEFORE, transToExp(errorInsVo.getPreFormulaInfo(), true));
                    }
                    nexParentId = addEty.getId();
                    break;
                case BRANCH:
                    isAdd = false;
                    break;
                case GROUP:
                    formGroup = true;
                    addEty.setType(ErrorInsTypeEnum.BRANCH);
                    nexParentId = addEty.getId();
                    addWatchEty(satelliteId, addEty, WatchTypeEnum.ERROR_INS_GROUP_PRI_BEFORE, transToExp(errorInsVo.getPreFormulaInfo(), true));
                    break;
                default:
                    /*其他什么都不做*/
                    break;
            }
            if (isAdd) {
                ret.add(addEty);
            }
            if (CollectionUtil.isNotEmpty(errorInsVo.getChildren())) {
                ret.addAll(analysisErrorInsJson(errorInsVo.getChildren(), nexParentId, errorId, satelliteId, formGroup));
            }
        }
        return ret;
    }

    private void addWatchEty(Long satelliteId, BErrorInstruction errorIns, WatchTypeEnum watchTypeEnum, String formula) {
        if (StrUtil.isEmpty(formula)) {
            throw new RuntimeException("表达式传参错误");
        }
        errorIns.getWatchRuleList().add(
                BWatchRule.builder()
                        .type(watchTypeEnum)
                        .typeId(errorIns.getId())
                        .formula(formula)
                        .satelliteId(satelliteId)
                        .disable(false).build()
        );
    }

    /**
     * incr(xs001,1,2)
     *
     * @param exp
     * @return
     */
    private RuleParamVo analysisParamExp(String exp, Long satelliteId, boolean showVal) {
        String[] expInfos = exp.split("\\(");
        ParamJudgeTypeEnum typeEnum = ParamJudgeTypeEnum.getEnum(expInfos[0].trim());
        String[] expVals = expInfos[1].replaceAll("\\)", "").split(","), vals = new String[expVals.length - 1];
        String paramCodeInfo = expVals[0];
        try {
            Long.parseLong(expVals[0]);
        } catch (Exception e) {
            paramCodeInfo += (ObjectUtil.isEmpty(satelliteId) ? StrUtil.EMPTY : "_" + satelliteId);
        }
        BParam param = CacheService.getParamCache(paramCodeInfo);
        Map<String, String> valMap = new HashMap<>();
        if ((ParamJudgeTypeEnum.IN.equals(typeEnum)
                || ParamJudgeTypeEnum.NOT_IN.equals(typeEnum))
                && ObjectUtil.isNotEmpty(param)
                && StrUtil.isNotEmpty(param.getProcDesc())) {
            String[] descArray = param.getProcDesc().split("\\|");
            for (String desc : descArray) {
                String[] descInfo = desc.split("\\-");
                valMap.put(descInfo[0], descInfo[1]);
            }
        }
        for (int index = 1; index < expVals.length; index++) {
            String val = expVals[index].replace(")", "").trim();
            vals[index - 1] = val;
            if (showVal) {
                vals[index - 1] = valMap.getOrDefault(val, val);
            }
        }
        return RuleParamVo.builder().values(vals)
                .paramCode(param.getParaCode())
                .paramId(param.getId())
                .ruleType(typeEnum)
                .build();
    }

    private static void transToExpIng(StringBuffer buffer, RuleCalcExpVo expVo, boolean isSave) {
        boolean isBranch = RuleNoteTypeEnum.BRANCH.getCode().equals(expVo.getType());
        if (isBranch) {
            buffer.append(LEFT_PAR);
        }
        if (CollectionUtil.isNotEmpty(expVo.getChildren())) {
            expVo.getChildren().forEach(item -> {
                if (CollectionUtil.isNotEmpty(item.getChildren())) {
                    transToExpIng(buffer, item, isSave);
                    return;
                }
                RuleParamVo paramVo = item.getForm();
                ParamJudgeTypeEnum ruleType = paramVo.getRuleType();
                String valStr = StrUtil.EMPTY;
                if (CollectionUtil.isNotEmpty(ruleType.getComponents())) {
                    if (StrUtil.hasBlank(paramVo.getValues())) {
                        throw new RuntimeException("表达式错误");
                    }
                    // 避免传入错误数据
                    valStr = "," + ArrayUtil.join(paramVo.getValues(), ",");
                }
                buffer.append(ruleType.getCode()).append("(").append(isSave ? paramVo.getParamId() : paramVo.getParamCode()).append(valStr).append(")");
                if (StrUtil.isNotBlank(item.getLogic())) {
                    buffer.append(RuleCalcEnum.getEnumByCode(item.getLogic()).getCalc());
                }
            });
        }
        if (isBranch) {
            buffer.append(RIGHT_PAR);
        }
        if (StrUtil.isNotBlank(expVo.getLogic())) {
            buffer.append(RuleCalcEnum.getEnumByCode(expVo.getLogic()).getCalc());
        }
    }

    private static void transToChineseExp(StringBuffer buffer, RuleCalcExpVo expVo) {
        boolean isBranch = RuleNoteTypeEnum.BRANCH.getCode().equals(expVo.getType());
        if (isBranch) {
            buffer.append(LEFT_PAR);
        }
        if (CollectionUtil.isNotEmpty(expVo.getChildren())) {
            expVo.getChildren().forEach(item -> {
                if (CollectionUtil.isNotEmpty(item.getChildren())) {
                    transToChineseExp(buffer, item);
                    return;
                }
                RuleParamVo paramVo = item.getForm();
                ParamJudgeTypeEnum ruleType = paramVo.getRuleType();
                String valStr = StrUtil.EMPTY;
                if (CollectionUtil.isNotEmpty(ruleType.getComponents())) {
                    if (StrUtil.hasBlank(paramVo.getValues())
                            || paramVo.getValues().length < ruleType.getComponents().size()) {
                        throw new RuntimeException(String.format("表达式： %s-%s 错误", paramVo.getParamCode(), ruleType.getDesc()));
                    }
                    // 避免传入错误数据
                    valStr = ArrayUtil.join(paramVo.getValues(), StrUtil.COMMA);
                }
                switch (ruleType) {
                    case NOT_IN, IN -> {
                        valStr = CollectionUtil.join(
                                Arrays.stream(paramVo.getValues()).map(val ->
                                        String.format("%s`-%s`", val, ServiceUtil.instance.getParamDescMap().get(paramVo.getParamId()).getOrDefault(Integer.valueOf(val), "未知"))
                                ).collect(Collectors.toList()), StrUtil.COMMA);
                    }
                    case RANGE_CHANGE -> {
                        valStr = Boolean.TRUE.toString().equals(paramVo.getValues()[0]) ? "递增" : "递减";
                        valStr += (",最大变化值" + paramVo.getValues()[1]);
                    }
                }
                BParam param = CacheService.getParamCache(paramVo.getParamId());
                buffer.append(ruleType.transMessage(param.getParaCode() + "_" + param.getParaName(), valStr));
                if (StrUtil.isNotBlank(item.getLogic())) {
                    buffer.append(RuleCalcEnum.getEnumByCode(item.getLogic()).getDesc());
                }
            });
        }
        if (isBranch) {
            buffer.append(RIGHT_PAR);
        }
        if (StrUtil.isNotBlank(expVo.getLogic())) {
            buffer.append(RuleCalcEnum.getEnumByCode(expVo.getLogic()).getDesc());
        }
    }
}