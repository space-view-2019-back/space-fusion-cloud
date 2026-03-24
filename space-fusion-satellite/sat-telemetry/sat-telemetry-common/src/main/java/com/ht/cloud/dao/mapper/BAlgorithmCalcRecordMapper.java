package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BAlgorithmCalcRecord;
import com.ht.cloud.model.vo.algorithmCalc.AlgorithmCalcRecordTableVO;
import com.ht.cloud.model.vo.algorithmCalc.BAlgorithmCalcRecordVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 算法计算结果记录表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2026-03-01
 */
public interface BAlgorithmCalcRecordMapper extends BaseMapper<BAlgorithmCalcRecord> {

    List<BAlgorithmCalcRecordVO> queryForEcharts(@Param("paramIds") List<Long> paramIds,
                                                 @Param("startTime") LocalDateTime startTime,
                                                 @Param("endTime") LocalDateTime endTime);

    List<AlgorithmCalcRecordTableVO> queryForTable(@Param("paramIds") List<Long> paramIds,
                                                   @Param("startTime") LocalDateTime startTime,
                                                   @Param("endTime") LocalDateTime endTime);
}
