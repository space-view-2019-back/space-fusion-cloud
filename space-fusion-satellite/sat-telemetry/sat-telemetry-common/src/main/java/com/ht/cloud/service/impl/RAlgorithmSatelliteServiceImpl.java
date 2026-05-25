package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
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
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmCalcTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.TriggerTimingTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.AlgorithmPackageVo;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import com.ht.cloud.service.IBAlgorithmCalcRecordService;
import com.ht.cloud.service.IBParamDataService;
import com.ht.cloud.service.IRAlgorithmSatelliteService;
import com.ht.cloud.thread.algCalc.ArgCalcBase;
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
        for (FindAlgorithmVo vo : algorithmList) {
            if (AlgorithmCalculatorFactory.supports(vo.getAlgorithmType())) {
                VirtualThreadExecutorSingleton.getInstance().execute(()-> {
                        AlgorithmCalcDTO calcDTO = new AlgorithmCalcDTO();
                        calcDTO.setAlgorithmVo(vo);
                        calcDTO.setAlgorithmCalcType(AlgorithmCalcTypeEnum.NORMAL);
                        calcDTO.setTelemetryActualStartTime(telemetryActualStartTime);
                        calcDTO.setTelemetryActualEndTime(telemetryActualEndTime);
                        AlgorithmCalculatorFactory.create(calcDTO).runCalc();
                });
            }
        }
    }

    @Override
    public List<BParamData> executeAlgorithmTasksWithResult(List<AlgorithmCalcDTO> calcDTOList) {
        if (CollectionUtil.isEmpty(calcDTOList)) {
            return Collections.emptyList();
        }

        // QUERY_BATCH 模式：按算法分组，一次性查库后切分数据赋值给每个 DTO，避免 N 次重复查库
        batchPreloadParamData(calcDTOList);

        List<Future<BParamData>> futures = calcDTOList.stream()
                .filter(dto -> dto.getAlgorithmVo() != null
                        && AlgorithmCalculatorFactory.supports(dto.getAlgorithmVo().getAlgorithmType()))
                .map(dto -> VirtualThreadExecutorSingleton.getInstance()
                        .submit(() -> AlgorithmCalculatorFactory.create(dto).runCalc()))
                .toList();

        List<BParamData> resultList = new ArrayList<>(futures.size());
        for (Future<BParamData> future : futures) {
            try {
                BParamData result = future.get();
                if (result != null) {
                    resultList.add(result);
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
