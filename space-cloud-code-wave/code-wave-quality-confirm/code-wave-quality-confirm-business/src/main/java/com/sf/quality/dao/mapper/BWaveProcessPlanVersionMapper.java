package com.sf.quality.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.quality.model.dto.processPlan.ProcessPlanQueryDTO;
import com.sf.quality.model.entity.BWaveProcessPlanVersion;
import com.sf.quality.model.vo.ProcessPlanVersionVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 流程策划版本 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-10-28
 */
public interface BWaveProcessPlanVersionMapper extends BaseMapper<BWaveProcessPlanVersion> {

    /**
     * 分页查询流程策划版本列表
     *
     * @param page 分页参数
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    IPage<ProcessPlanVersionVO> queryProcessPlanVersions(IPage<ProcessPlanVersionVO> page, @Param("query") ProcessPlanQueryDTO queryDTO);

    /**
     * 获取流程策划版本详情
     *
     * @param versionId 版本ID
     * @return 版本详情
     */
    ProcessPlanVersionVO getProcessPlanVersionDetail(@Param("versionId") Long versionId);

    /**
     * 获取流程策划定义的所有版本列表
     *
     * @param processPlanDefinitionId 流程策划定义ID
     * @return 版本列表
     */
    List<ProcessPlanVersionVO> getVersionsByProcessPlanDefinitionId(@Param("processPlanDefinitionId") Long processPlanDefinitionId);

    /**
     * 获取流程策划定义的最新版本
     *
     * @param processPlanDefinitionId 流程策划定义ID
     * @return 最新版本
     */
    ProcessPlanVersionVO getLatestVersion(@Param("processPlanDefinitionId") Long processPlanDefinitionId);

    /**
     * 获取流程策划定义的最新已发布版本
     *
     * @param processPlanDefinitionId 流程策划定义ID
     * @return 最新已发布版本
     */
    ProcessPlanVersionVO getLatestPublishedVersion(@Param("processPlanDefinitionId") Long processPlanDefinitionId);

    /**
     * 获取流程策划定义的下一个版本号
     *
     * @param processPlanDefinitionId 流程策划定义ID
     * @return 下一个版本号
     */
    Integer getNextVersionNumber(@Param("processPlanDefinitionId") Long processPlanDefinitionId);

    /**
     * 更新其他版本为非最新版本
     *
     * @param processPlanDefinitionId 流程策划定义ID
     * @param excludeVersionId 排除的版本ID
     * @return 更新数量
     */
    Integer updateOtherVersionsToNotLatest(@Param("processPlanDefinitionId") Long processPlanDefinitionId, @Param("excludeVersionId") Long excludeVersionId);
}
