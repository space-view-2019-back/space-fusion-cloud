package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.ProjectCreateDTO;
import com.sf.biz.model.dto.ProjectPageQueryDTO;
import com.sf.biz.model.dto.ProjectUpdateDTO;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.vo.ProjectPageVO;
import com.sf.biz.model.vo.ProjectVO;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 * 项目信息主表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-09-22
 */
public interface IBProjectsService extends IService<BProjects> {

    /**
     * 创建项目
     *
     * @param createDTO 项目创建DTO
     * @param loginUserId 当前登录用户ID
     * @return 项目ID
     */
    Long createProject(ProjectCreateDTO createDTO, Long loginUserId);

    /**
     * 更新项目
     *
     * @param updateDTO 项目更新DTO
     * @param loginUserId 当前登录用户ID
     * @return 是否更新成功
     */
    Boolean updateProject(ProjectUpdateDTO updateDTO, Long loginUserId);

    /**
     * 根据ID获取项目详情
     *
     * @param projectId 项目ID
     * @return 项目详情VO
     */
    ProjectVO getProjectDetail(Long projectId);

    /**
     * 分页查询项目列表
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    Page<ProjectPageVO> pageQuery(ProjectPageQueryDTO queryDTO);

    /**
     * 删除项目
     *
     * @param projectId 项目ID
     * @param loginUserId 当前登录用户ID
     * @return 是否删除成功
     */
    Boolean deleteProject(Long projectId, Long loginUserId);
}
