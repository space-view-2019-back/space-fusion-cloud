package com.sf.quality.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.core.model.bo.CommonResponse;
import com.sf.quality.model.dto.planExecution.QueryWaveProcessPlanExecutionNodeDataDTO;
import com.sf.quality.model.entity.BWaveProcessPlanExecutionNode;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.quality.model.vo.WaveProcessPlanExecutionNodeDataPageVO;

/**
 * <p>
 * 流程计划执行节点表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-11-04
 */
public interface IBWaveProcessPlanExecutionNodeService extends IService<BWaveProcessPlanExecutionNode> {

    CommonResponse<Page<WaveProcessPlanExecutionNodeDataPageVO>> selectPageData(QueryWaveProcessPlanExecutionNodeDataDTO dto);
}
