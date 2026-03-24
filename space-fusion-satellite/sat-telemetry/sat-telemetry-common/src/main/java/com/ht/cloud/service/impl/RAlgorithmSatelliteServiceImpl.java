package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.RAlgorithmSatelliteMapper;
import com.ht.cloud.factory.AlgorithmCalculatorFactory;
import com.ht.cloud.model.dto.algorithmCalc.AlgorithmTimerJobParamDataDTO;
import com.ht.cloud.model.dto.algorithmCalc.FindAlgorithmListDTO;
import com.ht.cloud.model.dto.algorithmCalc.OutsideCallBackParamDataDTO;
import com.ht.cloud.model.entity.RAlgorithmSatellite;
import com.ht.cloud.model.enums.algorithmCalc.TriggerTimingTypeEnum;
import com.ht.cloud.model.vo.algorithmCalc.AlgorithmPackageVo;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import com.ht.cloud.service.IRAlgorithmSatelliteService;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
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
                VirtualThreadExecutorSingleton.getInstance().execute(()->
                    AlgorithmCalculatorFactory.create(vo).runCalc()
                );
            }
        }
    }
}
