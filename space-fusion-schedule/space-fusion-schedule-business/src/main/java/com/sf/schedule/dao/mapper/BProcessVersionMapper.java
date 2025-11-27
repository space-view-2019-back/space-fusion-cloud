package com.sf.schedule.dao.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.schedule.model.dto.ProcessVersionQueryDTO;
import com.sf.schedule.model.entity.BProcessVersion;
import com.sf.schedule.model.vo.ProcessVersionVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 流程版本表，存储流程的各个版本信息 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-09-12
 */
public interface BProcessVersionMapper extends BaseMapper<BProcessVersion> {

    /**
     * 分页查询流程版本列表
     *
     * @param page 分页参数
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    IPage<ProcessVersionVO> queryProcessVersions(IPage<ProcessVersionVO> page, @Param("query") ProcessVersionQueryDTO queryDTO);

    /**
     * 获取流程版本详情
     *
     * @param versionId 版本ID
     * @return 版本详情
     */
    ProcessVersionVO getProcessVersionDetail(@Param("versionId") Long versionId);

    /**
     * 获取流程定义的所有版本列表
     *
     * @param processDefinitionId 流程定义ID
     * @return 版本列表
     */
    List<ProcessVersionVO> getVersionsByProcessDefinitionId(@Param("processDefinitionId") Long processDefinitionId);

    /**
     * 获取流程定义的最新版本
     *
     * @param processDefinitionId 流程定义ID
     * @return 最新版本
     */
    ProcessVersionVO getLatestVersion(@Param("processDefinitionId") Long processDefinitionId);

    /**
     * 获取流程定义的最新已发布版本
     *
     * @param processDefinitionId 流程定义ID
     * @return 最新已发布版本
     */
    ProcessVersionVO getLatestPublishedVersion(@Param("processDefinitionId") Long processDefinitionId);

    /**
     * 根据业务ID和业务类型获取最新已发布版本
     *
     * @param busId 业务ID
     * @param busType 业务类型
     * @return 最新已发布版本
     */
    ProcessVersionVO getLatestPublishedVersionByBusiness(@Param("busId") Long busId, @Param("busType") Integer busType);

    /**
     * 获取流程定义的下一个版本号
     *
     * @param processDefinitionId 流程定义ID
     * @return 下一个版本号
     */
    Integer getNextVersionNumber(@Param("processDefinitionId") Long processDefinitionId);

    /**
     * 更新其他版本为非最新版本
     *
     * @param processDefinitionId 流程定义ID
     * @param excludeVersionId 排除的版本ID
     * @return 更新数量
     */
    Integer updateOtherVersionsToNotLatest(@Param("processDefinitionId") Long processDefinitionId, @Param("excludeVersionId") Long excludeVersionId);

    /**
     * 根据部署ID获取流程版本
     *
     * @param deploymentId Flowable部署ID
     * @return 流程版本信息
     */
    ProcessVersionVO getProcessVersionByDeploymentId(@Param("deploymentId") String deploymentId);
}
