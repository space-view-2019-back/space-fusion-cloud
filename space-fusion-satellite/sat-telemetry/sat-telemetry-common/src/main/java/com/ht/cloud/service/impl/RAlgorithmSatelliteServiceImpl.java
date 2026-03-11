package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.dto.algorithmCalc.AlgorithmTimerJobParamDataDTO;
import com.ht.cloud.model.dto.algorithmCalc.FindAlgorithmListDTO;
import com.ht.cloud.model.dto.algorithmCalc.OutsideCallBackParamDataDTO;
import com.ht.cloud.model.entity.RAlgorithmSatellite;
import com.ht.cloud.dao.mapper.RAlgorithmSatelliteMapper;
import com.ht.cloud.model.enums.algorithmCalc.AlgorithmTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.TriggerTimingTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.AlgorithmPackageVo;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import com.ht.cloud.service.IBAlgorithmCalcRecordService;
import com.ht.cloud.service.IBParamDataService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IRAlgorithmSatelliteService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.thread.algorithmCalculator.AlgorithmCalculatorFactory;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 算法关联卫星 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-03-01
 */
@Service
public class RAlgorithmSatelliteServiceImpl extends ServiceImpl<RAlgorithmSatelliteMapper, RAlgorithmSatellite> implements IRAlgorithmSatelliteService {

    @Autowired
    private IBAlgorithmCalcRecordService algorithmCalcRecordService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBParamDataService paramDataService;



    @Override
    public CommonResponse<?> outsideCallBack(OutsideCallBackParamDataDTO dto) {
        FindAlgorithmListDTO findAlgorithmListDTO = new FindAlgorithmListDTO();
        findAlgorithmListDTO.setSatelliteId(dto.getSatelliteId());
        findAlgorithmListDTO.setTriggerTimingType(TriggerTimingTypeEnum.AFTER_OUTGOING);
        List<FindAlgorithmVo> algorithmList = baseMapper.findAlgorithmList(findAlgorithmListDTO);
        executeAlgorithmTasks(algorithmList, dto.getSatelliteId());
        return CommonResponse.success();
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
            executeAlgorithmTasks(algorithmList, satelliteId);
        });
        return CommonResponse.success();
    }

    private void executeAlgorithmTasks(List<FindAlgorithmVo> algorithmList, Long satelliteId) {
        if (CollectionUtil.isEmpty(algorithmList)) {
            return;
        }
        for (FindAlgorithmVo vo : algorithmList) {
            if(!AlgorithmTypeEnum.SATELLITE_ENERGY_AVERAGE.equals(vo.getAlgorithmType())){
                return;
            }
            if (AlgorithmCalculatorFactory.supports(vo.getAlgorithmType())) {
                /*VirtualThreadExecutorSingleton.getInstance().execute(
                        AlgorithmCalculatorFactory.create(vo.getAlgorithmType(), vo, satelliteId)
                );*/
                AlgorithmCalculatorFactory.create(vo.getAlgorithmType(), vo, satelliteId).run();
            }
        }
    }
}
