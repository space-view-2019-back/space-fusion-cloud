package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BAlgorithmCalcRecordMapper;
import com.ht.cloud.model.entity.BAlgorithmCalcRecord;
import com.ht.cloud.model.vo.algorithmCalc.AlgorithmCalcRecordTableVO;
import com.ht.cloud.model.vo.algorithmCalc.BAlgorithmCalcRecordVO;
import com.ht.cloud.service.IBAlgorithmCalcRecordService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 算法计算结果记录表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-03-01
 */
@Service
public class BAlgorithmCalcRecordServiceImpl extends ServiceImpl<BAlgorithmCalcRecordMapper, BAlgorithmCalcRecord> implements IBAlgorithmCalcRecordService {

    @Override
    public List<BAlgorithmCalcRecordVO> queryForEcharts(List<Long> paramIds, LocalDateTime startTime, LocalDateTime endTime) {
        return baseMapper.queryForEcharts(paramIds, startTime, endTime);
    }

    @Override
    public List<AlgorithmCalcRecordTableVO> queryForTable(List<Long> paramIds, LocalDateTime startTime, LocalDateTime endTime) {
        return baseMapper.queryForTable(paramIds, startTime, endTime);
    }
}
