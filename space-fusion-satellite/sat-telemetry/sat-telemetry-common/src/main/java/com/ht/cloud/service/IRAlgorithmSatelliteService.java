package com.ht.cloud.service;

import com.ht.cloud.model.dto.algorithmCalc.AlgorithmTimerJobParamDataDTO;
import com.ht.cloud.model.dto.algorithmCalc.FindAlgorithmListDTO;
import com.ht.cloud.model.dto.algorithmCalc.OutsideCallBackParamDataDTO;
import com.ht.cloud.model.entity.RAlgorithmSatellite;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.vo.algorithmCalc.AlgorithmPackageVo;
import com.ht.cloud.model.vo.algorithmCalc.FindAlgorithmVo;
import com.sf.core.model.bo.CommonResponse;

import java.util.List;

/**
 * <p>
 * 算法关联卫星 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-03-01
 */
public interface IRAlgorithmSatelliteService extends IService<RAlgorithmSatellite> {

    CommonResponse<?> outsideCallBack(OutsideCallBackParamDataDTO dto);

    List<FindAlgorithmVo> findAlgorithmList(FindAlgorithmListDTO findAlgorithmListDTO);

    CommonResponse<List<AlgorithmPackageVo>> algorithmPackageList(Long satelliteId);

    CommonResponse<?> timerJobCalculate(AlgorithmTimerJobParamDataDTO dto);
}
