package com.sf.quality.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.quality.model.dto.processPlan.ProcessPlanDefinitionCreateDTO;
import com.sf.quality.model.dto.processPlan.ProcessPlanDefinitionUpdateDTO;
import com.sf.quality.model.dto.processPlan.ProcessPlanQueryDTO;
import com.sf.quality.model.entity.BWaveProcessPlanDefinition;
import com.sf.quality.model.vo.ProcessPlanDefinitionVO;
import com.sf.quality.model.vo.ProcessPlanVersionVO;

import java.util.List;

/**
 * <p>
 * 流程策划定义服务类
 * </p>
 *
 * @author Wh
 * @since 2025-10-28
 */
public interface IBWaveProcessPlanDefinitionService extends IService<BWaveProcessPlanDefinition> {

    /**
     * 创建流程策划定义
     *
     * @param createDTO 创建请求
     * @return 流程策划定义ID
     */
    Long createProcessPlanDefinition(ProcessPlanDefinitionCreateDTO createDTO);

    /**
     * 更新流程策划定义
     *
     * @param updateDTO 更新请求
     * @return 是否成功
     */
    Boolean updateProcessPlanDefinition(ProcessPlanDefinitionUpdateDTO updateDTO);

    /**
     * 分页查询流程策划定义列表
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    IPage<ProcessPlanDefinitionVO> queryProcessPlanDefinitions(ProcessPlanQueryDTO queryDTO);

    /**
     * 获取流程策划定义详情
     *
     * @param id 流程策划定义ID
     * @return 流程策划定义详情
     */
    ProcessPlanDefinitionVO getProcessPlanDefinitionDetail(Long id);

    /**
     * 获取流程策划定义的所有版本列表
     *
     * @param processPlanDefinitionId 流程策划定义ID
     * @return 版本列表
     */
    List<ProcessPlanVersionVO> getProcessPlanVersions(Long processPlanDefinitionId);

    /**
     * 获取流程策划定义的最新已发布版本
     *
     * @param processPlanDefinitionId 流程策划定义ID
     * @return 最新已发布版本
     */
    ProcessPlanVersionVO getLatestPublishedVersion(Long processPlanDefinitionId);
}
