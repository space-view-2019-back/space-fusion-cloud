package com.sf.quality.dao.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.quality.model.dto.planExecution.QueryBWaveProcessPlanExecutionPageDTO;
import com.sf.quality.model.dto.stat.QualityConfirmModelImplementationStatDTO;
import com.sf.quality.model.dto.stat.QualityConfirmModelStatDTO;
import com.sf.quality.model.dto.stat.QualityConfirmOnlineModelStatDTO;
import com.sf.quality.model.dto.stat.QualityConfirmToBeCheckStatDTO;
import com.sf.quality.model.entity.BWaveProcessPlanExecution;
import com.sf.quality.model.vo.BWaveProcessPlanExecutionPageVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.quality.model.vo.stat.QualityConfirmModelImplementationStatOriginDataVO;
import com.sf.quality.model.vo.stat.QualityConfirmModelStatOriginDataVO;
import com.sf.quality.model.vo.stat.QualityConfirmOnlineModelStatVO;
import com.sf.quality.model.vo.stat.QualityConfirmToBeCheckStatOriginDataVO;

import java.util.List;

/**
 * <p>
 * 流程策划执行实例表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-11-04
 */
public interface BWaveProcessPlanExecutionMapper extends BaseMapper<BWaveProcessPlanExecution> {

    /**
     * 分页查询流程策划执行实例列表
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    IPage<BWaveProcessPlanExecutionPageVO> queryProcessPlanExecutionPage(QueryBWaveProcessPlanExecutionPageDTO queryDTO);

    List<QualityConfirmOnlineModelStatVO> onlineModelStat(QualityConfirmOnlineModelStatDTO dto);

    List<QualityConfirmModelStatOriginDataVO> modelStat(QualityConfirmModelStatDTO dto);

    List<QualityConfirmToBeCheckStatOriginDataVO> toBeCheckStat(QualityConfirmToBeCheckStatDTO dto);

    List<QualityConfirmModelImplementationStatOriginDataVO> modelImplementationStat(QualityConfirmModelImplementationStatDTO dto);
}
