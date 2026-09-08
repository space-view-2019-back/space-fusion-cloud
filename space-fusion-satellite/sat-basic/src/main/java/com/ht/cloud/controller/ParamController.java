package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.dto.*;
import com.ht.cloud.model.dto.algorithmCalc.QueryAlgorithmPackageDTO;
import com.ht.cloud.model.dto.auth.QueryAuthParamDTO;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.RAuthRange;
import com.ht.cloud.model.enums.AuthTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.QueryAuthParamSourceEnum;
import com.ht.cloud.model.enums.algorithmCalc.TriggerTimingTypeEnum;
import com.ht.cloud.model.vo.ParamTotalVo;
import com.ht.cloud.model.vo.algorithmCalc.AlgorithmPackageVo;
import com.ht.cloud.model.vo.param.PackageGroup;
import com.ht.cloud.model.vo.param.PackageParamGroup;
import com.ht.cloud.model.vo.param.SearchParamVo;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SatTelemetryStatisticsFeignService;
import com.ht.cloud.utils.*;
import com.sf.api.feign.SatSpaceDynamicsFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.permission.PermissionHandleDto;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.vo.VueBigSelectVO;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.Sm4Util;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;


/**
 * 参数接口
 */
@Tag(name = "paramController", description = "参数相关的接口，包括参数查询、保存、删除、权限管理等功能")
@Slf4j
@RestController
@SatPermission(satellite = true, apiDesc = "参数权限")
@RequestMapping("/param")
public class ParamController {

    @Autowired
    private IBParamService paramService;

    @Autowired
    private IBPackageService packageService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private SatSpaceDynamicsFeignService satSpaceDynamicsFeignService;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBParamReportService paramReportService;

    @Autowired
    private IRParamReportPermissionService paramReportPermissionService;

    @Autowired
    private IBParamConditionService paramConditionService;

    @Autowired
    private IRParamConditionPermissionService paramConditionPermissionService;

    @Autowired
    private IRAuthRangeService authRangeService;

    @Autowired
    private SatTelemetryStatisticsFeignService satTelemetryStatisticsFeignService;

    /**
     * 获取用户参数分配信息
     */
    @Operation(summary = "获取用户参数分配信息", description = "获取用户参数分配信息")
    @SatPermission(satellite = true, apiDesc = "获取用户参数分配信息")
    @PostMapping(value = "/getParamAssignInfo")
    public CommonResponse<List<VueBigSelectVO>> getParamAssignInfo(@RequestBody @Valid QueryAuthParamDTO satelliteDTO) {
        PermissionHandleDto permissionHandleDto = new PermissionHandleDto();
//        if (SatStpUtil.isCommonUser()) {
//            String redisKey = SatRedisGlobalConstant.HASH_SMC_BASIC_USER_PARAM + SatStpUtil.getLoginId();
//            Object cacheObj = redisService.hGet(redisKey, satelliteDTO.getSatelliteId().toString());
//            if (ObjectUtil.isNotNull(cacheObj)) {
//                List<UserPermissionBO> userPermissionBOList = JacksonUtil.jsonToList((String) cacheObj, UserPermissionBO.class);
//                userPermissionBOList.forEach(teamPermission -> {
//                    switch (teamPermission.getType()) {
//                        // case PARAM -> {
//                        //     teamPermissionService.appendParamPermission(permissionHandleDto, teamPermission.getReferenceId());
//                        // }
//                        // case PACKAGE -> {
//                        //
//                        //
//                        //     teamPermissionService.appendPackagePermission(permissionHandleDto, teamPermission.getReferenceId());
//                        // }
//                        // case ALL_PARAM -> {
//                        //     teamPermissionService.appendSatelliteParamPermission(permissionHandleDto, teamPermission.getReferenceId());
//                        // }
//                    }
//                });
//            }
//        } else {
//            paramService.appendSatelliteParamPermission(permissionHandleDto,satelliteDTO, satelliteDTO.getSatelliteId());
//        }
        List<VueBigSelectVO> retVo = permissionHandleDto.getVueBigSelectVOList();
        algorithmPackageMake(retVo, satelliteDTO);
        paramService.appendSatelliteParamPermission(permissionHandleDto,satelliteDTO, satelliteDTO.getSatelliteId());
        if (satelliteDTO.isOnlyPackage()) {
            retVo.forEach(item -> item.setC(null));
        }
        return CommonResponse.success(retVo);
    }

    private void algorithmPackageMake(List<VueBigSelectVO> retVo, QueryAuthParamDTO satelliteDTO) {
        QueryAlgorithmPackageDTO dto = new QueryAlgorithmPackageDTO();
        dto.setSatelliteId(satelliteDTO.getSatelliteId());
        if(QueryAuthParamSourceEnum.HISTORY_TELEMETRY.equals(satelliteDTO.getQuerySource())){
            dto.setTriggerTimingTypeNotInList(Arrays.asList(TriggerTimingTypeEnum.TIMING_TLE));
        }
        CommonResponse<List<AlgorithmPackageVo>> algorithmPackageListResp = satTelemetryStatisticsFeignService.algorithmPackageList(dto);
        if (!algorithmPackageListResp.isStatus()) {
            log.error("获取算法计算参数包列表失败：{}", algorithmPackageListResp.getMsg());
            return;
        }
        List<AlgorithmPackageVo> algorithmPackageVoList = algorithmPackageListResp.getInfo();
        if (CollectionUtil.isEmpty(algorithmPackageVoList)) {
            return;
        }
        VueBigSelectVO algorithmCalcPackage = VueBigSelectVO.makeVo("算法计算", String.valueOf(AlgorithmTypeEnum.getPackageId()));
        retVo.add(algorithmCalcPackage);
        algorithmCalcPackage.setC(new ArrayList<>());
        if (!satelliteDTO.isOnlyPackage()) {
            algorithmPackageVoList.stream().forEach(algorithmPackageVo -> {
                VueBigSelectVO algorithmPackage = VueBigSelectVO.makeVo(algorithmPackageVo.getParamCode()+"_"+algorithmPackageVo.getParamName(), algorithmPackageVo.getParamCode());
                algorithmPackage.putKey(AlgorithmTypeEnum.getPackageId());
                algorithmPackage.setC(null);
                algorithmCalcPackage.getC().add(algorithmPackage);
            });

           /* CommonResponse<List<AlgorithmPackageVo>> algorithmPackageListResp = satTelemetryStatisticsFeignService.algorithmPackageList(satelliteDTO.getSatelliteId());
            if (algorithmPackageListResp.isStatus()) {
                List<AlgorithmPackageVo> algorithmPackageVoList = algorithmPackageListResp.getInfo();
                if(CollectionUtil.isNotEmpty(algorithmPackageVoList)){
                    algorithmPackageVoList.stream().forEach(algorithmPackageVo -> {
                        VueBigSelectVO algorithmPackage = VueBigSelectVO.makeVo(algorithmPackageVo.getParamCode()+"_"+algorithmPackageVo.getParamName(), algorithmPackageVo.getParamCode());
                        algorithmPackage.putKey(AlgorithmTypeEnum.getPackageId());
                        algorithmPackage.setC(null);
                        algorithmCalcPackage.getC().add(algorithmPackage);
                    });
                }
            } else {
                log.error("获取算法计算参数包列表失败：{}", algorithmPackageListResp.getMsg());
            }*/
        }
    }



    /**
     * 获取参数包分组
     */
    @Operation(summary = "获取参数包分组", description = "获取参数包分组")
    @SatPermission(satellite = true, apiDesc = "获取参数包分组")
    @PostMapping(value = "/paramGroup")
    public CommonResponse<List<PackageGroup>> paramGroup(@RequestBody @Valid QuerySatellitesDTO satelliteDTO) {
        // 使用 Map 便于根据包名去重和聚合
        Map<String, PackageGroup> packageGroupMap = new LinkedHashMap<>();
        authRangeService.lambdaQuery().eq(RAuthRange::getCreateAt, SpaceFusionStpUtil.getLoginId())
                .in(RAuthRange::getSatelliteId,satelliteDTO.getSatelliteIds()).list().stream().collect(Collectors.groupingBy(RAuthRange::getSatelliteId))
                .forEach((satelliteId,authRangeList) -> {
                     // 获取该卫星下的包集合
                    authRangeList.forEach(authRange -> {
                    PackageGroup packageGroup = packageGroupMap.computeIfAbsent(authRange.getAuthName(),
                            k -> new PackageGroup(String.format("AA_%s(订阅)",authRange.getAuthName()),Boolean.FALSE)
                    );
                    packageGroup.getPkgId().put(authRange.getSatelliteId(), authRange.getId());
                    List<Long> idList = RAuthRange.transListId(authRange.getRefIds());
                    packageGroup.getCustomParamMap().put(authRange.getSatelliteId().toString(), idList);
                    idList.stream().map(item-> ServiceUtil.instance.getParamMap().get(item)).toList().forEach(packageGroup::addPackageParam);
                });
        });
        satelliteDTO.getSatelliteIds().forEach(satelliteId -> {
            // 获取该卫星下的包集合
            List<BPackage> pkgList = ServiceUtil.instance.getSatellitePackageMap().get(satelliteId);
            if (CollectionUtil.isNotEmpty(pkgList)) {
                pkgList.forEach(pkg -> {
                    BPackage cachePkg = ServiceUtil.instance.getPackageMap().get(pkg.getId());
                    if (cachePkg == null) {
                        return;
                    }
                    // 以包名为唯一键进行聚合
                    PackageGroup packageGroup = packageGroupMap.computeIfAbsent(cachePkg.showCode(),
                            k -> new PackageGroup(cachePkg.showCode())
                    );
                    packageGroup.getPkgId().put(cachePkg.getSatelliteId(), pkg.getId());
                    // 获取该包下所有参数
                    List<BParam> paramList = ServiceUtil.instance.getPackageParamMap().get(pkg.getId());
                    if (CollectionUtil.isNotEmpty(paramList)) {
                        paramList.forEach(packageGroup::addPackageParam);
                    }
                });
            }
        });
        List<PackageGroup> packageGroups = packageGroupMap.values().stream().sorted(Comparator.comparing(PackageGroup::getPkgCode)).toList();
        for (PackageGroup group : packageGroups) {
            // 先按参数code（pc）排序，再按参数名称（pn）排序
            group.getParamList().sort(Comparator.comparing(PackageParamGroup::getPc)
                    .thenComparing(PackageParamGroup::getPn));
        }
        return CommonResponse.success(packageGroups);
    }


    /**
     * 获取授权范围参数
     */
    @Operation(summary = "获取授权范围参数", description = "获取授权范围参数")
    @SatPermission(satellite = true, apiDesc = "获取授权范围参数")
    @PostMapping(value = "/getAuthRangeParam")
    public CommonResponse<List<VueBigSelectVO>> getAuthRangeParam(@RequestBody @Valid QuerySatelliteDTO satelliteDTO) {
        List<VueBigSelectVO> retList = new ArrayList<>();
        authRangeService.lambdaQuery().select(RAuthRange::getId, RAuthRange::getAuthName, RAuthRange::getRefIds).eq(RAuthRange::getAuthType, AuthTypeEnum.PARAM_SUBSCRIBE)
                .eq(RAuthRange::getSatelliteId, satelliteDTO.getSatelliteId())
                .eq(RAuthRange::getCreateAt, SatStpUtil.getLoginId())
                .list().forEach(authRange -> {
                    VueBigSelectVO vueBigSelectVO = VueBigSelectVO.makeDtl(authRange.getAuthName(), authRange.getId());
                    RAuthRange.transListId(authRange.getRefIds()).forEach(subParam -> {
                        vueBigSelectVO.getC().add(paramService.getParamVo(subParam));
                    });
//                    Collections.sort(vueBigSelectVO.getC(), Comparator.comparing(VueBigSelectVO::getL));
                    retList.add(vueBigSelectVO);
                });
        Collections.sort(retList, Comparator.comparing(VueBigSelectVO::getL));
        return CommonResponse.success(retList);
    }


    /**
     * 获取当前卫星的报警参数
     */
    @Operation(summary = "获取当前卫星的报警参数", description = "获取当前卫星的报警参数")
    @SatPermission(satellite = true, apiDesc = "获取当前卫星的报警参数")
    @PostMapping(value = "/getErrorParam")
    public CommonResponse<List<VueBigSelectVO>> getErrorParam(@RequestBody @Valid QuerySatelliteDTO satelliteDTO) {
        List<VueBigSelectVO> retList = new ArrayList<>();
        Collections.sort(retList, Comparator.comparing(VueBigSelectVO::getL));
        return CommonResponse.success(retList);
    }


    /**
     * 获取卫星参数统计
     */
    @Operation(summary = "获取卫星参数统计", description = "获取卫星参数统计信息")
    @PostMapping("/getParamTotal")
    @SatPermission(satellite = true, apiDesc = "获取卫星参数统计")
    public CommonResponse<ParamTotalVo> getParamTotal(@RequestBody @Valid QuerySatellitesDTO satelliteDTO) {
        List<BSatellite> satelliteList = satelliteService.lambdaQuery()
                .select(BSatellite::getStatus, BSatellite::isError, BSatellite::getConstellationId, BSatellite::getCnName, BSatellite::getLabelName, BSatellite::getLaunchTime, BSatellite::getAvatar, BSatellite::getRetireTime)
                .in(BSatellite::getId, satelliteDTO.getSatelliteIds())
                .isNotNull(BSatellite::getLaunchTime).list();
        Long errorCount = satelliteList.stream().filter(BSatellite::isError).count();
        Long normalCount = satelliteList.size() - errorCount;
        return CommonResponse.success(ParamTotalVo.builder()
                .errorCount(errorCount.intValue())
                .exceptionCount(0)
                .normalCount(normalCount.intValue())
                .warningCount(0).build());
    }


    /**
     * 参数检索
     */
    @Operation(summary = "参数检索", description = "根据条件检索参数")
    @PostMapping("/searchParam")
    @SatPermission(satellite = true, apiDesc = "参数检索")
    public CommonResponse<List<SearchParamVo>> searchParam(@Valid @RequestBody SearchParamDTO searchParamDTO) {
        return CommonResponse.success(paramService.lambdaQuery().eq(BParam::getSatelliteId, searchParamDTO.getSatelliteId())
                .and(item -> item.like(BParam::getParaCode, searchParamDTO.getParamInfo()).or().like(BParam::getParaName, searchParamDTO.getParamInfo()))
                .list().stream().map(item -> {
                    BPackage bPackage = ServiceUtil.instance.getPackageMap().get(item.getPkgId());
                    return new SearchParamVo(bPackage, item);
                }).collect(Collectors.toList()));

    }
//
//
//    /**
//     * 获取周期统计下拉框
//     */
//    @PostMapping("/getCycleTotalSelect")
//    public CommonResponse<List<SelectVO>> getCycleTotalSelect(@RequestParam("satelliteId") Long satelliteId,
//                                                              @RequestParam("startTime") @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
//                                                              @RequestParam("endTime") @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime) {
//        List<SelectVO> retList = new ArrayList<>();
//        ReportCycleTypeEnum[] enums = ReportCycleTypeEnum.values();
//        for (ReportCycleTypeEnum temp : enums) {
//            if (!temp.equals(ReportCycleTypeEnum.ORBIT)) {
//                retList.add(new SelectVO(temp.getDesc(), temp.getType().toString()));
//            }
//        }
//        CommonResponse<Integer> response = satSpaceDynamicsFeignService.getOrbitalPeriod(satelliteId, DateUtil.formatByDefault(startTime), DateUtil.formatByDefault(endTime));
//        log.info("返回数据==》》》{}", JacksonUtil.toJsonString(response));
//        if (response.isStatus()) {
//            retList.add(new SelectVO(String.format(ReportCycleTypeEnum.ORBIT.getDesc(), response.getInfo()), ReportCycleTypeEnum.ORBIT.getType().toString()));
//        }
//        return CommonResponse.success(retList);
//    }
//
//    /**
//     * 查询报表
//     *
//     * @param queryBO
//     * @return
//     */
//    @PostMapping("/queryReportDetail")
//    public CommonResponse<List<List<ReportTotalDetailBO>>> queryReportDetail(@Valid @RequestBody ReportQueryBO queryBO) {
//        String queryMd5 = MD5Utils.toMD5(JacksonUtil.toJsonString(queryBO.toString()));
//        if (redisService.hasKey(queryMd5)) {
//            return CommonResponse.error("请勿重复查询");
//        }
//        redisService.set(queryMd5, "true", 60);
//        try {
//            if (ReportCycleTypeEnum.ORBIT.equals(queryBO.getCycleType())) {
//                /* 确认周期没问题 */
//                CommonResponse<Integer> response = satSpaceDynamicsFeignService.getOrbitalPeriod(queryBO.getSatelliteId(), DateUtil.formatByDefault(queryBO.getStartTime()), DateUtil.formatByDefault(queryBO.getEndTime()));
//                if (!response.isStatus()) {
//                    log.error("{} 未查询到当前轨道数据", queryBO.getSatelliteId());
//                    return CommonResponse.success();
//                }
//                queryBO.setOrbitCycle(response.getInfo() * queryBO.getOrbitCycle());
//            }
//            for (ReportParamQueryBO paramQueryBO : queryBO.getParamList()) {
//                String errorMsg = ValidateUtil.valid(paramQueryBO.getJoinParamList());
//                /* 参数校验 */
//                if (StrUtil.isNotEmpty(errorMsg)) {
//                    return CommonResponse.error(errorMsg);
//                }
//            }
//            try {
//                return CommonResponse.success(paramReportService.calcReport(queryBO));
//            } catch (ParamDataNullException e) {
//                return CommonResponse.error(e.getMessage());
//            }
//        } catch (Exception e) {
//            log.error("查询错误》》", e);
//        } finally {
//            redisService.del(queryMd5);
//        }
//        return CommonResponse.success();
//    }
//
//
//    /**
//     * 获取报表详情
//     *
//     * @param reportId
//     * @return
//     */
//    @PostMapping("/showReportDetail")
//    public CommonResponse<List<List<ReportTotalDetailBO>>> showReportDetail(@RequestParam Long reportId) {
//        BParamReport bParamReport = paramReportService.lambdaQuery().select(BParamReport::getReportContent).eq(BParamReport::getId, reportId).last(SystemGlobalConstant.LAST_ONE).one();
//        if (ObjectUtil.isNull(bParamReport)) {
//            return CommonResponse.error("报表不存在");
//        }
//        return CommonResponse.success(JacksonUtil.parseObject(bParamReport.getReportContent(), new TypeReference<List<List<ReportTotalDetailBO>>>() {
//        }));
//    }
//
//    /**
//     * 获取参数查询详情
//     *
//     * @param conditionId
//     * @param satelliteId
//     * @return
//     */
//    @PostMapping("/showConditionDetail")
//    public CommonResponse<ReportQueryBO> showConditionDetail(@RequestParam Long conditionId, @RequestParam Long satelliteId) {
//        BParamCondition paramCondition = paramConditionService.lambdaQuery()
//                .select(BParamCondition::getConditionContent, BParamCondition::getConditionType, BParamCondition::getSatelliteId).eq(BParamCondition::getId, conditionId)
//                .last(SystemGlobalConstant.LAST_ONE)
//                .one();
//        if (ObjectUtil.isNull(paramCondition)) {
//            return CommonResponse.error("报表不存在");
//        }
//        BSatellite satellite = satelliteService.getSatellite(satelliteId);
//        if (ObjectUtil.isNull(satellite)) {
//            return CommonResponse.error("卫星不存在");
//        }
//        ReportQueryBO queryBO = JacksonUtil.parseObject(paramCondition.getConditionContent(), ReportQueryBO.class);
//        /* 星座转换，需要转换查询 */
//        if (ReportConditionTypeEnum.CONSTELLATION.equals(paramCondition.getConditionType())
//                && !satellite.getId().equals(paramCondition.getSatelliteId())) {
//            Set<Long> paramIdSet = new HashSet<>();
//            queryBO.getParamList().forEach(param -> {
//                paramIdSet.add(param.getParamId());
//                if (CollectionUtil.isNotEmpty(param.getJoinParamList())) {
//                    param.getJoinParamList().forEach(joinParam -> {
//                        paramIdSet.add(joinParam.getParamId());
//                    });
//                }
//            });
//            if (CollectionUtil.isNotEmpty(paramIdSet)) {
//                List<BParam> srcParamList = paramService.lambdaQuery()
//                        .select(BParam::getId, BParam::getParaCode)
//                        .in(BParam::getId, paramIdSet)
//                        .list();
//
//                List<BParam> tarParamList = paramService.lambdaQuery()
//                        .select(BParam::getId, BParam::getParaCode)
//                        .eq(BParam::getSatelliteId, satellite.getId())
//                        .in(BParam::getParaCode, srcParamList.stream().map(BParam::getParaCode)
//                                .collect(Collectors.toSet()))
//                        .list();
//                if (srcParamList.size() != tarParamList.size()) {
//                    return CommonResponse.error("当前星座存在参数代号不一致的情况，请检查参数！！！");
//                }
//                Map<String, Long> tarParamMap = new HashMap<>(tarParamList.stream().collect(Collectors.toMap(BParam::getParaCode, BParam::getId)));
//                Map<Long, Long> transParamMap = new HashMap<>(srcParamList.stream().collect(Collectors.toMap(BParam::getId, e -> tarParamMap.get(e.getParaCode()))));
//
//                /*   ID 映射 */
//                queryBO.getParamList().forEach(param -> {
//                    param.setParamId(transParamMap.get(param.getParamId()));
//                    if (CollectionUtil.isNotEmpty(param.getJoinParamList())) {
//                        param.getJoinParamList().forEach(joinParam -> {
//                            joinParam.setParamId(transParamMap.get(joinParam.getParamId()));
//                        });
//                    }
//                });
//            }
//        }
//        return CommonResponse.success(queryBO);
//    }
//
//    /**
//     * 校验内容查询条件是否切换
//     */
//    @PostMapping("/checkUpdateReport")
//    public CommonResponse<Boolean> checkSaveReport(@Valid @RequestBody ValidReportTotalBO totalBO) {
//        String queryJson = JacksonUtil.toJsonString(totalBO.getQueryInfo().toString()), jsonMd5 = MD5Utils.toMD5(queryJson);
//        /* 避免参数修改 */
//        BParamReport paramReport = paramReportService.lambdaQuery().eq(BParamReport::getId, totalBO.getId()).last(SystemGlobalConstant.LAST_ONE).one();
//        if (ObjectUtil.isNotNull(paramReport)) {
//            boolean haveReport = paramReport.getReportMd5().equals(jsonMd5);
//            return CommonResponse.success(haveReport);
//        }
//        return CommonResponse.success(false);
//    }
//
//    /**
//     * 更新报表内容
//     */
//    @PostMapping("/updateReport")
//    public CommonResponse<?> updateReport(@Valid @RequestBody SaveReportTotalBO totalBO) {
//        SUser loginUser = SatStpUtil.getUserInfo(StpUtil.getLoginIdAsLong());
//        /* 二次权限判断 */
//        List<BParamReport> reportList = paramReportService.getParamReportList(totalBO.getId(), loginUser);
//        if (ObjectUtil.isNull(totalBO.getId())) {
//            return CommonResponse.error("报表ID不存在");
//        }
//        LocalDateTime now = LocalDateTime.now();
//        /* 避免参数修改 */
//        BParamReport paramReport = reportList.get(0);
//        if (!paramReport.getCreateUserId().equals(loginUser.getId())) {
//            return CommonResponse.error("非创建人，不能修改报表！！！");
//        }
//        String totalJson = JacksonUtil.toJsonString(totalBO.getTotalDetailList());
//        paramReport.setReportContent(totalJson);
//        paramReport.setUpdateTime(now);
//        paramReport.setUpdateUserId(loginUser.getId());
//        paramReportService.updateById(paramReport);
//        return CommonResponse.success();
//    }
//
//    /**
//     * 保存或更新
//     *
//     * @param totalBO
//     * @return
//     */
//    @PostMapping("/saveOrUpdateReport")
//    public CommonResponse<?> saveOrUpdateReport(@Valid @RequestBody ReportTotalBO totalBO) {
//        String queryJson = JacksonUtil.toJsonString(totalBO.getQueryInfo()), jsonMd5 = MD5Utils.toMD5(queryJson),
//                jsonMd5Key = String.format(RedisGlobalConstant.STRING_SMC_BASIC_PARAM_REPORT, jsonMd5);
//        SUser loginUser = SatStpUtil.getUserInfo(StpUtil.getLoginIdAsLong());
//        List<RParamReportPermission> reportPermissionList = new ArrayList<>();
//        LocalDateTime now = LocalDateTime.now();
//        /* 避免参数修改 */
//        BParamReport paramReport = null;
//        if (ObjectUtil.isNotNull(totalBO.getId())) {
//            /* 二次权限判断 */
//            List<BParamReport> reportList = paramReportService.getParamReportList(totalBO.getId(), loginUser);
//            if (CollectionUtil.isEmpty(reportList)) {
//                return CommonResponse.error("无权限修改");
//            }
//            paramReport = reportList.get(0);
//        } else {
//            if (CollectionUtil.isEmpty(totalBO.getTotalDetailList())) {
//                return CommonResponse.error("统计数据必填");
//            }
//            paramReport = new BParamReport();
//            paramReport.setId(IdUtil.getSnowflakeNextId());
//            paramReport.setCreateTime(now);
//            paramReport.setCreateUserId(loginUser.getId());
//            String totalJson = JacksonUtil.toJsonString(totalBO.getTotalDetailList());
//            paramReport.setReportContent(totalJson);
//            redisService.set(jsonMd5Key, totalJson);
//        }
//        BeanUtil.copyProperties(totalBO, paramReport, "id");
//        paramReport.setReportMd5(jsonMd5);
//        paramReport.setReportCondition(queryJson);
//        Long reportId = paramReport.getId();
//        paramReport.setPermissionInfo(StrUtil.EMPTY);
//        if (!ReportPermissionTypeEnum.PUBLIC.equals(totalBO.getPermissionType())) {
//            if (StrUtil.isNotEmpty(totalBO.getPermissionInfo())) {
//                Arrays.stream(totalBO.getPermissionInfo().split(",")).forEach(item -> {
//                    reportPermissionList.add(new RParamReportPermission(reportId, Long.valueOf(item)));
//                });
//                paramReport.setPermissionInfo(totalBO.getPermissionInfo());
//            }
//            /* 默认添加自己 */
//            reportPermissionList.add(new RParamReportPermission(reportId, Long.valueOf(loginUser.getId())));
//        }
//
//        paramReport.setUpdateTime(now);
//        paramReport.setUpdateUserId(loginUser.getId());
//        paramReportService.saveOrUpdate(paramReport);
//        paramReportPermissionService.lambdaUpdate().eq(RParamReportPermission::getParamReportId, reportId).remove();
//        if (CollectionUtil.isNotEmpty(reportPermissionList)) {
//            paramReportPermissionService.saveBatch(reportPermissionList);
//        }
//        return CommonResponse.success(paramReport.getId());
//    }
//
//
//    /**
//     * 保存或更新查询条件
//     *
//     * @param totalBO
//     * @return
//     */
//    @PostMapping("/saveOrUpdateCondition")
//    public CommonResponse<?> saveOrUpdatCondition(@Valid @RequestBody ReportConditionBO totalBO) {
//        totalBO.getQueryInfo().setSatelliteId(totalBO.getSatelliteId());
//        String queryJson = JacksonUtil.toJsonString(totalBO.getQueryInfo());
//        SUser loginUser = SatStpUtil.getUserInfo(StpUtil.getLoginIdAsLong());
//        List<RParamConditionPermission> permissionList = new ArrayList<>();
//        LocalDateTime now = LocalDateTime.now();
//        /* 避免参数修改 */
//        BParamCondition paramCondition = null;
//        if (ObjectUtil.isNotNull(totalBO.getId())) {
//            /* 二次权限判断 */
//            List<BParamCondition> reportList = paramConditionService.getParamConditionList(totalBO.getId(), loginUser);
//            if (CollectionUtil.isEmpty(reportList)) {
//                return CommonResponse.error("无权限修改");
//            }
//            paramCondition = reportList.get(0);
//        } else {
//            paramCondition = new BParamCondition();
//            paramCondition.setId(IdUtil.getSnowflakeNextId());
//            paramCondition.setCreateTime(now);
//            paramCondition.setCreateUserId(loginUser.getId());
//        }
//        BeanUtil.copyProperties(totalBO, paramCondition, "id");
//        Long paramConditionId = paramCondition.getId();
//        paramCondition.setPermissionInfo(StrUtil.EMPTY);
//        if (!ReportPermissionTypeEnum.PUBLIC.equals(totalBO.getPermissionType())) {
//            if (StrUtil.isNotEmpty(totalBO.getPermissionInfo())) {
//                Arrays.stream(totalBO.getPermissionInfo().split(",")).forEach(item -> {
//                    permissionList.add(new RParamConditionPermission(paramConditionId, Long.valueOf(item)));
//                });
//                paramCondition.setPermissionInfo(totalBO.getPermissionInfo());
//            }
//            /* 默认添加自己 */
//            permissionList.add(new RParamConditionPermission(paramConditionId, Long.valueOf(loginUser.getId())));
//        }
//        paramCondition.setConditionContent(queryJson);
//        paramCondition.setUpdateTime(now);
//        paramCondition.setUpdateUserId(loginUser.getId());
//        paramConditionService.saveOrUpdate(paramCondition);
//        paramConditionPermissionService.lambdaUpdate().eq(RParamConditionPermission::getParamConditionId, paramConditionId).remove();
//        if (CollectionUtil.isNotEmpty(permissionList)) {
//            paramConditionPermissionService.saveBatch(permissionList);
//        }
//        return CommonResponse.success();
//    }
//
//    @GetMapping("/getConditionList")
//    public CommonResponse<List<BParamCondition>> getConditionList(@RequestParam Long satelliteId) {
//        SUser loginUser = SatStpUtil.getUserInfo(StpUtil.getLoginIdAsLong());
//        return CommonResponse.success(paramConditionService.getParamConditionList(null, satelliteId, loginUser));
//    }
//
//    @GetMapping("/getReportList")
//    public CommonResponse<List<BParamReport>> getReportList(@RequestParam Long satelliteId) {
//        SUser loginUser = SatStpUtil.getUserInfo(StpUtil.getLoginIdAsLong());
//        return CommonResponse.success(paramReportService.getParamReportList(null, satelliteId, loginUser));
//    }
//
//    /**
//     * 移除参数查询条件
//     *
//     * @param conditionId
//     * @return
//     */
//    @PostMapping("/removeParamCondition")
//    public CommonResponse<?> removeParamCondition(@RequestParam Long conditionId) {
//        paramConditionService.removeById(conditionId);
//        paramConditionPermissionService.lambdaUpdate().eq(RParamConditionPermission::getParamConditionId, conditionId).remove();
//        return CommonResponse.success();
//    }
//
//    /**
//     * 移除报表
//     *
//     * @param reportId
//     * @return
//     */
//    @PostMapping("/removeParamReport")
//    public CommonResponse<?> removeParamReport(@RequestParam Long reportId) {
//        paramReportService.removeById(reportId);
//        paramReportPermissionService.lambdaUpdate().eq(RParamReportPermission::getParamReportId, reportId).remove();
//        return CommonResponse.success();
//    }
//
//
//
//    /* 参数下拉列表 */
//    @PostMapping("/getSelectList")//#AIT(getParamsList)
//    public CommonResponse<List<SelectVO>> getSelectList(@Valid @RequestBody QuerySatelliteDTO query) {
//        /**
//         * 考虑到后面权限结构重设计，这里先不做判断
//         */
//        Map<Long, List<BParam>> groupMap = paramService.lambdaQuery().select(BParam::getId, BParam::getParaName, BParam::getParaCode, BParam::getPkgId).eq(BParam::getSatelliteId, query.getSatelliteId()).isNotNull(BParam::getPkgId).list().stream().collect(Collectors.groupingBy(BParam::getPkgId));
//        if (CollectionUtil.isEmpty(groupMap)) {
//            return CommonResponse.success();
//        }
//        List<SelectVO> selectVOS = new ArrayList<>();
//        packageService.lambdaQuery().select(BPackage::getId, BPackage::getPkgCode, BPackage::getPkgDesc).eq(BPackage::getSatelliteId, query.getSatelliteId()).orderByAsc(BPackage::getPkgCode).list().forEach(groupItem -> {
//            SelectVO colSelect = new SelectVO(groupItem.showCode());
//            selectVOS.add(colSelect);
//            groupMap.getOrDefault(groupItem.getId(), new ArrayList<>()).stream().sorted(Comparator.comparing(BParam::getParaCode)).forEach(insItem -> {
//                colSelect.getChildren().add(new SelectVO(insItem.getParaCode() + "_" + insItem.getParaName(), insItem.getId()));
//            });
//
//        });
//        return CommonResponse.success(selectVOS);
//    }

    /**
     * 刷新参数缓存
     */
    @Operation(summary = "刷新参数缓存", description = "根据卫星标识刷新参数缓存")
    @PostMapping("/refreshParamCache")
    @SatPermission(apiDesc = "刷新参数缓存",type = ApiTypeEnum.PUBLIC_API)
    public CommonResponse<?> refreshParamCache(@RequestParam("data") String aesData) {
        String data = Sm4Util.decrypt(aesData);
        if (StrUtil.isEmpty(data)) {
            return CommonResponse.error("数据错误");
        }
        BSatellite satellite = satelliteService.lambdaQuery().select(BSatellite::getId).eq(BSatellite::getCnName, data).one();
        if (ObjectUtil.isNull(satellite)) {
            return CommonResponse.error("卫星标识不存在");
        }
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            log.info("参数同步#{}", data);
            ServiceUtil.instance.initSatelliteParamCache(satellite.getId());
        });
        return CommonResponse.success();
    }

}