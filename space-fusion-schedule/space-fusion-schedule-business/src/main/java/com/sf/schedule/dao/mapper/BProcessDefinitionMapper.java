package com.sf.schedule.dao.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.schedule.model.dto.ProcessVersionQueryDTO;
import com.sf.schedule.model.entity.BProcessDefinition;
import com.sf.schedule.model.vo.ProcessDefinitionVO;
import com.sf.schedule.model.vo.ProcessVersionVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 流程定义表，存储流程的基本定义信息 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-09-12
 */
public interface BProcessDefinitionMapper extends BaseMapper<BProcessDefinition> {

    /**
     * 分页查询流程定义列表
     *
     * @param page 分页参数
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    IPage<ProcessDefinitionVO> queryProcessDefinitions(IPage<ProcessDefinitionVO> page, @Param("query") ProcessVersionQueryDTO queryDTO);

    /**
     * 获取流程定义详情
     *
     * @param id 流程定义ID
     * @return 流程定义详情
     */
    ProcessDefinitionVO getProcessDefinitionDetail(@Param("id") Long id);

    /**
     * 获取流程定义的所有版本列表
     *
     * @param processDefinitionId 流程定义ID
     * @return 版本列表
     */
    List<ProcessVersionVO> getProcessVersions(@Param("processDefinitionId") Long processDefinitionId);

    /**
     * 获取流程定义的最新已发布版本
     *
     * @param processDefinitionId 流程定义ID
     * @return 最新已发布版本
     */
    ProcessVersionVO getLatestPublishedVersion(@Param("processDefinitionId") Long processDefinitionId);
}
