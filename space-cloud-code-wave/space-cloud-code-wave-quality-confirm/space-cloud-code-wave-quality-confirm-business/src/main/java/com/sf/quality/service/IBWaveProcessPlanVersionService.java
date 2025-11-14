package com.sf.quality.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.quality.model.dto.processPlan.ProcessPlanQueryDTO;
import com.sf.quality.model.dto.processPlan.ProcessPlanVersionCreateDTO;
import com.sf.quality.model.dto.processPlan.ProcessPlanVersionStartApprovalDTO;
import com.sf.quality.model.dto.processPlan.ProcessPlanVersionUpdateDTO;
import com.sf.quality.model.dto.remoteProcess.ProcessCallbackDTO;
import com.sf.quality.model.entity.BWaveProcessPlanVersion;
import com.sf.quality.model.enums.ProcessPlanVersionStatus;
import com.sf.quality.model.vo.ProcessPlanVersionDetailVO;
import com.sf.quality.model.vo.ProcessPlanVersionVO;

import java.util.List;

/**
 * <p>
 * 流程策划版本服务类
 * </p>
 *
 * @author Wh
 * @since 2025-10-28
 */
public interface IBWaveProcessPlanVersionService extends IService<BWaveProcessPlanVersion> {

    /**
     * 创建流程策划版本
     *
     * @param createDTO 创建请求
     * @return 版本ID
     */
    Long createProcessPlanVersion(ProcessPlanVersionCreateDTO createDTO);

    /**
     * 更新流程策划版本（仅限草稿版本）
     *
     * @param updateDTO 更新请求
     * @return 更新结果
     */
    Boolean updateProcessPlanVersion(ProcessPlanVersionUpdateDTO updateDTO);


    /**
     * 回调发布流程策划版本
     * @param dto
     * @return
     */
    CommonResponse<?> publishProcessPlanVersionCallback(ProcessCallbackDTO dto, ProcessPlanVersionStatus status);

    /**
     * 分页查询流程策划版本列表
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    IPage<ProcessPlanVersionVO> queryProcessPlanVersions(ProcessPlanQueryDTO queryDTO);

    /**
     * 获取流程策划版本详情
     *
     * @param versionId 版本ID
     * @return 版本详情
     */
    ProcessPlanVersionVO getProcessPlanVersionDetail(Long versionId);

    /**
     * 获取流程策划版本详情（包含节点和关联信息）
     *
     * @param versionId 版本ID
     * @return 版本详情（包含嵌套的节点和关联信息）
     */
    ProcessPlanVersionDetailVO getProcessPlanVersionDetailWithNodes(Long versionId);

    /**
     * 获取流程策划定义的所有版本列表
     *
     * @param processPlanDefinitionId 流程策划定义ID
     * @return 版本列表
     */
    List<ProcessPlanVersionVO> getVersionsByProcessPlanDefinitionId(Long processPlanDefinitionId);

    /**
     * 获取流程策划定义的最新版本
     *
     * @param processPlanDefinitionId 流程策划定义ID
     * @return 最新版本
     */
    ProcessPlanVersionVO getLatestVersion(Long processPlanDefinitionId);

    /**
     * 获取流程策划定义的最新已发布版本
     *
     * @param processPlanDefinitionId 流程策划定义ID
     * @return 最新已发布版本
     */
    ProcessPlanVersionVO getLatestPublishedVersion(Long processPlanDefinitionId);

    /**
     * 删除流程策划版本（仅限草稿版本）
     *
     * @param versionId 版本ID
     * @return 删除结果
     */
    Boolean deleteProcessPlanVersion(Long versionId);

    CommonResponse<?> startApproval(ProcessPlanVersionStartApprovalDTO dto);
}
