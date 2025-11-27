package com.sf.schedule.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.schedule.model.dto.ProcessVersionCreateDTO;
import com.sf.schedule.model.dto.ProcessVersionQueryDTO;
import com.sf.schedule.model.dto.ProcessVersionUpdateDTO;
import com.sf.schedule.model.entity.BProcessVersion;
import com.sf.schedule.model.vo.ProcessVersionVO;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * <p>
 * 流程版本表，存储流程的各个版本信息 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-09-12
 */
public interface IBProcessVersionService extends IService<BProcessVersion> {

    /**
     * 创建流程版本
     *
     * @param createDTO 创建请求
     * @return 版本ID
     */
    Long createProcessVersion(ProcessVersionCreateDTO createDTO);

    /**
     * 更新流程版本（仅限草稿版本）
     *
     * @param updateDTO 更新请求
     * @return 更新结果
     */
    Boolean updateProcessVersion(ProcessVersionUpdateDTO updateDTO);

    /**
     * 发布流程版本
     *
     * @param versionId 版本ID
     * @return 发布结果
     */
    Boolean publishProcessVersion(Long versionId);

    /**
     * 分页查询流程版本列表
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    IPage<ProcessVersionVO> queryProcessVersions(ProcessVersionQueryDTO queryDTO);

    /**
     * 获取流程版本详情
     *
     * @param versionId 版本ID
     * @return 版本详情
     */
    ProcessVersionVO getProcessVersionDetail(Long versionId);

    /**
     * 获取流程定义的所有版本列表
     *
     * @param processDefinitionId 流程定义ID
     * @return 版本列表
     */
    List<ProcessVersionVO> getVersionsByProcessDefinitionId(Long processDefinitionId);

    /**
     * 获取流程定义的最新版本
     *
     * @param processDefinitionId 流程定义ID
     * @return 最新版本
     */
    ProcessVersionVO getLatestVersion(Long processDefinitionId);

    /**
     * 获取流程定义的最新已发布版本
     *
     * @param processDefinitionId 流程定义ID
     * @return 最新已发布版本
     */
    ProcessVersionVO getLatestPublishedVersion(Long processDefinitionId);

    /**
     * 根据业务ID和业务类型获取最新已发布版本
     *
     * @param busId 业务ID
     * @param busType 业务类型
     * @return 最新已发布版本
     */
    ProcessVersionVO getLatestPublishedVersionByBusiness(Long busId, Integer busType);

    /**
     * 删除流程版本（仅限草稿版本）
     *
     * @param versionId 版本ID
     * @return 删除结果
     */
    Boolean deleteProcessVersion(Long versionId);

    /**
     * 根据部署ID获取流程版本
     *
     * @param deploymentId Flowable部署ID
     * @return 流程版本信息
     */
    ProcessVersionVO getProcessVersionByDeploymentId(String deploymentId);
}
