package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BAlgorithmCalcRecord;
import com.ht.cloud.model.vo.algorithmCalc.AlgorithmCalcRecordTableVO;
import com.ht.cloud.model.vo.algorithmCalc.BAlgorithmCalcRecordVO;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 算法计算结果记录表 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-03-01
 */
public interface IBAlgorithmCalcRecordService extends IService<BAlgorithmCalcRecord> {

    List<BAlgorithmCalcRecordVO> queryForEcharts(List<Long> paramIds, LocalDateTime startTime, LocalDateTime endTime);

    List<AlgorithmCalcRecordTableVO> queryForTable(List<Long> paramIds, LocalDateTime startTime, LocalDateTime endTime);
}
