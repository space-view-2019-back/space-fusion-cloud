package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.dao.mapper.RAlgorithmSatelliteMapper;
import com.ht.cloud.factory.AlgorithmCalculatorFactory;
import com.ht.cloud.model.bo.algCalc.ParamMappingItem;
import com.ht.cloud.model.bo.algCalc.ParamMappingReflectUtil;
import com.ht.cloud.model.dto.algorithmCalc.AlgorithmCalcDTO;
import com.ht.cloud.model.dto.algorithmCalc.AlgorithmTimerJobParamDataDTO;
import com.ht.cloud.model.dto.algorithmCalc.FindAlgorithmListDTO;
import com.ht.cloud.model.dto.algorithmCalc.OrbitEvolutionAnalysisDTO;
import com.ht.cloud.model.dto.algorithmCalc.OutsideCallBackParamDataDTO;
import com.ht.cloud.model.dto.algorithmCalc.QueryAlgorithmPackageDTO;
import com.ht.cloud.model.entity.BAlgorithmCalcRecord;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.entity.RAlgorithmSatellite;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.model.enums.SatelliteExtTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmCalcTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.TriggerTimingTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.AlgorithmPackageVo;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import com.ht.cloud.service.IBAlgorithmCalcRecordService;
import com.ht.cloud.service.IBParamDataService;
import com.ht.cloud.service.IRAlgorithmSatelliteService;
import com.ht.cloud.thread.algCalc.ArgCalcBase;
import com.sf.api.dto.basic.SatelliteExtDTO;
import com.sf.api.feign.SatBasicFeignService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

/**
 * <p>
 * 算法关联卫星 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-03-01
 */
@Slf4j
@Service
public class RAlgorithmSatelliteServiceImpl extends ServiceImpl<RAlgorithmSatelliteMapper, RAlgorithmSatellite> implements IRAlgorithmSatelliteService {


    @Autowired
    private IBAlgorithmCalcRecordService algorithmCalcRecordService;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IBParamDataService paramDataService;

    @Autowired
    private SatBasicFeignService satBasicFeignService;

    @Override
    public CommonResponse<?> outsideCallBack(OutsideCallBackParamDataDTO dto) {
        FindAlgorithmListDTO findAlgorithmListDTO = new FindAlgorithmListDTO();
        findAlgorithmListDTO.setSatelliteId(dto.getSatelliteId());
        findAlgorithmListDTO.setTriggerTimingType(TriggerTimingTypeEnum.AFTER_OUTGOING);
        List<FindAlgorithmVo> algorithmList = baseMapper.findAlgorithmList(findAlgorithmListDTO);
        executeAlgorithmTasks(algorithmList, dto.getTelemetryActualStartTime(), dto.getTelemetryActualEndTime());
        return CommonResponse.success();
    }

    @Override
    public List<FindAlgorithmVo> findAlgorithmList(FindAlgorithmListDTO findAlgorithmListDTO) {
        return baseMapper.findAlgorithmList(findAlgorithmListDTO);
    }

    @Override
    public CommonResponse<List<AlgorithmPackageVo>> algorithmPackageList(QueryAlgorithmPackageDTO dto) {
        List<AlgorithmPackageVo> algorithmPackageList = baseMapper.algorithmPackageList(dto);
        return CommonResponse.success(algorithmPackageList);
    }

    @Override
    public CommonResponse<?> timerJobCalculate(AlgorithmTimerJobParamDataDTO dto) {
        List<Long> satelliteIdList = dto.getSatelliteIdList();
        if(CollectionUtil.isEmpty(satelliteIdList)){
            return CommonResponse.success();
        }
        satelliteIdList.forEach(satelliteId -> {
            FindAlgorithmListDTO findAlgorithmListDTO = new FindAlgorithmListDTO();
            findAlgorithmListDTO.setSatelliteId(satelliteId);
            findAlgorithmListDTO.setTriggerTimingType(TriggerTimingTypeEnum.TIMING);
            List<FindAlgorithmVo> algorithmList = baseMapper.findAlgorithmList(findAlgorithmListDTO);
            executeAlgorithmTasks(algorithmList,null,null);
        });
        return CommonResponse.success();
    }

    private void executeAlgorithmTasks(List<FindAlgorithmVo> algorithmList, LocalDateTime telemetryActualStartTime, LocalDateTime telemetryActualEndTime) {
        if (CollectionUtil.isEmpty(algorithmList)) {
            return;
        }
        List<AlgorithmCalcDTO> calcDTOList = new ArrayList<>();
        for (FindAlgorithmVo vo : algorithmList) {
            if (AlgorithmCalculatorFactory.supports(vo.getAlgorithmType())) {
                AlgorithmCalcDTO calcDTO = new AlgorithmCalcDTO();
                calcDTO.setAlgorithmVo(vo);
                calcDTO.setAlgorithmCalcType(AlgorithmCalcTypeEnum.NORMAL);
                calcDTO.setTelemetryActualStartTime(telemetryActualStartTime);
                calcDTO.setTelemetryActualEndTime(telemetryActualEndTime);
                calcDTOList.add(calcDTO);
            }
        }
        // 批量加载太敏安装矩阵配置并注入 DTO
        batchLoadSunSensorMatrix(calcDTOList);
        for (AlgorithmCalcDTO calcDTO : calcDTOList) {
            VirtualThreadExecutorSingleton.getInstance().execute(() -> AlgorithmCalculatorFactory.create(calcDTO).runCalc());
        }
    }

    @Override
    public List<BParamData> executeAlgorithmTasksWithResult(List<AlgorithmCalcDTO> calcDTOList) {
        if (CollectionUtil.isEmpty(calcDTOList)) {
            return Collections.emptyList();
        }

        // QUERY_BATCH 模式：按算法分组，一次性查库后切分数据赋值给每个 DTO，避免 N 次重复查库
        batchPreloadParamData(calcDTOList);

        // 批量加载太敏安装矩阵配置并注入 DTO
        batchLoadSunSensorMatrix(calcDTOList);

        // QUERY_BATCH 模式：调用算法前校验太敏诊断类算法是否关联了安装矩阵，未关联直接抛 InvalidParamException
        validateSunSensorMatrixForQueryBatch(calcDTOList);

        List<Future<List<BParamData>>> futures = calcDTOList.stream()
                .filter(dto -> dto.getAlgorithmVo() != null
                        && AlgorithmCalculatorFactory.supports(dto.getAlgorithmVo().getAlgorithmType()))
                .map(dto -> VirtualThreadExecutorSingleton.getInstance()
                        .submit(() -> AlgorithmCalculatorFactory.create(dto).runCalc()))
                .toList();

        List<BParamData> resultList = new ArrayList<>(futures.size());
        for (Future<List<BParamData>> future : futures) {
            try {
                List<BParamData> result = future.get();
                if (result != null && !result.isEmpty()) {
                    resultList.addAll(result);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("算法计算线程被中断", e);
            } catch (ExecutionException e) {
                log.error("算法计算任务执行异常", e.getCause());
            }
        }
        return resultList;
    }

    /**
     * 针对 QUERY_BATCH 类型的 DTO，按 algorithmSatelliteId 分组，每组只查一次库，
     * 然后按各 DTO 自身的时间窗口切分数据后写入 preloadedParamData，
     * 后续算法计算线程可直接使用而无需重复查库。
     * <p>
     * 批量查询时间窗口：同组内最早的 paramStartTime ~ 最晚的 paramEndTime。
     * 时间范围已由上游（ParamDataController#queryForTable）按算法需要切分好，无需额外偏移。
     */
    private void batchPreloadParamData(List<AlgorithmCalcDTO> calcDTOList) {
        List<AlgorithmCalcDTO> batchList = calcDTOList.stream()
                .filter(dto -> AlgorithmCalcTypeEnum.QUERY_BATCH.equals(dto.getAlgorithmCalcType()))
                .filter(dto -> dto.getAlgorithmVo() != null
                        && dto.getParamStartTime() != null && dto.getParamEndTime() != null)
                .toList();

        if (CollectionUtil.isEmpty(batchList)) {
            return;
        }

        // 按 algorithmSatelliteId 分组：同一算法-卫星绑定关系共享相同的参数编码
        Map<Long, List<AlgorithmCalcDTO>> groupByAlgorithm = batchList.stream()
                .collect(Collectors.groupingBy(dto -> dto.getAlgorithmVo().getAlgorithmSatelliteId()));

        for (Map.Entry<Long, List<AlgorithmCalcDTO>> entry : groupByAlgorithm.entrySet()) {
            List<AlgorithmCalcDTO> group = entry.getValue();

            // 取组内最早的 paramStartTime 和最晚的 paramEndTime 作为一次性批量查询范围
            LocalDateTime batchStart = group.stream()
                    .map(AlgorithmCalcDTO::getParamStartTime)
                    .min(LocalDateTime::compareTo)
                    .orElse(null);
            LocalDateTime batchEnd = group.stream()
                    .map(AlgorithmCalcDTO::getParamEndTime)
                    .max(LocalDateTime::compareTo)
                    .orElse(null);

            if (batchStart == null || batchEnd == null) {
                continue;
            }

            // 同一 algorithmSatelliteId 的所有 DTO 使用同一套参数编码，取第一个解析即可
            FindAlgorithmVo sampleVo = group.get(0).getAlgorithmVo();
            List<ParamMappingItem> mappingItems = ParamMappingReflectUtil.parseMapping(sampleVo.getParamMapping());
            Long[] paramIds = ParamMappingReflectUtil.resolveParamIds(mappingItems, sampleVo.getSatelliteId());

            // 一次性查询整个批次所需的完整时间段
            List<BParamData> allData = paramDataService.queryFromPackage(
                    paramIds,
                    TimeTypeEnum.SATELLITE_TIME,
                    new TelemetryTypeEnum[]{TelemetryTypeEnum.REALTIME},
                    false,
                    batchStart, batchEnd);

            if (CollectionUtil.isEmpty(allData)) {
                log.warn("QUERY_BATCH 预加载数据为空，算法[{}] algorithmSatelliteId[{}]，时间范围[{} ~ {}]",
                        sampleVo.getAlgorithmType(), entry.getKey(), batchStart, batchEnd);
                continue;
            }

            // 为每个 DTO 按其时间窗口切分数据并分组，与 ArgCalcBase.getParamData() 的分组逻辑保持一致
            for (AlgorithmCalcDTO dto : group) {
                LocalDateTime sliceStart = dto.getParamStartTime();
                LocalDateTime sliceEnd = dto.getParamEndTime();

                Map<String, List<BParamData>> slicedData = allData.stream()
                        .filter(d -> {
                            LocalDateTime t = d.getSatelliteTime().toLocalDateTime();
                            return !t.isBefore(sliceStart) && !t.isAfter(sliceEnd);
                        })
                        .collect(Collectors.groupingBy(
                                item -> DateUtil.formatByDefault(item.getSatelliteTime())));

                dto.setPreloadedParamData(slicedData);
            }
        }
    }

    /**
     * 批量加载太敏安装矩阵配置(卫星扩展表 b_satellite_ext, type=SUN_SENSOR_MATRIX)并注入到对应算法 DTO。
     * <p>
     * 仅对太敏诊断类算法(SUN_SENSOR_*)生效：按这些 DTO 的 satelliteId 去重后通过 sat-basic Feign 一次性批量查询，
     * 解析 value_json 得到 3x3 矩阵，写入 dto.sunSensorMatrix。
     * 未查到配置的 DTO 不设置该字段，算法 SunSensorCrossDiagnosisCalculator 将拦截：
     * 页面调用(NORMAL)写入过程数据"安装矩阵不存在"并记结果 99；回调/定时(QUERY_BATCH)直接不计算、返回 99。
     */
    private void batchLoadSunSensorMatrix(List<AlgorithmCalcDTO> calcDTOList) {
        List<AlgorithmCalcDTO> sunSensorDtoList = calcDTOList.stream()
                .filter(dto -> dto.getAlgorithmVo() != null
                        && dto.getAlgorithmVo().getSatelliteId() != null
                        && AlgorithmTypeEnum.getSunSensorAlgorithmTypeList().contains(dto.getAlgorithmVo().getAlgorithmType()))
                .toList();
        if (CollectionUtil.isEmpty(sunSensorDtoList)) {
            return;
        }
        List<Long> satelliteIds = sunSensorDtoList.stream()
                .map(dto -> dto.getAlgorithmVo().getSatelliteId())
                .distinct()
                .collect(Collectors.toList());
        CommonResponse<List<SatelliteExtDTO>> resp;
        try {
            resp = satBasicFeignService.listBySatelliteIdsAndType(satelliteIds, SatelliteExtTypeEnum.SUN_SENSOR_MATRIX.getCode());
        } catch (Exception e) {
            log.error("调用 sat-basic 批量查询太敏安装矩阵失败，涉及的卫星id：{}", satelliteIds, e);
            return;
        }
        if (resp == null || !resp.isStatus() || CollectionUtil.isEmpty(resp.getInfo())) {
            log.warn("未查询到太敏安装矩阵配置，涉及的卫星id：{}", satelliteIds);
            return;
        }
        Map<Long, double[][]> matrixMap = new HashMap<>(resp.getInfo().size());
        for (SatelliteExtDTO ext : resp.getInfo()) {
            double[][] matrix = parseSunSensorMatrix(ext.getValueJson());
            if (matrix != null) {
                matrixMap.put(ext.getSatelliteId(), matrix);
            } else {
                log.warn("太敏安装矩阵配置解析失败，已跳过：satelliteId={}, valueJson={}", ext.getSatelliteId(), ext.getValueJson());
            }
        }
        if (matrixMap.isEmpty()) {
            return;
        }
        for (AlgorithmCalcDTO dto : sunSensorDtoList) {
            double[][] matrix = matrixMap.get(dto.getAlgorithmVo().getSatelliteId());
            if (matrix != null) {
                dto.setSunSensorMatrix(matrix);
            }
        }
    }

    /**
     * QUERY_BATCH 模式下调用算法前校验太敏诊断类算法是否关联了太敏安装矩阵。
     * <p>
     * 未关联(数据库 b_satellite_ext 未配置该卫星的 SUN_SENSOR_MATRIX)的 DTO 直接抛
     * {@link InvalidParamException}，不进入算法计算。
     * </p>
     */
    private void validateSunSensorMatrixForQueryBatch(List<AlgorithmCalcDTO> calcDTOList) {
        List<AlgorithmCalcDTO> missingList = calcDTOList.stream()
                .filter(dto -> AlgorithmCalcTypeEnum.QUERY_BATCH.equals(dto.getAlgorithmCalcType()))
                .filter(dto -> dto.getAlgorithmVo() != null
                        && AlgorithmTypeEnum.getSunSensorAlgorithmTypeList().contains(dto.getAlgorithmVo().getAlgorithmType()))
                .filter(dto -> dto.getSunSensorMatrix() == null)
                .toList();
        if (CollectionUtil.isNotEmpty(missingList)) {
            String missingSatNames = missingList.stream()
                    .map(dto -> CacheManager.getBSatelliteCnName(dto.getAlgorithmVo().getSatelliteId()))
                    .distinct()
                    .collect(Collectors.joining(","));
            throw new InvalidParamException("卫星[" + missingSatNames + "]未配置太敏安装矩阵，无法进行太敏诊断计算");
        }
    }

    /**
     * 将 value_json 解析为 3x3 double 矩阵，解析失败或维度非 3 返回 null
     */
    private double[][] parseSunSensorMatrix(String valueJson) {
        if (valueJson == null || valueJson.isBlank()) {
            return null;
        }
        try {
            double[][] matrix = JacksonUtil.parseObject(valueJson, double[][].class);
            if (matrix == null || matrix.length != 3
                    || matrix[0] == null || matrix[0].length != 3
                    || matrix[1] == null || matrix[1].length != 3
                    || matrix[2] == null || matrix[2].length != 3) {
                return null;
            }
            return matrix;
        } catch (Exception e) {
            log.error("太敏安装矩阵 JSON 解析异常：{}", valueJson, e);
            return null;
        }
    }

    @Override
    public CommonResponse<?> tleUpdateCallBack(List<OrbitEvolutionAnalysisDTO> dtoList) {
        if(CollectionUtil.isNotEmpty(dtoList)){
            dtoList.forEach(dto -> {
                FindAlgorithmListDTO findAlgorithmListDTO = new FindAlgorithmListDTO();
                findAlgorithmListDTO.setSatelliteId(dto.getSatelliteId());
                findAlgorithmListDTO.setTriggerTimingTypeList(Arrays.asList(TriggerTimingTypeEnum.TLE_UPDATE, TriggerTimingTypeEnum.TIMING_TLE));
                List<FindAlgorithmVo> algorithmList = baseMapper.findAlgorithmList(findAlgorithmListDTO);
                if(CollectionUtil.isNotEmpty(algorithmList)){
                    Map<String, String> hashParamDataMap = new HashMap<>();
                    algorithmList.forEach(algorithmVo -> {
                        Double calcResult = AlgorithmTypeEnum.orbitParamExtractValue(algorithmVo.getAlgorithmType(), dto);
                        if (calcResult == null) {
                            return;
                        }
                        BAlgorithmCalcRecord algorithmCalcRecord = new BAlgorithmCalcRecord();
                        algorithmCalcRecord.setCalcResult(new BigDecimal(calcResult));
//                        algorithmCalcRecord.setCalcProcessData(calcProcessBuilder.toString());
                        algorithmCalcRecord.setAlgorithmId(algorithmVo.getAlgorithmId());
                        algorithmCalcRecord.setSatelliteId(algorithmVo.getSatelliteId());
                        algorithmCalcRecord.setAlgorithmType(algorithmVo.getAlgorithmType());
                        algorithmCalcRecord.setCreateTime(dto.getTime());
                        algorithmCalcRecord.setCalcDate(dto.getTime().toLocalDate());
                        algorithmCalcRecord.setAlgorithmSatelliteId(algorithmVo.getAlgorithmSatelliteId());
                        boolean save = this.algorithmCalcRecordService.save(algorithmCalcRecord);
                        if(!save){
                            log.error("保存算法计算结果失败algorithmSatelliteId：{}", algorithmVo.getAlgorithmSatelliteId());
                        }
                        BParamData calcParamData = ArgCalcBase.generateParamData(algorithmVo, new BigDecimal(String.valueOf(calcResult)), dto.getTime());
                        hashParamDataMap.put(String.valueOf(algorithmVo.getAlgorithmSatelliteId()), JacksonUtil.toJsonString(calcParamData));
                        // 推送给实时
                        try {
                            ArgCalcBase.pushMessage(calcParamData, String.valueOf(algorithmVo.getAlgorithmSatelliteId()), dto.getTime());
                        } catch (Exception e) {
                            log.error("推送实时数据失败algorithmSatelliteId：{}", algorithmVo.getAlgorithmSatelliteId());
                            log.error("推送实时数据失败", e);
                        }
                    });
                    if(CollectionUtil.isNotEmpty(hashParamDataMap)){
                        redisService.hSetAll(SatRedisGlobalConstant.HASH_SMC_ALGORITHM_CALC_PARAM, hashParamDataMap);
                    }
                }

            });
        }
        return CommonResponse.success();
    }
}
