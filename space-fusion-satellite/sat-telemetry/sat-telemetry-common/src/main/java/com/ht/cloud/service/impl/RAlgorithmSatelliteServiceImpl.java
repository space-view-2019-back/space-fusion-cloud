package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.dao.mapper.RAlgorithmSatelliteMapper;
import com.ht.cloud.factory.AlgorithmCalculatorFactory;
import com.ht.cloud.model.dto.algorithmCalc.AlgorithmCalcDTO;
import com.ht.cloud.model.dto.algorithmCalc.AlgorithmTimerJobParamDataDTO;
import com.ht.cloud.model.dto.algorithmCalc.FindAlgorithmListDTO;
import com.ht.cloud.model.dto.algorithmCalc.OrbitEvolutionAnalysisDTO;
import com.ht.cloud.model.dto.algorithmCalc.OutsideCallBackParamDataDTO;
import com.ht.cloud.model.entity.BAlgorithmCalcRecord;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.entity.RAlgorithmSatellite;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmCalcTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.TriggerTimingTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.AlgorithmPackageVo;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import com.ht.cloud.service.IBAlgorithmCalcRecordService;
import com.ht.cloud.service.IRAlgorithmSatelliteService;
import com.ht.cloud.thread.algCalc.ArgCalcBase;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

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

    @Override
    public CommonResponse<?> outsideCallBack(OutsideCallBackParamDataDTO dto) {
        FindAlgorithmListDTO findAlgorithmListDTO = new FindAlgorithmListDTO();
        findAlgorithmListDTO.setSatelliteId(dto.getSatelliteId());
        findAlgorithmListDTO.setTriggerTimingType(TriggerTimingTypeEnum.AFTER_OUTGOING);
        List<FindAlgorithmVo> algorithmList = baseMapper.findAlgorithmList(findAlgorithmListDTO);
        executeAlgorithmTasks(algorithmList);
        return CommonResponse.success();
    }

    @Override
    public List<FindAlgorithmVo> findAlgorithmList(FindAlgorithmListDTO findAlgorithmListDTO) {
        return baseMapper.findAlgorithmList(findAlgorithmListDTO);
    }

    @Override
    public CommonResponse<List<AlgorithmPackageVo>> algorithmPackageList(Long satelliteId) {
        List<AlgorithmPackageVo> algorithmPackageList = baseMapper.algorithmPackageList(satelliteId);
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
            executeAlgorithmTasks(algorithmList);
        });
        return CommonResponse.success();
    }

    private void executeAlgorithmTasks(List<FindAlgorithmVo> algorithmList) {
        if (CollectionUtil.isEmpty(algorithmList)) {
            return;
        }
        for (FindAlgorithmVo vo : algorithmList) {
            if (AlgorithmCalculatorFactory.supports(vo.getAlgorithmType())) {
                VirtualThreadExecutorSingleton.getInstance().execute(()-> {
                        AlgorithmCalcDTO calcDTO = new AlgorithmCalcDTO();
                        calcDTO.setAlgorithmVo(vo);
                        calcDTO.setAlgorithmCalcType(AlgorithmCalcTypeEnum.NORMAL);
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

    @Override
    public CommonResponse<?> tleUpdateCallBack(List<OrbitEvolutionAnalysisDTO> dtoList) {
        if(CollectionUtil.isNotEmpty(dtoList)){
            dtoList.forEach(dto -> {
                FindAlgorithmListDTO findAlgorithmListDTO = new FindAlgorithmListDTO();
                findAlgorithmListDTO.setSatelliteId(dto.getSatelliteId());
                findAlgorithmListDTO.setTriggerTimingType(TriggerTimingTypeEnum.TLE_UPDATE);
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
