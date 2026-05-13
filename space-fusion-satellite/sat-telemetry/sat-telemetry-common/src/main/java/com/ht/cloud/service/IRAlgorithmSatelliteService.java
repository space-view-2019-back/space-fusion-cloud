package com.ht.cloud.service;

import com.ht.cloud.model.dto.algorithmCalc.AlgorithmCalcDTO;
import com.ht.cloud.model.dto.algorithmCalc.AlgorithmTimerJobParamDataDTO;
import com.ht.cloud.model.dto.algorithmCalc.FindAlgorithmListDTO;
import com.ht.cloud.model.dto.algorithmCalc.OrbitEvolutionAnalysisDTO;
import com.ht.cloud.model.dto.algorithmCalc.OutsideCallBackParamDataDTO;
import com.ht.cloud.model.dto.algorithmCalc.QueryAlgorithmPackageDTO;
import com.ht.cloud.model.entity.BParamData;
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

    CommonResponse<List<AlgorithmPackageVo>> algorithmPackageList(QueryAlgorithmPackageDTO dto);

    CommonResponse<?> timerJobCalculate(AlgorithmTimerJobParamDataDTO dto);

    /**
     * 并发执行算法计算任务，收集并返回每个任务的计算结果
     *
     * @param calcDTOList 算法计算入参列表，每个元素需包含有效的 algorithmVo
     * @return 所有任务成功执行后返回的 BParamData 列表
     */
    List<BParamData> executeAlgorithmTasksWithResult(List<AlgorithmCalcDTO> calcDTOList);

    CommonResponse<?> tleUpdateCallBack(List<OrbitEvolutionAnalysisDTO> dtoList);
}
