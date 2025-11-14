package com.sf.quality.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.quality.model.dto.processPlan.ProcessPlanQueryDTO;
import com.sf.quality.model.entity.BWaveProcessPlanDefinition;
import com.sf.quality.model.vo.ProcessPlanDefinitionVO;
import com.sf.quality.model.vo.ProcessPlanVersionVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 *  流程策划定义 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-10-28
 */
public interface BWaveProcessPlanDefinitionMapper extends BaseMapper<BWaveProcessPlanDefinition> {

    /**
     * 分页查询流程策划定义列表
     *
     * @param page 分页参数
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    IPage<ProcessPlanDefinitionVO> queryProcessPlanDefinitions(IPage<ProcessPlanDefinitionVO> page, @Param("query") ProcessPlanQueryDTO queryDTO);

    /**
     * 获取流程策划定义详情
     *
     * @param id 流程策划定义ID
     * @return 流程策划定义详情
     */
    ProcessPlanDefinitionVO getProcessPlanDefinitionDetail(@Param("id") Long id);

    /**
     * 获取流程策划定义的所有版本列表
     *
     * @param processPlanDefinitionId 流程策划定义ID
     * @return 版本列表
     */
    List<ProcessPlanVersionVO> getProcessPlanVersions(@Param("processPlanDefinitionId") Long processPlanDefinitionId);

    /**
     * 获取流程策划定义的最新已发布版本
     *
     * @param processPlanDefinitionId 流程策划定义ID
     * @return 最新已发布版本
     */
    ProcessPlanVersionVO getLatestPublishedVersion(@Param("processPlanDefinitionId") Long processPlanDefinitionId);
}
