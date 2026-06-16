package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.github.liaochong.myexcel.core.DefaultStreamExcelBuilder;
import com.github.liaochong.myexcel.core.FreezePane;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.model.bo.TelemetryDownloadTaskBO;
import com.ht.cloud.model.dto.ParamDataQueryConditionDTO;
import com.ht.cloud.model.dto.algorithmCalc.AlgorithmCalcDTO;
import com.ht.cloud.model.dto.algorithmCalc.FindAlgorithmListDTO;
import com.ht.cloud.model.dto.algorithmCalc.OrbitEvolutionAnalysisDTO;
import com.ht.cloud.model.dto.algorithmCalc.TleBatchQueryAlgorithmCalcDTO;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.model.entity.STelemetryPlanInstructionLog;
import com.ht.cloud.model.entity.RTelemetryPlanInstruction;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmCalcTypeEnum;
import com.ht.cloud.model.enums.batchDownload.BatchDownloadStatusEnum;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.TriggerTimingTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import com.ht.cloud.service.*;
import com.ht.cloud.service.feign.InstructionFeignService;
import com.ht.cloud.thread.algCalc.ArgCalcBase;
import com.sf.api.feign.SatSpaceDynamicsFeignService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.HWOBSUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Workbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileOutputStream;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 遥测统计文件批量下载服务实现
 * <p>
 * 职责：
 * 1. 提供 {@code buildExcelWorkbook} 共用方法，供同步 {@code exportToExcel} 和异步批量下载复用
 * 2. 批量导出任务的 Redis 提交与查询
 * 3. {@code @Scheduled} 定期消费 Redis 队列，生成 Excel 文件后上传华为 OBS
 * </p>
 */
@Slf4j
@Service
public class StatisticFileBatchDownloadServiceImpl implements IStatisticFileBatchDownloadService {

    private static final String OBS_BUCKET      = "space-fusion-tmp";
    private static final String OBS_PATH_PREFIX = "file/";

    @Autowired
    private IBParamDataService paramDataService;

    @Autowired
    private InstructionFeignService instructionFeignService;

    @Autowired
    private IRAlgorithmSatelliteService algorithmSatelliteService;

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    @Autowired
    private SatSpaceDynamicsFeignService satSpaceDynamicsFeignService;

    @Autowired
    private IRedisService redisService;

    // ============================= 共用核心逻辑：构建 Excel Workbook =============================

    @Override
    public Workbook buildExcelWorkbook(ParamDataQueryConditionDTO queryCondition) throws Exception {
        TimeTypeEnum timeType = queryCondition.getTimeType();
        boolean showInstructionInfo   = queryCondition.isShowInstructionInfo();
        boolean showSatelliteTime     = queryCondition.isShowSatelliteTime();
        boolean showInsertTime        = queryCondition.isShowInsertTime();
        boolean showRawValue          = queryCondition.isShowRawValue();
        boolean showParamValue        = queryCondition.isShowParamValue();
        boolean showParamValueDetail  = queryCondition.isShowParamValueDetail();

        Long[] rawParamIds = queryCondition.getParamIds();
        List<Long> algorithmParamIds = queryCondition.getAlgorithmParamIds();
        List<Long> paramIds = rawParamIds != null ? new ArrayList<>(Arrays.asList(rawParamIds)) : new ArrayList<>();
        if (showInstructionInfo && CollectionUtil.isNotEmpty(paramIds)) {
            paramIds.add(-1L);
        }
        LocalDateTime[] searchTimeRange = queryCondition.getSearchTimeRange();

        /* 查询算法参数 VO，用于生成表头（需在构建 Excel 之前完成，保证列顺序确定） */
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
        for (FindAlgorithmVo vo : algorithmVoList) {
            String algLabel = vo.getAlgorithmType().getDesc();
            if (showRawValue)         titles.add(algLabel + "(源码值)");
            if (showParamValue)       titles.add(algLabel + "(工程值)");
            if (showParamValueDetail) titles.add(algLabel + "(工程值详情)");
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

        /* 构建流式 ExcelBuilder */
        DefaultStreamExcelBuilder<Map> excelBuilder = DefaultStreamExcelBuilder
                .of(Map.class)
                .sheetName("历史遥测数据")
                .titles(titles)
                .fieldDisplayOrder(titles)
                .widths(widths.stream().mapToInt(Integer::intValue).toArray())
                .freezePane(new FreezePane(1, 1))
                .noStyle()
                .start();

        List<LocalDateTime[]> searchTimeSplits = DateUtil.splitByDay(searchTimeRange[0], searchTimeRange[1], 1);
        for (LocalDateTime[] handleTimeRange : searchTimeSplits) {
            String[] titleArr = titles.toArray(new String[0]);
            final int titlesNum = titleArr.length;
            queryCondition.setSearchTimeRange(handleTimeRange);

            List<Map<String, Object>> tableData = doQueryForTable(queryCondition);

            List<Map> dataList = tableData
                    .stream()
                    .parallel()
                    .map(item -> {
                        int count = 0;
                        Map<String, Object> dataMap = new HashMap<>(titlesNum, 1);
                        dataMap.put(titleArr[count++], timeType == TimeTypeEnum.SATELLITE_TIME
                                ? String.valueOf(item.get("satelliteTime"))
                                : String.valueOf(item.get("insertTime")));
                        for (Long paramId : paramIds) {
                            BParamData paramData = (BParamData) item.get(paramId.toString());
                            if (paramId == -1L) {
                                dataMap.put(titleArr[count++], paramData == null ? ""
                                        : paramData.getParamValueDetail().replaceAll("<br/>", String.valueOf((char) 10)));
                                continue;
                            }
                            if (paramData == null) {
                                if (showRawValue)         dataMap.put(titleArr[count++], "");
                                if (showParamValue)       dataMap.put(titleArr[count++], "");
                                if (showParamValueDetail) dataMap.put(titleArr[count++], "");
                                if (timeType == TimeTypeEnum.SATELLITE_TIME ? showInsertTime : showSatelliteTime) {
                                    dataMap.put(titleArr[count++], "");
                                }
                                continue;
                            }
                            if (showRawValue)         dataMap.put(titleArr[count++], paramData.getRawValue());
                            if (showParamValue)       dataMap.put(titleArr[count++], paramData.getParamValue());
                            if (showParamValueDetail) dataMap.put(titleArr[count++], paramData.getParamValueDetail());
                            if (timeType == TimeTypeEnum.SATELLITE_TIME ? showInsertTime : showSatelliteTime) {
                                dataMap.put(titleArr[count++], timeType == TimeTypeEnum.SATELLITE_TIME
                                        ? paramData.getInsertTime() : paramData.getSatelliteTime());
                            }
                        }
                        for (FindAlgorithmVo vo : algorithmVoList) {
                            BParamData algParamData = (BParamData) item.get(vo.getAlgorithmSatelliteId().toString());
                            if (algParamData == null) {
                                if (showRawValue)         dataMap.put(titleArr[count++], "");
                                if (showParamValue)       dataMap.put(titleArr[count++], "");
                                if (showParamValueDetail) dataMap.put(titleArr[count++], "");
                            } else {
                                if (showRawValue)         dataMap.put(titleArr[count++], algParamData.getRawValue());
                                if (showParamValue)       dataMap.put(titleArr[count++], algParamData.getParamValue());
                                if (showParamValueDetail) dataMap.put(titleArr[count++], algParamData.getParamValueDetail());
                            }
                        }
                        return (Map) dataMap;
                    })
                    .collect(Collectors.toList());
            excelBuilder.append(dataList);
        }

        /* 还原 searchTimeRange，避免影响后续 buildFileName 调用 */
        queryCondition.setSearchTimeRange(searchTimeRange);
        return excelBuilder.build();
    }


    @Override
    public String buildFileName(ParamDataQueryConditionDTO queryCondition) {
        LocalDateTime[] searchTimeRange = queryCondition.getSearchTimeRange();
        StringBuilder paramTypeDesc = new StringBuilder("(");
        for (TelemetryTypeEnum paramType : queryCondition.getParamTypes()) {
            paramTypeDesc.append(paramType.getDesc()).append("＋");
        }
        paramTypeDesc.deleteCharAt(paramTypeDesc.length() - 1);
        paramTypeDesc.append(")");

        // 查询卫星名称queryCondition
        Long satelliteId = queryCondition.getSatelliteId();
        BSatellite bSatellite = CacheManager.getBSatellite(satelliteId);
        String satelliteName = bSatellite.getCnName();

        return String.format(
                "%s 历史遥测数据%s[%s至%s] 创建于%s.xlsx",
                satelliteName,
                paramTypeDesc,
                LocalDateTimeUtil.format(searchTimeRange[0], DatePattern.CHINESE_DATE_TIME_PATTERN),
                LocalDateTimeUtil.format(searchTimeRange[1], DatePattern.CHINESE_DATE_TIME_PATTERN),
                LocalDateTimeUtil.format(LocalDateTime.now(), DatePattern.CHINESE_DATE_TIME_PATTERN));
    }

    // ============================= 批量下载任务管理 =============================

    @Override
    public String submitBatchDownload(ParamDataQueryConditionDTO queryCondition) {
        Long userId = SpaceFusionStpUtil.getLoginId();
        String taskId = IdUtil.fastSimpleUUID();

        TelemetryDownloadTaskBO task = new TelemetryDownloadTaskBO();
        task.setTaskId(taskId);
        task.setUserId(userId);
        task.setQueryConditionJson(JacksonUtil.toJsonString(queryCondition));
        task.setFileName(buildFileName(queryCondition));
        task.setStatus(BatchDownloadStatusEnum.PENDING);
        task.setCreateTime(LocalDateTime.now());

        String taskKey = String.format(SatRedisGlobalConstant.STRING_SMC_TELEMETRY_PARAM_EXPORT_TASK, taskId);
        redisService.set(taskKey, JacksonUtil.toJsonString(task),
                SatRedisGlobalConstant.TELEMETRY_PARAM_EXPORT_TASK_TTL_SEC);

        String userIndexKey = String.format(
                SatRedisGlobalConstant.LIST_SMC_TELEMETRY_PARAM_EXPORT_USER_TASK_INDEX, userId);
        redisService.lPushLeft(userIndexKey, taskId, SatRedisGlobalConstant.TELEMETRY_PARAM_EXPORT_TASK_TTL_SEC);

        redisService.lPush(SatRedisGlobalConstant.LIST_SMC_TELEMETRY_PARAM_EXPORT_QUEUE, taskId);

        log.info("遥测批量导出任务已提交 taskId={} userId={}", taskId, userId);
        return taskId;
    }

    @Override
    public List<TelemetryDownloadTaskBO> getBatchDownloadList() {
        Long currentUserId = SpaceFusionStpUtil.getLoginId();
        String userIndexKey = String.format(
                SatRedisGlobalConstant.LIST_SMC_TELEMETRY_PARAM_EXPORT_USER_TASK_INDEX, currentUserId);

        List<Object> ids = redisService.lGetAll(userIndexKey);
        if (ObjectUtil.isEmpty(ids)) {
            return new ArrayList<>();
        }

        List<TelemetryDownloadTaskBO> result = new ArrayList<>();
        List<String> staleIds = new ArrayList<>();

        for (Object id : ids) {
            if (id == null) continue;
            String taskKey = String.format(
                    SatRedisGlobalConstant.STRING_SMC_TELEMETRY_PARAM_EXPORT_TASK, id.toString());
            Object taskJson = redisService.get(taskKey);
            if (taskJson == null) {
                staleIds.add(id.toString());
                continue;
            }
            TelemetryDownloadTaskBO task = JacksonUtil.parseObject(taskJson.toString(), TelemetryDownloadTaskBO.class);
            if (task != null) {
                result.add(task);
            }
        }

        if (!staleIds.isEmpty()) {
            staleIds.forEach(staleId -> redisService.lRemove(userIndexKey, 1, staleId));
            log.debug("清理用户[{}]过期遥测导出任务索引 count={}", currentUserId, staleIds.size());
        }

        return result;
    }

    // ============================= Redis 队列消费（每 3 秒执行一次，每次处理一条） =============================

    @Scheduled(fixedDelay = 3000)
    public void processQueueTask() {
        Object taskIdObj = redisService.lIndex(
                SatRedisGlobalConstant.LIST_SMC_TELEMETRY_PARAM_EXPORT_QUEUE, 0);
        if (taskIdObj == null) return;

        String taskId = taskIdObj.toString();
        redisService.ltrim(SatRedisGlobalConstant.LIST_SMC_TELEMETRY_PARAM_EXPORT_QUEUE, 1);

        String taskKey = String.format(
                SatRedisGlobalConstant.STRING_SMC_TELEMETRY_PARAM_EXPORT_TASK, taskId);
        Object taskJson = redisService.get(taskKey);
        if (taskJson == null) {
            log.warn("遥测导出任务详情不存在或已过期，跳过 taskId={}", taskId);
            return;
        }

        TelemetryDownloadTaskBO task = JacksonUtil.parseObject(taskJson.toString(), TelemetryDownloadTaskBO.class);
        if (task == null || !BatchDownloadStatusEnum.PENDING.equals(task.getStatus())) {
            log.warn("遥测导出任务状态异常，跳过 taskId={} status={}",
                    taskId, task == null ? "null" : task.getStatus());
            return;
        }

        task.setStatus(BatchDownloadStatusEnum.PROCESSING);
        redisService.set(taskKey, JacksonUtil.toJsonString(task),
                SatRedisGlobalConstant.TELEMETRY_PARAM_EXPORT_TASK_TTL_SEC);

        log.info("开始处理遥测批量导出任务 taskId={} userId={}", taskId, task.getUserId());
        try {
            String obsUrl = doGenerateAndUpload(task);
            task.setStatus(BatchDownloadStatusEnum.DONE);
            task.setObsUrl(obsUrl);
            log.info("遥测批量导出任务完成 taskId={} obsUrl={}", taskId, obsUrl);
        } catch (Exception e) {
            log.error("遥测批量导出任务失败 taskId={}", taskId, e);
            task.setStatus(BatchDownloadStatusEnum.FAILED);
            task.setErrorMsg(e.getMessage());
        }
        redisService.set(taskKey, JacksonUtil.toJsonString(task),
                SatRedisGlobalConstant.TELEMETRY_PARAM_EXPORT_TASK_TTL_SEC);
    }

    // ============================= 私有辅助方法 =============================

    /**
     * 生成 Excel 文件 → 上传 OBS → 返回预签名下载 URL
     */
    private String doGenerateAndUpload(TelemetryDownloadTaskBO task) throws Exception {
        ParamDataQueryConditionDTO queryCondition = JacksonUtil.parseObject(
                task.getQueryConditionJson(), ParamDataQueryConditionDTO.class);
        if (queryCondition == null) {
            throw new IllegalArgumentException("查询条件反序列化失败，taskId=" + task.getTaskId());
        }

        String taskTempDir = FileUtil.getTmpDirPath()
                + File.separator + "batch_export" + File.separator + task.getTaskId();
        FileUtil.mkdir(taskTempDir);

        String fileName = task.getFileName();
        String tempFilePath = taskTempDir + File.separator + fileName;

        Workbook workbook = buildExcelWorkbook(queryCondition);
        try (FileOutputStream fos = new FileOutputStream(tempFilePath)) {
            workbook.write(fos);
        } finally {
            workbook.close();
        }

        File excelFile = new File(tempFilePath);
//        String obsFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8);
        String obsPath = OBS_PATH_PREFIX + fileName;
        task.setObsFileName(fileName);

        String obsUrl = HWOBSUtil.multipartUpload(OBS_BUCKET, obsPath, excelFile,
                SatRedisGlobalConstant.TELEMETRY_PARAM_EXPORT_TASK_TTL_SEC);

        FileUtil.del(new File(taskTempDir));

        if (obsUrl == null || obsUrl.isBlank()) {
            throw new RuntimeException("上传 OBS 失败，taskId=" + task.getTaskId());
        }
        return obsUrl;
    }

    /**
     * 内部数据查询方法（复用 queryForTable 核心逻辑，供 buildExcelWorkbook 逐日调用）
     */
    private List<Map<String, Object>> doQueryForTable(ParamDataQueryConditionDTO queryCondition) {
        Long[] paramIds = queryCondition.getParamIds();
        List<Long> algorithmParamIds = queryCondition.getAlgorithmParamIds();
        LocalDateTime[] searchTimeRange = queryCondition.getSearchTimeRange();
        TelemetryTypeEnum[] paramTypes = queryCondition.getParamTypes();
        TimeTypeEnum timeType = queryCondition.getTimeType();
        boolean showInstructionInfo = queryCondition.isShowInstructionInfo();
        boolean accurateSatelliteTime = queryCondition.isAccurateSatelliteTime();
        boolean isSatelliteTime = timeType.equals(TimeTypeEnum.SATELLITE_TIME);
        boolean showErrorSatelliteTimeData = queryCondition.isShowErrorSatelliteTimeData();
        final String timeLabel = isSatelliteTime ? "satelliteTime" : "insertTime";
        boolean showParamValue = queryCondition.isShowParamValue();

        List<Map<String, Object>> result = new ArrayList<>();

        if (paramIds != null && paramIds.length > 0) {
            List<BParamData> paramDatas = paramDataService.queryFromPackage(
                    paramIds, timeType, paramTypes, showErrorSatelliteTimeData,
                    searchTimeRange[0], searchTimeRange[1]);

            if (showInstructionInfo && CollectionUtil.isNotEmpty(paramDatas)) {
                Long satelliteId = queryCondition.getSatelliteId();
                LocalDateTime insLogStartTime = DateUtil.toLocalDateTime(paramDatas.getFirst().getSatelliteTime()).minusMinutes(10);
                LocalDateTime insLogEndTime = DateUtil.toLocalDateTime(paramDatas.getLast().getSatelliteTime()).plusMinutes(10);
                List<STelemetryPlanInstructionLog> instructionLogs =
                        instructionFeignService.queryInstructionLogs(satelliteId, insLogStartTime, insLogEndTime).getInfo();
                if (CollectionUtil.isNotEmpty(instructionLogs)) {
                    java.util.function.Function<STelemetryPlanInstructionLog, String> insLogGroupingFun;
                    if (isSatelliteTime) {
                        insLogGroupingFun = accurateSatelliteTime
                                ? e -> DateUtil.formatAccurately(e.getSatelliteTime())
                                : e -> DateUtil.formatByDefault(e.getSatelliteTime());
                    } else {
                        insLogGroupingFun = e -> DateUtil.formatAccurately(e.getInsertTime());
                    }
                    Map<String, List<STelemetryPlanInstructionLog>> timeInsLogsMap = instructionLogs
                            .stream()
                            .collect(Collectors.groupingBy(insLogGroupingFun, TreeMap::new,
                                    Collectors.collectingAndThen(Collectors.toList(), list -> {
                                        list.sort(Comparator.comparing(STelemetryPlanInstructionLog::getInsertTime));
                                        return list;
                                    })));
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
                            paramValueDetail.append(planInstruction.getDescription()).append(",")
                                    .append(insLog.getNewDesc()).append("<br/>");
                        }
                        bParamData.setParamValueDetail(paramValueDetail.toString());
                        paramDatas.add(bParamData);
                    }
                }
            }

            Map<String, List<BParamData>> timeBParamDataListMap;
            if (isSatelliteTime) {
                timeBParamDataListMap = paramDatas
                        .parallelStream()
                        .collect(Collectors.groupingBy(
                                accurateSatelliteTime
                                        ? e -> DateUtil.formatAccurately(e.getSatelliteTime())
                                        : e -> DateUtil.formatByDefault(e.getSatelliteTime()),
                                TreeMap::new, Collectors.toList()));
            } else {
                Map<Long, Map<Timestamp, AtomicInteger>> paramIdInsertTimeCounterMap = new HashMap<>();
                paramDatas.stream()
                        .sorted(Comparator.comparing(BParamData::getSatelliteTime))
                        .forEach(e -> {
                            Timestamp insertTime = e.getInsertTime();
                            Map<Timestamp, AtomicInteger> insertTimeCounter =
                                    paramIdInsertTimeCounterMap.computeIfAbsent(e.getParamId(), k -> new HashMap<>());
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

        if (CollectionUtil.isNotEmpty(algorithmParamIds)) {
            FindAlgorithmListDTO findAlgorithmListDTO = new FindAlgorithmListDTO();
            findAlgorithmListDTO.setSatelliteId(queryCondition.getSatelliteId());
            findAlgorithmListDTO.setTriggerTimingTypeList(Arrays.asList(
                    TriggerTimingTypeEnum.AFTER_OUTGOING, TriggerTimingTypeEnum.TIMING, TriggerTimingTypeEnum.TLE_UPDATE));
            findAlgorithmListDTO.setAlgorithmSatelliteIdList(algorithmParamIds);
            List<FindAlgorithmVo> algorithmList = algorithmSatelliteService.findAlgorithmList(findAlgorithmListDTO);
            List<FindAlgorithmVo> findAlgorithmVos = null;
            if (CollectionUtil.isNotEmpty(algorithmList)) {
                findAlgorithmVos = algorithmList.parallelStream()
                        .filter(e -> !AlgorithmTypeEnum.getOrbitAlgorithmTypeList().contains(e.getAlgorithmType()))
                        .collect(Collectors.toList());
            }

            List<BTelemetryPlan> retList = telemetryPlanService.lambdaQuery()
                    .eq(BTelemetryPlan::getSatelliteId, queryCondition.getSatelliteId())
                    .between(BTelemetryPlan::getScheduledStartTime, searchTimeRange[0], searchTimeRange[1])
                    .list();

            List<AlgorithmCalcDTO> algorithmCalcDTOS = null;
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

            List<BParamData> allAlgorithmResults = new ArrayList<>();

            if (CollectionUtil.isNotEmpty(algorithmCalcDTOS)) {
                List<BParamData> algorithmResults = algorithmSatelliteService.executeAlgorithmTasksWithResult(algorithmCalcDTOS);
                if (CollectionUtil.isNotEmpty(algorithmResults)) {
                    allAlgorithmResults.addAll(algorithmResults);
                }
            }

            if (CollectionUtil.isNotEmpty(algorithmList)) {
                List<FindAlgorithmVo> findAlgorithmTleVos = algorithmList.parallelStream()
                        .filter(e -> AlgorithmTypeEnum.getOrbitAlgorithmTypeList().contains(e.getAlgorithmType()))
                        .collect(Collectors.toList());
                if (CollectionUtil.isNotEmpty(findAlgorithmTleVos)) {
                    TleBatchQueryAlgorithmCalcDTO tleBatchQueryDTO = new TleBatchQueryAlgorithmCalcDTO();
                    tleBatchQueryDTO.setSatelliteId(queryCondition.getSatelliteId());
                    tleBatchQueryDTO.setStartTime(searchTimeRange[0]);
                    tleBatchQueryDTO.setEndTime(searchTimeRange[1]);
                    CommonResponse<List<OrbitEvolutionAnalysisDTO>> tleResp =
                            satSpaceDynamicsFeignService.tleAlgorithmCalc(tleBatchQueryDTO);
                    if (tleResp.isStatus()) {
                        List<OrbitEvolutionAnalysisDTO> tleData = tleResp.getInfo();
                        if (CollectionUtil.isNotEmpty(tleData)) {
                            tleData.forEach(dto ->
                                    findAlgorithmTleVos.forEach(algorithmVo -> {
                                        Double calcResult = AlgorithmTypeEnum.orbitParamExtractValue(
                                                algorithmVo.getAlgorithmType(), dto);
                                        if (calcResult != null) {
                                            allAlgorithmResults.add(ArgCalcBase.generateParamData(
                                                    algorithmVo, new BigDecimal(String.valueOf(calcResult)), dto.getTime()));
                                        }
                                    })
                            );
                        }
                    }
                }
            }

            if (CollectionUtil.isNotEmpty(allAlgorithmResults)) {
                Map<String, List<BParamData>> timeAlgDataMap;
                if (isSatelliteTime) {
                    timeAlgDataMap = allAlgorithmResults.stream()
                            .collect(Collectors.groupingBy(
                                    accurateSatelliteTime
                                            ? e -> DateUtil.formatAccurately(e.getSatelliteTime())
                                            : e -> DateUtil.formatByDefault(e.getSatelliteTime()),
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

        return result;
    }
}
