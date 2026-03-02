package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.model.dto.algorithmCalc.FindAlgorithmListDTO;
import com.ht.cloud.model.dto.algorithmCalc.OutsideCallBackParamDataDTO;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.RAlgorithmSatellite;
import com.ht.cloud.dao.mapper.RAlgorithmSatelliteMapper;
import com.ht.cloud.model.entity.SAlgorithm;
import com.ht.cloud.model.enums.AlgorithmTypeEnum;
import com.ht.cloud.model.enums.algorithmCalc.TriggerTimingTypeEnum;
import com.ht.cloud.service.IBAlgorithmCalcRecordService;
import com.ht.cloud.service.IBParamDataService;
import com.ht.cloud.service.IBParamService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IRAlgorithmSatelliteService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.thread.algorithmCalculator.BatteryVoltageCalculatorThread;
import com.ht.cloud.thread.algorithmCalculator.SatelliteEnergyCalculatorThread;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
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
        List<SAlgorithm> algorithmList = baseMapper.findAlgorithmList(findAlgorithmListDTO);
        if(CollectionUtil.isNotEmpty(algorithmList)){
            for(SAlgorithm algorithm : algorithmList){
                if(AlgorithmTypeEnum.BATTERY_VOLTAGE.equals(algorithm.getAlgorithmType())){
//                    new BatteryVoltageCalculatorThread(algorithm, dto.getSatelliteId()).run();
                    VirtualThreadExecutorSingleton.getInstance().execute(new BatteryVoltageCalculatorThread(algorithm, dto.getSatelliteId()));
                } else if(AlgorithmTypeEnum.SATELLITE_ENERGY.equals(algorithm.getAlgorithmType())){
//                    new SatelliteEnergyCalculatorThread(algorithm, dto.getSatelliteId()).run();
                    VirtualThreadExecutorSingleton.getInstance().execute(new SatelliteEnergyCalculatorThread(algorithm, dto.getSatelliteId()));
                }
            }
        }
        return CommonResponse.success();
    }
}
