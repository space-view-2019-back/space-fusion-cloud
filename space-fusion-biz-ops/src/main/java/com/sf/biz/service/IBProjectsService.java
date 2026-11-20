package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.process.RemoveProcessDTO;
import com.sf.biz.model.dto.project.ProjectCreateDTO;
import com.sf.biz.model.dto.project.ProjectPageQueryDTO;
import com.sf.biz.model.dto.project.ProjectUpdateDTO;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.vo.ProjectPageVO;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.vo.ProjectVO;
import com.sf.core.model.bo.user.LoginUserInfo;

import java.util.List;
import java.util.Map;
import java.util.Set;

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
     * @param currentUser 当前登录用户ID
     * @return 项目ID
     */
    void createProject(ProjectCreateDTO createDTO, LoginUserInfo currentUser);

    /**
     * 更新项目
     *
     * @param updateDTO 项目更新DTO
     * @param currentUser 当前登录用户ID
     * @return 是否更新成功
     */
    void updateProject(ProjectUpdateDTO updateDTO,LoginUserInfo currentUser);

    /**
     * 开拓转立项申请
     * <p>当前未接入新审批流，提交即直接完成项目类型转换（开拓项目 → 立项项目）。</p>
     *
     * @param projectId   待转立项的开拓项目ID
     * @param currentUser 当前登录用户
     */
    void applyDevelopmentToEstablished(Long projectId, LoginUserInfo currentUser);


    /**
     * 分页查询项目列表
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    Page<ProjectPageVO> listPage(ProjectPageQueryDTO queryDTO);

    /**
     * 查询项目详情
     *
     * @param projectId 项目ID
     * @return 项目详情（含任务来源、附件明细子表）
     */
    ProjectVO getDetail(Long projectId);

    /**
     * 删除项目
     *
     * @param removeProcessDTO 项目ID
     * @param currentUser 当前登录用户ID
     * @return 是否删除成功
     */
    void deleteProject(RemoveProcessDTO removeProcessDTO, LoginUserInfo currentUser);

    Map<Long, String> getProjects(Boolean isAll, Set<Long> projectIds);
}
