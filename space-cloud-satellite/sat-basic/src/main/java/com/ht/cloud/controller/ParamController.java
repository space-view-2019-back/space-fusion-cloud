package com.ht.cloud.controller;

import cn.hutool.core.util.ObjectUtil;
import com.dtflys.forest.config.ForestConfiguration;
import com.dtflys.forest.springboot.properties.ForestConfigurationProperties;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.forest.ait.client.AitApiClient;
import com.ht.cloud.forest.ait.model.request.TelemetryParamQueryRequest;
import com.ht.cloud.forest.ait.model.response.AuthSatelliteParamResponse;
import com.ht.cloud.forest.ait.model.response.ParamQueryResponse;
import com.ht.cloud.model.bo.LoginUserAuthSatellite;
import com.ht.cloud.model.dto.QueryAnySatelliteDTO;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.SearchParamDTO;
import com.ht.cloud.model.dto.ait.QueryAitRecord;
import com.ht.cloud.model.dto.auth.QueryAuthParamDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.AuthTypeEnum;
import com.ht.cloud.model.vo.ParamTotalVo;
import com.ht.cloud.model.vo.param.SearchParamVo;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.SatSpaceDynamicsFeignService;
import com.ht.cloud.thread.SyncAitBasicDataThread;
import com.ht.cloud.utils.*;
import com.sf.core.annotation.SatPermission;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.permission.PermissionHandleDto;
import com.sf.core.model.bo.permission.UserPermissionBO;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.vo.VueBigSelectVO;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.Sm4Util;
import com.sf.core.utils.StrUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;


/**
 * 参数接口
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "参数权限")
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
    private AitApiClient aitApiClient;



    /**
     * 获取用户参数分配信息。
     * <p>
     * 根据用户权限，检索并返回当前用户在指定卫星下的参数分配信息。
     * 如果用户是普通用户，从缓存中获取参数权限并将权限信息添加至权限处理对象；
     * 否则，将获取所有卫星参数权限。
     * </p>
     *
     * @param satelliteDTO 包含卫星ID的查询参数对象
     * @return 包含参数分配信息的响应对象，包含一个 VueBigSelectVO 对象的列表
     */
    @SatPermission(apiDesc = "获取用户参数分配信息")
    @PostMapping(value = "/getParamAssignInfo")
    public CommonResponse<List<VueBigSelectVO>> getParamAssignInfo(@RequestBody @Valid QueryAuthParamDTO satelliteDTO) {
        PermissionHandleDto permissionHandleDto = new PermissionHandleDto();
//        if (SatStpUtil.isCommonUser()) {
//            String redisKey = RedisGlobalConstant.HASH_SMC_BASIC_USER_PARAM + SatStpUtil.getLoginId();
//            Object cacheObj = redisService.hGet(redisKey, satelliteDTO.getSatelliteId().toString());
//            if (ObjectUtil.isNotNull(cacheObj)) {
//                List<UserPermissionBO> userPermissionBOList = JacksonUtil.jsonToList((String) cacheObj, UserPermissionBO.class);
//                userPermissionBOList.forEach(teamPermission -> {
//                    switch (teamPermission.getType()) {
        // case PARAM -> {
        //     teamPermissionService.appendParamPermission(permissionHandleDto, teamPermission.getReferenceId());
        // }
        // case PACKAGE -> {
        //
        //
        //     teamPermissionService.appendPackagePermission(permissionHandleDto, teamPermission.getReferenceId());
        // }
        // case ALL_PARAM -> {
        //     teamPermissionService.appendSatelliteParamPermission(permissionHandleDto, teamPermission.getReferenceId());
        // }
//                    }
//                });
//            }
//        } else {
        paramService.appendSatelliteParamPermission(permissionHandleDto, satelliteDTO.getSatelliteId());
//        }
        List<VueBigSelectVO> retVo = permissionHandleDto.getVueBigSelectVOList();
        if (satelliteDTO.isOnlyPackage()) {
            retVo.forEach(item -> item.setC(null));
        }
        return CommonResponse.success(retVo);
    }

    /**
     * 获取授权范围参数。
     * <p>
     * 根据提供的卫星ID，查询并返回与该卫星相关的授权参数订阅信息。
     * 对于每个授权范围项，生成包含详细信息的 `VueBigSelectVO` 对象，包含其名称及子参数信息。
     * 子参数信息按名称排序，最后返回的授权列表也按名称排序。
     * </p>
     *
     * @param satelliteDTO 包含卫星ID的查询参数对象
     * @return 包含授权范围参数信息的响应对象列表
     */
    @SatPermission(apiDesc = "获取授权范围参数")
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
                    Collections.sort(vueBigSelectVO.getC(), Comparator.comparing(VueBigSelectVO::getL));
                    retList.add(vueBigSelectVO);
                });
        Collections.sort(retList, Comparator.comparing(VueBigSelectVO::getL));
        return CommonResponse.success(retList);
    }


    /**
     * 获取当前卫星的报警参数。
     * <p>
     * 根据提供的卫星ID，查询并返回与该卫星相关的报警参数信息。
     * 返回的结果列表按照参数名称进行排序。
     * </p>
     *
     * @param satelliteDTO 包含卫星ID的查询参数对象
     * @return 包含报警参数信息的响应对象列表（当前为空列表）
     */
    @SatPermission(apiDesc = "获取当前卫星的报警参数")
    @PostMapping(value = "/getErrorParam")
    public CommonResponse<List<VueBigSelectVO>> getErrorParam(@RequestBody @Valid QuerySatelliteDTO satelliteDTO) {
        List<VueBigSelectVO> retList = new ArrayList<>();
        Collections.sort(retList, Comparator.comparing(VueBigSelectVO::getL));
        return CommonResponse.success(retList);
    }


    @SatPermission(apiDesc = "查询AIT的历史遥测", type = ApiTypeEnum.SYSTEM_API)
    @PostMapping(value = "/aitRecord")
    public CommonResponse<List<BParamData>> aitRecord(@RequestBody @Valid QueryAitRecord queryAitRecord) {
        BSatellite aitSatellite = ServiceUtil.instance.getSatelliteMap().get(queryAitRecord.getSatelliteId());
        List<BParamData> resultList = new ArrayList<>();
        if (ObjectUtil.isNull(aitSatellite)) {
            return CommonResponse.success(resultList);
        }
        ServiceUtil.instance.initAitToken();
        Long satelliteId = Long.parseLong(aitSatellite.getCatalogNumber());
        TelemetryParamQueryRequest paramQueryRequest = new TelemetryParamQueryRequest(queryAitRecord.getStartTime(),queryAitRecord.getEndTime());
        paramQueryRequest.setParamList(
                queryAitRecord.getParamIds().stream().map(item -> {
                   BParam param = ServiceUtil.instance.getParamMap().get(item);
                   return AuthSatelliteParamResponse.queryEty(satelliteId,param.getParaCode());
                }).collect(Collectors.toList())
        );
        try {
            ParamQueryResponse paramQueryResponse = aitApiClient.getSatelliteParamDataList(paramQueryRequest);
            while (paramQueryResponse.getTotalRecords() > 0) {
                paramQueryResponse.getData().forEach((timeKey, timeValue) -> {
                    resultList.addAll(timeValue.getParamList().stream().map(ParamQueryResponse.ParamItem::transData).toList());
                });
                paramQueryRequest.addOffset();
                paramQueryResponse = aitApiClient.getSatelliteParamDataList(paramQueryRequest);
            }
        } catch (Exception e) {
            log.error("AIT getSatelliteParamDataList 接口调用失败", e);
        }
        return CommonResponse.success(resultList);
    }


    /**
     * 获取卫星参数统计。
     * <p>
     * 该方法根据卫星ID查询相关卫星信息，计算卫星的状态统计信息，具体包括：正常卫星数量、错误卫星数量、预警卫星数量、异常卫星数量。
     * </p>
     *
     * @param satelliteDTO 卫星ID，如果为空则查询所有卫星
     * @return 返回包含卫星状态统计信息的响应对象
     */

    @PostMapping("/getParamTotal")
    public CommonResponse<ParamTotalVo> getParamTotal(@RequestBody @Valid QueryAnySatelliteDTO satelliteDTO) {
        LoginUserAuthSatellite authSatellite = SatStpUtil.authedSatelliteIds(satelliteDTO);
        List<BSatellite> satelliteList = satelliteService.lambdaQuery()
                .select(BSatellite::getStatus, BSatellite::isError, BSatellite::getConstellationId, BSatellite::getCnName, BSatellite::getLabelName, BSatellite::getLaunchTime, BSatellite::getAvatar, BSatellite::getRetireTime)
                .in(authSatellite.isCommonUser(), BSatellite::getId, authSatellite.getSatelliteIds())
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
     * 参数检索。
     * <p>
     * 根据卫星ID和参数信息，查询并返回符合条件的参数列表。系统根据提供的条件（卫星ID和参数代码或名称）检索相关参数，并返回参数信息以及对应包的相关数据。
     * </p>
     *
     * @param searchParamDTO 包含检索条件的对象，包含卫星ID和参数信息
     * @return 返回包含检索到的参数列表的响应对象
     */
    @PostMapping("/searchParam")
    public CommonResponse<List<SearchParamVo>> refreshParamCache(@Valid @RequestBody SearchParamDTO searchParamDTO) {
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
//    @SaCheckPermission(value = "healthMonitor:display")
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
//    @SaCheckPermission(value = "healthMonitor:display")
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
//    @SaCheckPermission(value = "healthMonitor:display")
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
//    @SaCheckPermission(value = "healthMonitor:display")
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
//    @SaCheckPermission(value = "healthMonitor:display")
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
//    @SaCheckPermission(value = "healthMonitor:display")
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
//    @SaCheckPermission(value = "healthMonitor:display")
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
//    @SaCheckPermission(value = "healthMonitor:display")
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
//    @SaCheckPermission(value = "healthMonitor:display")
//    public CommonResponse<List<BParamCondition>> getConditionList(@RequestParam Long satelliteId) {
//        SUser loginUser = SatStpUtil.getUserInfo(StpUtil.getLoginIdAsLong());
//        return CommonResponse.success(paramConditionService.getParamConditionList(null, satelliteId, loginUser));
//    }
//
//    @GetMapping("/getReportList")
//    @SaCheckPermission(value = "healthMonitor:display")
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
//    @SaCheckPermission(value = "healthMonitor:display")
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
//    @SaCheckPermission(value = "healthMonitor:display")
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

    @RequestMapping("/refreshParamCache")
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

    @RequestMapping("/syncAitParam")
    public CommonResponse<?> syncAitParam() {
        VirtualThreadExecutorSingleton.getInstance().execute(new SyncAitBasicDataThread());
        return CommonResponse.success();
    }

}