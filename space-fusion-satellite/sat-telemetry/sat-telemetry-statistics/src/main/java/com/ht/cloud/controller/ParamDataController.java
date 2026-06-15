package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.date.TimeInterval;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.liaochong.myexcel.core.DefaultStreamExcelBuilder;
import com.github.liaochong.myexcel.core.FreezePane;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.bo.formation.OrbitalFormationParamCfg;
import com.ht.cloud.model.bo.sbt.SbtDcsAssignPermission;
import com.ht.cloud.model.bo.sbt.SbtDcsAssignPermissionDetail;
import com.ht.cloud.model.dto.InstructionJoinParamDTO;
import com.ht.cloud.model.dto.ParamDataQueryConditionDTO;
import com.ht.cloud.model.dto.QueryParamDataDTO;
import com.ht.cloud.model.dto.QuerySbtParamDataDTO;
import com.ht.cloud.model.dto.algorithmCalc.AlgorithmCalcDTO;
import com.ht.cloud.model.dto.algorithmCalc.FindAlgorithmListDTO;
import com.ht.cloud.model.dto.algorithmCalc.OrbitEvolutionAnalysisDTO;
import com.ht.cloud.model.dto.algorithmCalc.TleBatchQueryAlgorithmCalcDTO;
import com.ht.cloud.model.dto.formation.OrbitalFormationParamDTO;
import com.ht.cloud.model.dto.formation.QuerySatelliteGnssData;
import com.ht.cloud.model.dto.formation.SatelliteGnssData;
import com.ht.cloud.model.dto.report.GenerateParamReportDTO;
import com.ht.cloud.model.dto.telemetry.ParamJoinParamDTO;
import com.ht.cloud.model.dto.telemetry.QueryPackageParamDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.DelayFlagEnum;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmCalcTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.TriggerTimingTypeEnum;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import com.ht.cloud.model.vo.param.*;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.InstructionFeignService;
import com.ht.cloud.startup.ParamReportPusher;
import com.ht.cloud.telemetry.pkg.RegularTelemetryPackage;
import com.ht.cloud.thread.AlnesImageGenerateThread;
import com.ht.cloud.thread.algCalc.ArgCalcBase;
import com.ht.cloud.utils.AttachmentExportUtil;
import com.sf.api.feign.SatSpaceDynamicsFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.HexUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Workbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 遥测参数接口
 */
@Tag(name = "paramDataController", description = "遥测参数相关的接口，包括参数数据查询、导出、分析等功能")
@SatPermission(apiDesc = "遥测参数接口", satellite = true)
@Slf4j
@RestController
@RequestMapping("/paramData")
public class ParamDataController {

    @Autowired
    private InstructionFeignService instructionFeignService;

    @Autowired
    private IBParamDataService paramDataService;

    @Autowired
    private IBParamService paramService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBPackageService packageService;

    @Autowired
    private ISTelemetryPlanInstructionLogService telemetryPlanInstructionLogService;

    @Autowired
    private IBAlgorithmCalcRecordService algorithmCalcRecordService;


    @Autowired
    private IRAlgorithmSatelliteService algorithmSatelliteService;

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    @Autowired
    private IBParamReportService paramReportService;

    @Autowired
    private SatSpaceDynamicsFeignService satSpaceDynamicsFeignService;

    /**
     * 历史遥测参数数据(按照星时分组)
     *
     * @param queryCondition 查询条件
     */
    @Operation(summary = "历史遥测参数数据(按照星时分组)", description = "查询历史遥测参数数据，按照星时分组")
    @SatPermission(apiDesc = "历史遥测参数数据(按照星时分组)", satellite = true)
    @PostMapping("/query")
    public CommonResponse<?> query(@RequestBody ParamDataQueryConditionDTO queryCondition) {
        log.info("历史遥测参数数据: {}", JacksonUtil.toJsonString(queryCondition));
        /* 参数校验 */
        Long[] paramIds = queryCondition.getParamIds();
        LocalDateTime[] searchTimeRange = queryCondition.getSearchTimeRange();
        if (ArrayUtil.isEmpty(paramIds)) {
            return CommonResponse.validateError("传入参数id数组paramIds为空！");
        }
        if (ArrayUtil.isEmpty(searchTimeRange)) {
            return CommonResponse.validateError("传入查询时间范围searchTimeRange为空！");
        }

        /* 历史数据查询 */
        List<BParamData> paramDatas = this.paramDataService.queryFromPackage(paramIds,
                queryCondition.getTimeType(), queryCondition.getParamTypes(),
                true, searchTimeRange[0], searchTimeRange[1]);

        /* 指令根据星时分组 */
        Map<String, Object> result = new LinkedHashMap<>();
        paramDatas.stream()
                .collect(Collectors.groupingBy(item -> DateUtil.formatByDefault(item.getSatelliteTime())))
                .entrySet()
                .stream()
                .sorted(Map.Entry.comparingByKey())
                .forEachOrdered(e -> result.put(e.getKey(), e.getValue()));
        return CommonResponse.success(result);
    }

    /**
     * 获得历史遥测遥测参数数据(为Table显示特殊优化，遥测参数查询页面专用)
     *
     * @param queryCondition 查询条件
     */
    @Operation(summary = "获得历史遥测参数数据(为Table显示特殊优化)", description = "获得历史遥测参数数据，为Table显示特殊优化，遥测参数查询页面专用")
    @SatPermission(apiDesc = "获得历史遥测遥测参数数据(为Table显示特殊优化，遥测参数查询页面专用)", satellite = true)
    @PostMapping("/queryForTable")
    public CommonResponse<List<Map<String, Object>>> queryForTable(@RequestBody ParamDataQueryConditionDTO queryCondition) {
        log.info("获得历史遥测遥测参数[表单]: {}", JacksonUtil.toJsonString(queryCondition));
        /* 参数校验 */
        Long[] paramIds = queryCondition.getParamIds();
        List<Long> algorithmParamIds = queryCondition.getAlgorithmParamIds();
        LocalDateTime[] searchTimeRange = queryCondition.getSearchTimeRange();
        if (ArrayUtil.isEmpty(paramIds) && CollectionUtil.isEmpty(algorithmParamIds)) {
            return CommonResponse.validateError("paramIds 与 algorithmParamIds 不能同时为空！");
        }
        if (ArrayUtil.isEmpty(searchTimeRange)) {
            return CommonResponse.validateError("传入查询时间范围searchTimeRange为空！");
        }
        TelemetryTypeEnum[] paramTypes = queryCondition.getParamTypes();
        TimeTypeEnum timeType = queryCondition.getTimeType();
        boolean showInstructionInfo = queryCondition.isShowInstructionInfo();
        boolean accurateSatelliteTime = queryCondition.isAccurateSatelliteTime();
        boolean isSatelliteTime = timeType.equals(TimeTypeEnum.SATELLITE_TIME);
        boolean showErrorSatelliteTimeData = queryCondition.isShowErrorSatelliteTimeData();
        final String timeLabel = isSatelliteTime ? "satelliteTime" : "insertTime";
        boolean showParamValue = queryCondition.isShowParamValue();

        List<Map<String, Object>> result = new ArrayList<>();

        /* 遥测参数查询（paramIds 不为空时才查） */
        if (ArrayUtil.isNotEmpty(paramIds)) {
            List<BParamData> paramDatas = paramDataService.queryFromPackage(
                    paramIds, timeType, paramTypes, showErrorSatelliteTimeData,
                    searchTimeRange[0], searchTimeRange[1]);

            /* 查询指令发送日志 */
            if (showInstructionInfo && CollectionUtil.isNotEmpty(paramDatas)) {
                Long satelliteId = queryCondition.getSatelliteId();
                LocalDateTime insLogStartTime = DateUtil.toLocalDateTime(paramDatas.getFirst().getSatelliteTime()).minusMinutes(10);
                LocalDateTime insLogEndTime = DateUtil.toLocalDateTime(paramDatas.getLast().getSatelliteTime()).plusMinutes(10);
                List<STelemetryPlanInstructionLog> instructionLogs = instructionFeignService.queryInstructionLogs(satelliteId, insLogStartTime, insLogEndTime).getInfo();
                if (CollectionUtil.isNotEmpty(instructionLogs)) {
                    Function<STelemetryPlanInstructionLog, String> insLogGroupingFun;
                    if (isSatelliteTime) {
                        insLogGroupingFun = accurateSatelliteTime ?
                                e -> DateUtil.formatAccurately(e.getSatelliteTime())
                                : e -> DateUtil.formatByDefault(e.getSatelliteTime());
                    } else {
                        insLogGroupingFun = e -> DateUtil.formatAccurately(e.getInsertTime());
                    }
                    Map<String, List<STelemetryPlanInstructionLog>> timeInsLogsMap = instructionLogs
                            .stream()
                            .collect(Collectors.groupingBy(
                                    insLogGroupingFun,
                                    TreeMap::new,
                                    Collectors.collectingAndThen(
                                            Collectors.toList(),
                                            list -> {
                                                list.sort(Comparator.comparing(STelemetryPlanInstructionLog::getInsertTime));
                                                return list;
                                            }
                                    )
                            ));
                    for (Map.Entry<String, List<STelemetryPlanInstructionLog>> entry : timeInsLogsMap.entrySet()) {
                        List<STelemetryPlanInstructionLog> insLogList = entry.getValue();
                        BParamData bParamData = new BParamData();
                        StringBuilder paramValueDetail = new StringBuilder();
                        for (STelemetryPlanInstructionLog insLog : insLogList) {
                            RTelemetryPlanInstruction planInstruction = insLog.getPlanInstruction();
                            bParamData.setParamId(-1L);
                            bParamData.setRawValue(insLog.getInstructionId().toString());
                            bParamData.setDelayFlag(false);
                            bParamData.setSatelliteTime(DateUtil.toTimestamp(insLog.getSatelliteTime()));
                            bParamData.setInsertTime(DateUtil.toTimestamp(insLog.getInsertTime()));
                            if (ObjectUtil.isNull(planInstruction)) {
                                continue;
                            }
                            paramValueDetail.append(planInstruction.getDescription()).append(",").append(insLog.getNewDesc()).append("<br/>");
                        }
                        bParamData.setParamValueDetail(paramValueDetail.toString());
                        paramDatas.add(bParamData);
                    }
                }
            }

            /* 根据不同类型时间分组、排序 */
            Map<String, List<BParamData>> timeBParamDataListMap;
            if (isSatelliteTime) {
                timeBParamDataListMap = paramDatas
                        .parallelStream()
                        .collect(Collectors.groupingBy(
                                accurateSatelliteTime ? e -> DateUtil.formatAccurately(e.getSatelliteTime()) : e -> DateUtil.formatByDefault(e.getSatelliteTime()),
                                TreeMap::new, Collectors.toList()));
            } else {
                Map<Long, Map<Timestamp, AtomicInteger>> paramIdInsertTimeCounterMap = new HashMap<>();
                paramDatas.stream()
                        .sorted(Comparator.comparing(BParamData::getSatelliteTime))
                        .forEach(e -> {
                            Timestamp insertTime = e.getInsertTime();
                            Map<Timestamp, AtomicInteger> insertTimeCounter = paramIdInsertTimeCounterMap.computeIfAbsent(e.getParamId(), k -> new HashMap<>());
                            AtomicInteger counter = insertTimeCounter.computeIfAbsent(insertTime, k -> new AtomicInteger(0));
                            int increment = counter.getAndIncrement();
                            if (increment > 0) {
                                e.setInsertTime(DateUtil.plusMilliseconds(insertTime, increment));
                            }
                        });
                timeBParamDataListMap = paramDatas
                        .parallelStream()
                        .collect(Collectors.groupingBy(e -> DateUtil.formatAccurately(e.getInsertTime()),
                                TreeMap::new, Collectors.toList()));
            }

            /* 处理为前端Table显示专用格式
             *   [{
             *      satelliteTime/insertTime:'2021-06-03 00:00:00',
             *      paramId1:BParamData1,
             *      paramId2:BParamData2,
             *      ...
             *  }]
             *  */
            final int INITIAL_CAPACITY = (paramIds.length + 2);
            result.addAll(timeBParamDataListMap
                    .entrySet()
                    .parallelStream()
                    .map(e -> {
                        Map<String, Object> tempMap = new HashMap<>(INITIAL_CAPACITY, 1);
                        tempMap.put(timeLabel, e.getKey());
                        e.getValue().forEach(paraData -> {
                            Long paramId = paraData.getParamId();
                            if (!showParamValue) {
                                /* 兼容exportToExcel接口调用情况 */
                                paraData.setParamValue(null);
                            }
                            paraData.setSatelliteId(null);
                            paraData.setDelayFlag(null);
                            paraData.setParamId(null);
                            paraData.setPackageId(null);
                            paraData.setParaCode(null);
                            if (isSatelliteTime) {
                                paraData.setSatelliteTime(null);
                            } else {
                                paraData.setInsertTime(null);
                            }
                            tempMap.put(paramId.toString(), paraData);
                        });
                        return tempMap;
                    })
                    .collect(Collectors.toList()));
        }

        /* 查询算法计算数据并追加到结果末尾，createTime 同时作为星上时间和入库时间（algorithmParamIds 不为空时才查） */
        if (CollectionUtil.isNotEmpty(algorithmParamIds)) {

            FindAlgorithmListDTO findAlgorithmListDTO = new FindAlgorithmListDTO();
            findAlgorithmListDTO.setSatelliteId(queryCondition.getSatelliteId());
            findAlgorithmListDTO.setTriggerTimingTypeList(Arrays.asList(TriggerTimingTypeEnum.AFTER_OUTGOING, TriggerTimingTypeEnum.TIMING, TriggerTimingTypeEnum.TLE_UPDATE));
            findAlgorithmListDTO.setAlgorithmSatelliteIdList(algorithmParamIds);
            List<FindAlgorithmVo> algorithmList = algorithmSatelliteService.findAlgorithmList(findAlgorithmListDTO);
            List<FindAlgorithmVo> findAlgorithmVos = null;
            if (CollectionUtil.isNotEmpty(algorithmList)) {
                findAlgorithmVos = algorithmList.parallelStream()
                        .filter(e -> !AlgorithmTypeEnum.getOrbitAlgorithmTypeList().contains(e.getAlgorithmType()))
                        .collect(Collectors.toList());
            }

            // 普通算法
            // 查询遥测任务
            List<BTelemetryPlan> retList = telemetryPlanService.lambdaQuery()
                    .eq(BTelemetryPlan::getSatelliteId, queryCondition.getSatelliteId()) // 根据卫星ID查询
                    .between(BTelemetryPlan::getScheduledStartTime, searchTimeRange[0], searchTimeRange[1]) // 查询时间范围内的任务
                    .list();

            //这里按每圈90分钟的频次，进行分割
            //用时间+算法ID做唯 得到总的虚拟线程数
            List<AlgorithmCalcDTO> algorithmCalcDTOS = null;
            // 按照每一个findAlgorithmVos，都要对应一次retList的所有元素的actualEndTime往前推一天
            if (CollectionUtil.isNotEmpty(findAlgorithmVos) && CollectionUtil.isNotEmpty(retList)) {
                algorithmCalcDTOS = findAlgorithmVos.parallelStream()
                        .flatMap(findAlgorithmVo -> retList.parallelStream()
                                .map(ret -> {
                                    AlgorithmCalcDTO algorithmCalcDTO = new AlgorithmCalcDTO();
                                    algorithmCalcDTO.setAlgorithmCalcType(AlgorithmCalcTypeEnum.QUERY_BATCH);
                                    algorithmCalcDTO.setAlgorithmVo(findAlgorithmVo);
                                    if (AlgorithmTypeEnum.SAT_LOCATE_ALGORITHM.equals(findAlgorithmVo.getAlgorithmType())) {
                                        algorithmCalcDTO.setParamStartTime(ret.getScheduledStartTime());
                                        algorithmCalcDTO.setParamEndTime(ret.getScheduledEndTime());
                                    } else {
                                        algorithmCalcDTO.setParamStartTime(ret.getScheduledEndTime().minusDays(1));
                                        algorithmCalcDTO.setParamEndTime(ret.getScheduledEndTime());
                                    }
                                    return algorithmCalcDTO;
                                }))
                        .collect(Collectors.toList());
            }

            // 收集全部算法 BParamData（普通算法 + TLE轨道算法），统一分组后追加到 result
            List<BParamData> allAlgorithmResults = new ArrayList<>();

            // 普通算法：并发执行后收集
            if (CollectionUtil.isNotEmpty(algorithmCalcDTOS)) {
                List<BParamData> algorithmResults = algorithmSatelliteService.executeAlgorithmTasksWithResult(algorithmCalcDTOS);
                if (CollectionUtil.isNotEmpty(algorithmResults)) {
                    allAlgorithmResults.addAll(algorithmResults);
                }
            }

            // TLE轨道算法：查询原始数据后按算法类型提取值转为 BParamData
            if (CollectionUtil.isNotEmpty(algorithmList)) {
                List<FindAlgorithmVo> findAlgorithmTleVos = algorithmList.parallelStream()
                        .filter(e -> AlgorithmTypeEnum.getOrbitAlgorithmTypeList().contains(e.getAlgorithmType()))
                        .collect(Collectors.toList());
                if (CollectionUtil.isNotEmpty(findAlgorithmTleVos)) {
                    TleBatchQueryAlgorithmCalcDTO tleBatchQueryAlgorithmCalcDTO = new TleBatchQueryAlgorithmCalcDTO();
                    tleBatchQueryAlgorithmCalcDTO.setSatelliteId(queryCondition.getSatelliteId());
                    tleBatchQueryAlgorithmCalcDTO.setStartTime(searchTimeRange[0]);
                    tleBatchQueryAlgorithmCalcDTO.setEndTime(searchTimeRange[1]);
                    CommonResponse<List<OrbitEvolutionAnalysisDTO>> tleAlgorithmCalcResp = satSpaceDynamicsFeignService.tleAlgorithmCalc(tleBatchQueryAlgorithmCalcDTO);
                    if (tleAlgorithmCalcResp.isStatus()) {
                        List<OrbitEvolutionAnalysisDTO> tleAlgorithmCalcRespData = tleAlgorithmCalcResp.getInfo();
                        if (CollectionUtil.isNotEmpty(tleAlgorithmCalcRespData)) {
                            tleAlgorithmCalcRespData.forEach(dto ->
                                    findAlgorithmTleVos.forEach(algorithmVo -> {
                                        Double calcResult = AlgorithmTypeEnum.orbitParamExtractValue(algorithmVo.getAlgorithmType(), dto);
                                        if (calcResult != null) {
                                            allAlgorithmResults.add(ArgCalcBase.generateParamData(algorithmVo, new BigDecimal(String.valueOf(calcResult)), dto.getTime()));
                                        }
                                    })
                            );
                        }
                    }
                }
            }

            // 统一按时间维度分组、清冗余字段后追加到 result
            if (CollectionUtil.isNotEmpty(allAlgorithmResults)) {
                Map<String, List<BParamData>> timeAlgDataMap;
                if (isSatelliteTime) {
                    timeAlgDataMap = allAlgorithmResults.stream()
                            .collect(Collectors.groupingBy(
                                    accurateSatelliteTime ?
                                            e -> DateUtil.formatAccurately(e.getSatelliteTime()) :
                                            e -> DateUtil.formatByDefault(e.getSatelliteTime()),
                                    TreeMap::new, Collectors.toList()));
                } else {
                    timeAlgDataMap = allAlgorithmResults.stream()
                            .collect(Collectors.groupingBy(
                                    e -> DateUtil.formatAccurately(e.getInsertTime()),
                                    TreeMap::new, Collectors.toList()));
                }
                final int algCapacity = algorithmParamIds.size() + 1;
                timeAlgDataMap.entrySet().stream()
                        .map(e -> {
                            Map<String, Object> tempMap = new HashMap<>(algCapacity, 1);
                            tempMap.put(timeLabel, e.getKey());
                            e.getValue().forEach(paramData -> {
                                Long paramId = paramData.getParamId();
                                paramData.setSatelliteId(null);
                                paramData.setDelayFlag(null);
                                paramData.setParamId(null);
                                paramData.setPackageId(null);
                                paramData.setParaCode(null);
                                if (isSatelliteTime) {
                                    paramData.setSatelliteTime(null);
                                } else {
                                    paramData.setInsertTime(null);
                                }
                                tempMap.put(paramId.toString(), paramData);
                            });
                            return tempMap;
                        })
                        .forEach(result::add);
            }
        }

        return CommonResponse.success(result);
    }


    /**
     * 遥测查询(内部使用)
     *
     * @param queryCondition 查询条件
     */
    @Operation(summary = "遥测查询(内部使用)")
    @SatPermission(apiDesc = "遥测查询(内部使用)", type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/queryList")
    public CommonResponse<List<QueryParamResultVO>> queryList(@RequestBody ParamDataQueryConditionDTO queryCondition) {
        log.info("获得历史遥测遥测参数[表单]: {}", JacksonUtil.toJsonString(queryCondition));
        /* 参数校验 */
        Long[] paramIds = queryCondition.getParamIds();
        LocalDateTime[] searchTimeRange = queryCondition.getSearchTimeRange();
        if (ArrayUtil.isEmpty(searchTimeRange)) {
            return CommonResponse.validateError("传入查询时间范围searchTimeRange为空！");
        }
        List<QueryParamResultVO> result = new ArrayList<>();
        /* 遥测参数查询（paramIds 不为空时才查） */
        if (ArrayUtil.isNotEmpty(paramIds)) {
            List<BParamData> paramDatas = paramDataService.queryFromPackage(
                    paramIds,
                    queryCondition.getTimeType(),
                    queryCondition.getParamTypes(),
                    Boolean.FALSE,
                    searchTimeRange[0],
                    searchTimeRange[1]
            );
            if (CollectionUtil.isEmpty(paramDatas)) {
                return CommonResponse.success(result);
            }
            //不做补齐操作
            if (!queryCondition.isCalcScore()) {
                return CommonResponse.success(buildOriginalQueryResult(paramDatas));
            }
            List<Long> queryParamIds = Arrays.stream(paramIds)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());
            return CommonResponse.success(buildFilledQueryResult(paramDatas, queryParamIds));
        }

        return CommonResponse.success(result);
    }


    private List<QueryParamResultVO> buildOriginalQueryResult(List<BParamData> sourceList) {
        if (sourceList == null || sourceList.isEmpty()) {
            return Collections.emptyList();
        }
        TreeMap<Timestamp, Map<Long, Double>> timeDataMap =
                buildTimeDataMap(sourceList);

        List<QueryParamResultVO> resultList = new ArrayList<>();

        for (Map.Entry<Timestamp, Map<Long, Double>> entry : timeDataMap.entrySet()) {
            Timestamp currentTime = entry.getKey();
            Map<Long, Double> paramDataMap = entry.getValue();

            Map<Long, Double> dataMap = new LinkedHashMap<>();
            for (Map.Entry<Long, Double> dataEntry : paramDataMap.entrySet()) {
                Long paramId = dataEntry.getKey();
                dataMap.put(paramId, dataEntry.getValue());
            }

            resultList.add(buildQueryParamResultVO(currentTime, dataMap));
        }

        return resultList;
    }

    private QueryParamResultVO buildQueryParamResultVO(
            Timestamp satelliteTime,
            Map<Long, Double> dataMap
    ) {
        QueryParamResultVO vo = new QueryParamResultVO();
        vo.setSatelliteTime(satelliteTime);
        vo.setDataMap(dataMap);
        return vo;
    }

    /**
     * 按 satelliteTime 构建时间点数据 Map
     *
     * 结构：
     * satelliteTime -> paramId -> paramValue
     */
    private TreeMap<Timestamp, Map<Long, Double>> buildTimeDataMap(
            List<BParamData> sourceList
    ) {
        TreeMap<Timestamp, Map<Long, Double>> timeDataMap = new TreeMap<>();
        for (BParamData data : sourceList) {
            Timestamp satelliteTime = data.getSatelliteTime();
            Map<Long, Double> paramValueMap = timeDataMap.computeIfAbsent(
                    satelliteTime,
                    key -> new LinkedHashMap<>()
            );

            /*
             * 同一个 satelliteTime + paramId 出现多条数据时：
             * 不再用 insertTime 判断，默认保留第一条。
             *
             * 如果你想后面的覆盖前面的，把 putIfAbsent 改成 put。
             */
            paramValueMap.putIfAbsent(data.getParamId(), data.getParamValue());
        }
        return timeDataMap;
    }


    private List<QueryParamResultVO> buildFilledQueryResult(
            List<BParamData> sourceList,
            List<Long> queryParamIds
    ) {
        TreeMap<Timestamp, Map<Long, Double>> timeDataMap = buildTimeDataMap(sourceList);
        if (timeDataMap.isEmpty()) {
            return Collections.emptyList();
        }
        List<Timestamp> timeList = new ArrayList<>(timeDataMap.keySet());

        // 保存前面最近一次有效值：paramId -> paramValue
        Map<Long, Double> lastValueMap = new LinkedHashMap<>();

        List<QueryParamResultVO> resultList = new ArrayList<>();

        for (int i = 0; i < timeList.size(); i++) {
            Timestamp currentTime = timeList.get(i);

            Map<Long, Double> originParamDataMap = timeDataMap.getOrDefault(
                    currentTime,
                    Collections.emptyMap()
            );

            Map<Long, Double> currentDataMap = new LinkedHashMap<>();

            for (Long paramId : queryParamIds) {
                Double value = originParamDataMap.get(paramId);
                if (value == null) {
                    Double fillValue;
                    if (i == 0) {
                        // 第一条缺值：向后找最近一次出现的值
                        fillValue = findNextValue(timeList, timeDataMap, i, paramId);
                    } else {
                        // 后续缺值：优先用前面最近一次的值
                        fillValue = lastValueMap.get(paramId);
                        // 前面也没有，再向后找兜底
                        if (fillValue == null) {
                            fillValue = findNextValue(timeList, timeDataMap, i, paramId);
                        }
                    }
                    value = fillValue;
                }
                currentDataMap.put(paramId, value);
                if (value != null) {
                    lastValueMap.put(paramId, value);
                }
            }
            resultList.add(buildQueryParamResultVO(currentTime, currentDataMap));
        }

        return resultList;
    }

    /**
     * 向后查找最近一个存在 paramId 的数据
     */
    private Double findNextValue(
            List<Timestamp> timeList,
            Map<Timestamp, Map<Long, Double>> timeDataMap,
            int currentIndex,
            Long paramId
    ) {
        for (int i = currentIndex + 1; i < timeList.size(); i++) {
            Timestamp nextTime = timeList.get(i);
            Map<Long, Double> nextParamDataMap = timeDataMap.get(nextTime);
            if (CollectionUtil.isEmpty(nextParamDataMap) || !nextParamDataMap.containsKey(paramId)) {
                continue;
            }
            return nextParamDataMap.get(paramId);
        }

        return null;
    }


    /**
     * 获得历史遥测遥测参数数据(为Echarts显示特殊优化，遥测参数曲线页面专用)
     *
     * @param queryCondition 查询条件
     */
    @Operation(summary = "获得历史遥测参数数据(为Echarts显示特殊优化)", description = "获得历史遥测参数数据，为Echarts显示特殊优化，遥测参数曲线页面专用")
    @SatPermission(apiDesc = "获得历史遥测遥测参数数据(为Echarts显示特殊优化，遥测参数曲线页面专用)", satellite = true)
    @PostMapping("/queryForEcharts")
    public CommonResponse<Map<String, ParamChartInfoVO>> queryForEcharts(@RequestBody ParamDataQueryConditionDTO queryCondition) {
        log.info("获得历史遥测遥测参数[曲线]: {}", JacksonUtil.toJsonString(queryCondition));
        /* 参数校验 */
        Long[] paramIds = queryCondition.getParamIds();
        List<Long> algorithmParamIds = queryCondition.getAlgorithmParamIds();
        LocalDateTime[] searchTimeRange = queryCondition.getSearchTimeRange();

        if (ArrayUtil.isEmpty(paramIds) && CollectionUtil.isEmpty(algorithmParamIds)) {
            return CommonResponse.validateError("paramIds 与 algorithmParamIds 不能同时为空！");
        }
        if (ArrayUtil.isEmpty(searchTimeRange)) {
            return CommonResponse.validateError("传入查询时间范围searchTimeRange为空！");
        }
        Map<String, ParamChartInfoVO> paramInfoDataMap = new ConcurrentHashMap<>();

        /* 遥测参数查询（paramIds 不为空时才查） */
        if (ArrayUtil.isNotEmpty(paramIds)) {
            /* 历史数据查询 */
            List<BParamData> paramDatas = this.paramDataService.queryFromPackage(paramIds,
                    queryCondition.getTimeType(), queryCondition.getParamTypes(), queryCondition.isShowErrorSatelliteTimeData(),
                    searchTimeRange[0], searchTimeRange[1]);

            /* 处理为前端Echarts显示专用格式
             *  {
             *      paramId1: [[satelliteTime1,paramValue1,paramValueDetail1,0.0],[satelliteTime2,paramValue2,paramValueDetail2,0.0],....]
             *      paramId2: [[satelliteTime1,paramValue1,paramValueDetail1,0.0],[satelliteTime2,paramValue2,paramValueDetail2,0.0],....]
             *  }
             *  */
            paramDatas.parallelStream()
                    .forEach(paramData -> {
                        String paramId = paramData.getParamId().toString();
                        ParamChartInfoVO chartInfoVO = paramInfoDataMap.computeIfAbsent(
                                paramId,
                                k -> new ParamChartInfoVO()
                        );
                        chartInfoVO.add(paramData);
                    });
        }

        /* 查询算法计算数据并融合到结果中（algorithmParamIds 不为空时才查） */
        if (CollectionUtil.isNotEmpty(algorithmParamIds)) {
            FindAlgorithmListDTO findAlgorithmListDTO = new FindAlgorithmListDTO();
            findAlgorithmListDTO.setSatelliteId(queryCondition.getSatelliteId());
            findAlgorithmListDTO.setTriggerTimingTypeList(Arrays.asList(TriggerTimingTypeEnum.AFTER_OUTGOING, TriggerTimingTypeEnum.TIMING));
            findAlgorithmListDTO.setAlgorithmSatelliteIdList(algorithmParamIds);
            List<FindAlgorithmVo> findAlgorithmVos = algorithmSatelliteService.findAlgorithmList(findAlgorithmListDTO);

            List<BTelemetryPlan> retList = telemetryPlanService.lambdaQuery()
                    .eq(BTelemetryPlan::getSatelliteId, queryCondition.getSatelliteId())
                    .between(BTelemetryPlan::getScheduledStartTime, searchTimeRange[0], searchTimeRange[1])
                    .list();

            if (CollectionUtil.isNotEmpty(findAlgorithmVos) && CollectionUtil.isNotEmpty(retList)) {
                List<AlgorithmCalcDTO> algorithmCalcDTOS = findAlgorithmVos.parallelStream()
                        .flatMap(findAlgorithmVo -> retList.parallelStream()
                                .map(ret -> {
                                    AlgorithmCalcDTO algorithmCalcDTO = new AlgorithmCalcDTO();
                                    algorithmCalcDTO.setAlgorithmCalcType(AlgorithmCalcTypeEnum.QUERY_BATCH);
                                    algorithmCalcDTO.setAlgorithmVo(findAlgorithmVo);
                                    algorithmCalcDTO.setParamStartTime(ret.getActualEndTime().minusDays(1));
                                    algorithmCalcDTO.setParamEndTime(ret.getActualEndTime());
                                    return algorithmCalcDTO;
                                }))
                        .collect(Collectors.toList());

                List<BParamData> algorithmResults = algorithmSatelliteService.executeAlgorithmTasksWithResult(algorithmCalcDTOS);
                algorithmResults.forEach(paramData -> {
                    String paramId = paramData.getParamId().toString();
                    ParamChartInfoVO chartInfoVO = paramInfoDataMap.computeIfAbsent(
                            paramId,
                            k -> new ParamChartInfoVO()
                    );
                    chartInfoVO.add(paramData);
                });
            }
        }

        /* 统一对所有 key 计算 max/min/viewRange（两个数据源全部填充完毕后调用） */
        paramInfoDataMap.forEach((key, value) -> value.end());
        return CommonResponse.success(paramInfoDataMap);
    }

    /**
     * 历史遥测 导出Excel
     *
     * @param queryCondition 查询条件
     * @param response HTTP响应对象
     * @throws Exception 异常
     */
    @Operation(summary = "历史遥测导出Excel", description = "导出历史遥测参数数据到Excel文件")
    @SatPermission(apiDesc = "历史遥测 导出Excel", satellite = true)
    @PostMapping("/exportToExcel")
    public void exportToExcel(@RequestBody ParamDataQueryConditionDTO queryCondition, HttpServletResponse response) throws Exception {
        log.info("历史遥测导出Excel: {}", JacksonUtil.toJsonString(queryCondition));
        TimeInterval timer = DateUtil.timer();
        /* 获取导出配置 */
        TimeTypeEnum timeType = queryCondition.getTimeType();
        boolean showInstructionInfo = queryCondition.isShowInstructionInfo();
        boolean showSatelliteTime = queryCondition.isShowSatelliteTime();
        boolean showInsertTime = queryCondition.isShowInsertTime();
        boolean showRawValue = queryCondition.isShowRawValue();
        boolean showParamValue = queryCondition.isShowParamValue();
        boolean showParamValueDetail = queryCondition.isShowParamValueDetail();

        /* 参数校验 */
        Long[] rawParamIds = queryCondition.getParamIds();
        List<Long> algorithmParamIds = queryCondition.getAlgorithmParamIds();
        List<Long> paramIds = rawParamIds != null ? new ArrayList<>(Arrays.asList(rawParamIds)) : new ArrayList<>();
        if (showInstructionInfo && CollectionUtil.isNotEmpty(paramIds)) {
            paramIds.add(-1L);
        }
        LocalDateTime[] searchTimeRange = queryCondition.getSearchTimeRange();
        if ((CollectionUtil.isEmpty(paramIds) && CollectionUtil.isEmpty(algorithmParamIds)) || ArrayUtil.isEmpty(searchTimeRange)) {
            return;
        }
        /* 查询算法参数 VO，用于生成表头及逐行读取结果（需在构建 Excel 之前完成，保证列顺序确定） */
        final List<FindAlgorithmVo> algorithmVoList;
        if (CollectionUtil.isNotEmpty(algorithmParamIds)) {
            FindAlgorithmListDTO algListDTO = new FindAlgorithmListDTO();
            algListDTO.setSatelliteId(queryCondition.getSatelliteId());
            algListDTO.setTriggerTimingTypeList(Arrays.asList(TriggerTimingTypeEnum.AFTER_OUTGOING, TriggerTimingTypeEnum.TIMING));
            algListDTO.setAlgorithmSatelliteIdList(algorithmParamIds);
            algorithmVoList = algorithmSatelliteService.findAlgorithmList(algListDTO);
        } else {
            algorithmVoList = Collections.emptyList();
        }

        /* =========================Excel生成========================= */
        /* 初始化表头 */
        List<String> titles = new ArrayList<>();
        titles.add(timeType == TimeTypeEnum.SATELLITE_TIME ? "星上时间" : "插入时间");
        paramIds.forEach(paramId -> {
            BParam param = CacheManager.getBParam(paramId);
            if (param == null) {
                return;
            }
            String paramLabel = param.getParaCode() + "_" + param.getParaName();
            if (showRawValue) {
                titles.add(paramLabel + "(源码值)");
            }
            if (showParamValue) {
                titles.add(paramLabel + "(工程值)");
            }
            if (showParamValueDetail) {
                titles.add(paramLabel + "(工程值详情)");
            }
            if (timeType == TimeTypeEnum.SATELLITE_TIME ? showInsertTime : showSatelliteTime) {
                titles.add(paramLabel + (timeType == TimeTypeEnum.SATELLITE_TIME ? "_插入时间" : "_星上时间"));
            }
        });
        if (showInstructionInfo) {
            titles.add("指令发送日志");
        }
        /* 算法参数表头 */
        for (FindAlgorithmVo vo : algorithmVoList) {
            String algLabel = vo.getAlgorithmType().getDesc();
            if (showRawValue) {
                titles.add(algLabel + "(源码值)");
            }
            if (showParamValue) {
                titles.add(algLabel + "(工程值)");
            }
            if (showParamValueDetail) {
                titles.add(algLabel + "(工程值详情)");
            }
        }
        /* 初始化列宽 */
        List<Integer> widths = new ArrayList<>();
        titles.forEach(title -> {
            if ("星上时间".equals(title) || "插入时间".equals(title)) {
                widths.add(12);
            } else {
                widths.add((int) (Math.floor(title.length() * 0.8)));
            }
        });

        /* 构建输出流 */
        DefaultStreamExcelBuilder<Map> excelBuilder = DefaultStreamExcelBuilder
                .of(Map.class)
                .sheetName("历史遥测数据")
                .titles(titles)
                .fieldDisplayOrder(titles)
                .widths(widths.stream().mapToInt(Integer::intValue).toArray())
                .freezePane(new FreezePane(1, 1)) // 冻结标题与时间列
                .noStyle()
                .start();

        List<LocalDateTime[]> searchTimeSplits = DateUtil.splitByDay(searchTimeRange[0], searchTimeRange[1], 1);
        for (LocalDateTime[] handleTimeRange : searchTimeSplits) {
            // log.info("正在处理{}到{}之间的数据", handleTimeRange[0], handleTimeRange[1]);

            /* 生成每行数据 */
            String[] titleArr = titles.toArray(new String[0]);
            final int titlesNum = titleArr.length;
            queryCondition.setSearchTimeRange(handleTimeRange);
            List<Map> dataList = this.queryForTable(queryCondition)
                    .getInfo()
                    .stream()
                    .parallel()
                    .map(item -> {
                        int count = 0;
                        Map<String, Object> dataMap = new HashMap<>(titlesNum, 1); // 设置初始容量防止频繁扩容
                        /* 生成星上时间/插入时间 */
                        dataMap.put(titleArr[count++], timeType == TimeTypeEnum.SATELLITE_TIME ? String.valueOf(item.get("satelliteTime")) : String.valueOf(item.get("insertTime")));
                        /* 生成参数信息 */
                        for (Long paramId : paramIds) {
                            BParamData paramData = (BParamData) item.get(paramId.toString());
                            /* 指令日志 */
                            if (paramId == -1L) {
                                if (paramData == null) {
                                    dataMap.put(titleArr[count++], "");
                                    continue;
                                }
                                dataMap.put(titleArr[count++], paramData.getParamValueDetail().replaceAll("<br/>", String.valueOf((char) 10)));
                                continue;
                            }
                            /* 参数数据为空情况 */
                            if (paramData == null) {
                                if (showRawValue) {
                                    dataMap.put(titleArr[count++], "");
                                }
                                if (showParamValue) {
                                    dataMap.put(titleArr[count++], "");
                                }
                                if (showParamValueDetail) {
                                    dataMap.put(titleArr[count++], "");
                                }
                                if (timeType == TimeTypeEnum.SATELLITE_TIME ? showInsertTime : showSatelliteTime) {
                                    dataMap.put(titleArr[count++], "");
                                }
                                continue;
                            }
                            /* 参数数据不为空 */
                            if (showRawValue) {
                                dataMap.put(titleArr[count++], paramData.getRawValue());
                            }
                            if (showParamValue) {
                                dataMap.put(titleArr[count++], paramData.getParamValue());
                            }
                            if (showParamValueDetail) {
                                dataMap.put(titleArr[count++], paramData.getParamValueDetail());
                            }
                            if (timeType == TimeTypeEnum.SATELLITE_TIME ? showInsertTime : showSatelliteTime) {
                                dataMap.put(titleArr[count++], timeType == TimeTypeEnum.SATELLITE_TIME ? paramData.getInsertTime() : paramData.getSatelliteTime());
                            }
                        }
                        /* 算法参数列 */
                        for (FindAlgorithmVo vo : algorithmVoList) {
                            BParamData algParamData = (BParamData) item.get(vo.getAlgorithmSatelliteId().toString());
                            if (algParamData == null) {
                                if (showRawValue) dataMap.put(titleArr[count++], "");
                                if (showParamValue) dataMap.put(titleArr[count++], "");
                                if (showParamValueDetail) dataMap.put(titleArr[count++], "");
                            } else {
                                if (showRawValue) dataMap.put(titleArr[count++], algParamData.getRawValue());
                                if (showParamValue) dataMap.put(titleArr[count++], algParamData.getParamValue());
                                if (showParamValueDetail)
                                    dataMap.put(titleArr[count++], algParamData.getParamValueDetail());
                            }
                        }
                        return dataMap;
                    })
                    .collect(Collectors.toList());
            excelBuilder.append(dataList);
        }

        /* 设置输出文件文件名 */
        StringBuilder paramTypeDesc = new StringBuilder("(");
        for (TelemetryTypeEnum paramType : queryCondition.getParamTypes()) {
            paramTypeDesc.append(paramType.getDesc()).append("＋");
        }
        paramTypeDesc.deleteCharAt(paramTypeDesc.length() - 1);
        paramTypeDesc.append(")");

        String fileName = String.format(
                "历史遥测数据%s[%s至%s].xlsx",
                paramTypeDesc,
                DateUtil.format(searchTimeRange[0], "yyyyMMddHHmmss"),
                DateUtil.format(searchTimeRange[1], "yyyyMMddHHmmss"));

        /* 文件输出 */
        response.setHeader("File-Name", URLEncoder.encode(fileName, StandardCharsets.UTF_8));
        response.setHeader("Access-Control-Expose-Headers", "Content-Disposition,File-Name");
        Workbook workbook = excelBuilder.build();

        log.info("数据导出耗时{}", timer.intervalMs());

        AttachmentExportUtil.export(workbook, fileName, response);
    }
//
//    /**
//     * 历史数据统计
//     */
//    @Operation(summary = "历史数据统计", description = "对历史遥测参数数据进行统计分析")
//    @SatPermission(apiDesc = "历史数据统计",type = ApiTypeEnum.SYSTEM_API)
//    @PostMapping("/analyze")
//    public CommonResponse<Map<Long, Map<String, List<ParamReportVO>>>> analyze(@RequestBody BatchParamAnalyzeDTO batchParamAnalyzeDTO) {
//        try {
//            String queryCondition = JacksonUtil.toJsonString(batchParamAnalyzeDTO);
//            log.info("查询条件==》》{}", queryCondition);
//            TimeInterval timer = DateUtil.timer();
//            Map<Long, Map<String, List<ParamReportVO>>> result = new BatchParamStatistics(batchParamAnalyzeDTO).batchAnalyze();
//            log.info("{}分析完毕，耗时：{}ms", queryCondition, timer.intervalMs());
//            return CommonResponse.success(result);
//        } catch (Exception e) {
//            return CommonResponse.error("请求参数错误");
//        }
//    }

    @Operation(summary = "参数报告生成", description = "根据报告ID开始生成报告")
    @SatPermission(apiDesc = "参数报告生成", type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/generateParamData")
    public CommonResponse<String> generateParamData(@RequestBody @Valid GenerateParamReportDTO generateParamReportDTO) {
        try {
            paramReportService.lambdaQuery().in(BParamReport::getId, generateParamReportDTO.getReportIds()).list().forEach(ParamReportPusher::addParamReport);
            return CommonResponse.success();
        } catch (Exception e) {
            return CommonResponse.error("请求参数错误");
        }
    }


    /**
     * 查询参数数据
     *
     * @param queryCondition 查询条件
     * @return 返回参数数据
     */
    @Operation(summary = "查询参数数据", description = "查询参数数据")
    @SatPermission(apiDesc = "查询参数数据", satellite = true)
    @PostMapping("/queryParam")
    public CommonResponse<Map<String, List<BParamData>>> queryParam(@RequestBody QueryParamDataDTO queryCondition) {
        /* 历史数据查询 */
        List<BParamData> paramDatas = this.paramDataService.queryFromPackage(queryCondition.getParamIdList().toArray(new Long[0]),
                queryCondition.getTimeType(), new TelemetryTypeEnum[]{TelemetryTypeEnum.REALTIME},
                Boolean.FALSE, queryCondition.getStartTime(), queryCondition.getEndTime());
        /* 指令根据星时分组 */
        Map<String, List<BParamData>> result = new LinkedHashMap<>();
        paramDatas.stream()
                .collect(Collectors.groupingBy(item -> DateUtil.formatAccurately(item.getSatelliteTime())))
                .entrySet()
                .stream()
                .sorted(Map.Entry.comparingByKey())
                .forEachOrdered(e -> result.put(e.getKey(), e.getValue()));
        return CommonResponse.success(result);
    }

    /**
     * 参数列表查询
     *
     * @param queryCondition 查询条件
     * @return 返回参数列表
     */
    @Operation(summary = "参数列表查询", description = "查询参数列表")
    @SatPermission(apiDesc = "参数列表查询", satellite = true)
    @PostMapping("/paramList")
    public CommonResponse<List<AnomalyAnalyzeParamVo>> paramList(@RequestBody QueryParamDataDTO queryCondition) {
        //这里都是用的同一个包里面的参数，所以
        /* 历史数据查询 */
        List<AnomalyAnalyzeParamVo> paramDatas = this.paramDataService.queryFromPackage(queryCondition.getParamIdList().toArray(new Long[0]),
                        queryCondition.getTimeType(), new TelemetryTypeEnum[]{TelemetryTypeEnum.REALTIME, TelemetryTypeEnum.CAN_REALTIME},
                        Boolean.FALSE, queryCondition.getStartTime(), queryCondition.getEndTime()).stream()
                .map(BParamData::makeAnalyzeVo)
                .toList();
        return CommonResponse.success(paramDatas);
    }

    /**
     * 图像生成
     *
     * @param telemetryPlan 遥测计划
     * @return 返回生成结果
     */
    @Operation(summary = "图像生成", description = "根据遥测计划生成图像")
    @SatPermission(apiDesc = "图像生成", satellite = true)
    @PostMapping("/imageGenerate")
    public CommonResponse<?> imageGenerate(@RequestBody BTelemetryPlan telemetryPlan) {
        if (ObjectUtil.isNull(telemetryPlan)) {
            log.info("图像生成未匹配到圈次");
            return CommonResponse.error("图像生成未匹配到圈次");
        }
        // 确定卫星配置了图形参数
        BSatellite satellite = satelliteService.getById(telemetryPlan.getSatelliteId());
        BPackage bPackage = packageService.lambdaQuery().eq(BPackage::getSatelliteId, satellite.getId()).eq(BPackage::getPkgFlag, satellite.getAlnesFrameParseConfig().getImagePackageFlag()).one();
        VirtualThreadExecutorSingleton.getInstance().execute(new AlnesImageGenerateThread(telemetryPlan, satellite, bPackage));
        return CommonResponse.success();
    }

    /**
     * 遥测包解析
     *
     * @param packageParamDTO 包含遥测包解析所需数据的对象，包括卫星ID、包编号和遥测数据
     * @return 返回包含解析参数列表的响应对象
     */
    @Operation(summary = "遥测包解析", description = "解析遥测包数据，返回参数列表")
    @SatPermission(apiDesc = "遥测包解析", satellite = true)
    @PostMapping("/unpackPackage")
    public CommonResponse<List<PackageParamVo>> unpackPackage(@RequestBody @Valid QueryPackageParamDTO packageParamDTO) {
        TelemetryParseConfig telemetryParseConfig = new TelemetryParseConfig(TelemetryParseConfig.DataTypeEnum.ONLY_UNPACK_PACKAGE);
        BSatellite satellite = satelliteService.getById(packageParamDTO.getSatelliteId());
        BPackage pkg = packageService.lambdaQuery().eq(BPackage::getPkgCode, packageParamDTO.getPkgCode()).eq(BPackage::getSatelliteId, packageParamDTO.getSatelliteId()).one();
        if (ObjectUtil.isNull(pkg)) {
            return CommonResponse.validateErrorMsg("pkgCode");
        }
        // 组装遥测包对象
        RegularTelemetryPackage telemetryPackage = new RegularTelemetryPackage(
                telemetryParseConfig,
                satellite,
                null,
                pkg, DelayFlagEnum.REALTIME, Boolean.FALSE,
                Boolean.TRUE, Boolean.TRUE, HexUtil.hexToBytes(packageParamDTO.getData()));
        BPackageData packageData = telemetryPackage.unpack();
        return CommonResponse.success(packageData.getParamDataList().stream().map(paramData -> {
            BParam param = CacheManager.getBParam(paramData.getParamId());
            return PackageParamVo.makeVo(param, paramData, calcIdx(param.getParaLen(), param.getParaOffset()));
        }).sorted(Comparator.comparing(PackageParamVo::getParaCode)).collect(Collectors.toList()));
    }

    /**
     * 计算索引列表
     *
     * @param length 长度
     * @param start 起始位置
     * @return 返回索引列表
     */
    private List<Integer> calcIdx(Integer length, Integer start) {
        List<Integer> retList = new ArrayList<>();
        for (int index = 1; index <= length; index++) {
            retList.add(start + index);
        }
        return retList;
    }

    /**
     * 参数关联参数
     *
     * @param query 查询条件，包括参数关联的相关信息
     * @return 返回包含指令关联参数列表的响应对象
     */
    @Operation(summary = "参数关联参数", description = "参数关联参数查询")
    @SatPermission(apiDesc = "参数关联参数", satellite = true)
    @PostMapping("/joinParam")
    public CommonResponse<List<ParamJoinParamVo>> joinParam(@Valid @RequestBody ParamJoinParamDTO query) {
        return CommonResponse.success(paramDataService.joinParam(query));
    }

    /**
     * 指令关联参数查询
     *
     * @param query 查询条件，包括指令和参数关联的相关信息
     * @return 返回包含指令关联参数列表的响应对象
     */
    @Operation(summary = "指令关联参数查询", description = "查询指令关联的参数数据")
    @SatPermission(apiDesc = "指令关联参数查询", satellite = true)
    @PostMapping("/joiInstruction")
    public CommonResponse<Page<InstructionJoinParamVo>> joinParam(@RequestBody @Valid InstructionJoinParamDTO query) {
        return CommonResponse.success(telemetryPlanInstructionLogService.joinParam(query));
    }

    /**
     * SBT参数数据查询
     *
     * @param querySbtParamDataDTO 查询条件
     * @return 返回查询结果
     */
    @Operation(summary = "SBT参数数据查询", description = "SBT参数数据查询")
    @SatPermission(apiDesc = "SBT参数数据查询", satellite = true)
    @PostMapping("/sbtQuery")
    public CommonResponse<?> sbtParamData(@RequestBody @Valid QuerySbtParamDataDTO querySbtParamDataDTO) {
        SbtDcsAssignPermission sbtDcsAssignPermission = new SbtDcsAssignPermission();
//                JacksonUtil.parseObject(enumerateService.getByLabel("SBT_DCS_PARAM_PER").getValue(),SbtDcsAssignPermission.class);
        long betMin = LocalDateTimeUtil.between(querySbtParamDataDTO.getStartTime(), querySbtParamDataDTO.getEndTime(), ChronoUnit.MINUTES);
        if (betMin > sbtDcsAssignPermission.getMaxBetMin()) {
            return CommonResponse.errorMsg("查询间隔不能超过 " + sbtDcsAssignPermission.getMaxBetMin() + " 分钟");
        }

        if (!sbtDcsAssignPermission.hasPermission(querySbtParamDataDTO.getSatelliteCode())) {
            return CommonResponse.errorMsg("无该卫星权限 " + querySbtParamDataDTO.getSatelliteCode());
        }
        SbtDcsAssignPermissionDetail sbtDcsAssignPermissionDetail = sbtDcsAssignPermission.getPermissions()
                .get(querySbtParamDataDTO.getSatelliteCode());
        List<Long> paramIdList = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(querySbtParamDataDTO.getParamNameList())) {
            List<String> paramNameList = new ArrayList<>();
            paramNameList.addAll(querySbtParamDataDTO.getParamNameList());
            sbtDcsAssignPermissionDetail.getPermissionDetail().keySet().forEach(paramName -> {
                paramNameList.remove(paramName);
            });
            if (CollectionUtil.isNotEmpty(paramNameList)) {
                return CommonResponse.errorMsg("异常参数权限 " + CollectionUtil.join(paramNameList, ","));
            }
            querySbtParamDataDTO.getParamNameList().forEach(paramName -> {
                paramIdList.add(sbtDcsAssignPermissionDetail.getPermissionDetail().get(paramName));
            });
        } else {
            paramIdList.addAll(sbtDcsAssignPermissionDetail.getPermissionDetail().values().stream().collect(Collectors.toList()));
        }
        return CommonResponse.success(query(ParamDataQueryConditionDTO.makeSbtQuery(paramIdList, querySbtParamDataDTO.getStartTime(), querySbtParamDataDTO.getEndTime())));
    }

    /**
     * 查询GNSS数据
     * @param querySatelliteGnssData
     * @return
     */
    @Operation(summary = "查询GNSS数据")
    @SatPermission(apiDesc = "查询GNSS数据", type = ApiTypeEnum.SYSTEM_API)
    @PostMapping("/queryGnssData")
    public CommonResponse<List<SatelliteGnssData>> queryGnssData(@RequestBody @Valid QuerySatelliteGnssData querySatelliteGnssData) {
        log.info("{}，查询GNSS数据【{}】~【{}】", querySatelliteGnssData.getSatelliteId(), LocalDateTimeUtil.formatNormal(querySatelliteGnssData.getStartTime()), LocalDateTimeUtil.formatNormal(querySatelliteGnssData.getEndTime()));
        OrbitalFormationParamCfg formationParamCfg = querySatelliteGnssData.getFormationParamCfg();
        // 4.1.7 TOD坐标系轨道根数计算（FUREQ5）
        BPackage bPackage = CacheManager.getBPackage(querySatelliteGnssData.getSatelliteId(), formationParamCfg.getPackageFlag());
        //关联的包ID
        Long[] pkgIds = new Long[]{bPackage.getId()};
        /* 先找出对应的包数据 */
        Set<BPackageData> packageDataSet = SpringUtil.getBean(ITDBPackageDataService.class)
                .query(pkgIds, TimeTypeEnum.SATELLITE_TIME, new TelemetryTypeEnum[]{TelemetryTypeEnum.REALTIME, TelemetryTypeEnum.DELAYED},
                        Boolean.FALSE, querySatelliteGnssData.getStartTime().minusHours(2), querySatelliteGnssData.getEndTime());
        List<SatelliteGnssData> result = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(packageDataSet)) {
            if (querySatelliteGnssData.isLast()) {
                OrbitalFormationParamDTO gnssParamDto = OrbitalFormationParamDTO.makeData(packageDataSet, formationParamCfg, querySatelliteGnssData.getSatelliteId());
                result.add(gnssParamDto.trans());
            } else {
                List<OrbitalFormationParamDTO> gnssParamDtoList = OrbitalFormationParamDTO.makeDataList(packageDataSet, formationParamCfg, querySatelliteGnssData.getSatelliteId());
                gnssParamDtoList.removeIf(item -> !isBetweenInclusive(item.getTime(), querySatelliteGnssData.getStartTime(), querySatelliteGnssData.getEndTime()));
                result.addAll(gnssParamDtoList.stream().map(OrbitalFormationParamDTO::trans).toList());
                log.info("GNSS有效数据量共 {} 个", gnssParamDtoList.size());
            }
        }
        return CommonResponse.success(result);
    }

    public static boolean isBetweenInclusive(
            LocalDateTime target,
            LocalDateTime start,
            LocalDateTime end) {
        // start <= target <= end
        return !target.isBefore(start) && !target.isAfter(end);
    }

}