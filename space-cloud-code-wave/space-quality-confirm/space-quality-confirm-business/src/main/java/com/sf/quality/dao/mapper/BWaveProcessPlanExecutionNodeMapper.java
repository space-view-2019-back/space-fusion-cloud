package com.sf.quality.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.quality.model.dto.planExecution.QueryWaveProcessPlanExecutionNodeDataDTO;
import com.sf.quality.model.entity.BWaveProcessPlanExecutionNode;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.quality.model.vo.WaveProcessPlanExecutionNodeDataPageVO;

/**
 * <p>
 * 流程计划执行节点表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-11-04
 */
public interface BWaveProcessPlanExecutionNodeMapper extends BaseMapper<BWaveProcessPlanExecutionNode> {
    Page<WaveProcessPlanExecutionNodeDataPageVO> selectPageData(QueryWaveProcessPlanExecutionNodeDataDTO dto);
}
