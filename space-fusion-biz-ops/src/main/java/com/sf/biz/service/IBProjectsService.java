package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.process.RemoveProcessDTO;
import com.sf.biz.model.dto.project.ProjectCloseDTO;
import com.sf.biz.model.dto.project.ProjectCreateDTO;
import com.sf.biz.model.dto.project.ProjectPageQueryDTO;
import com.sf.biz.model.dto.project.ProjectUpdateDTO;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.vo.ProjectPageVO;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.vo.ProjectVO;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.vo.VueSelectVO;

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
     * <p>按项目代号判定同一性：</p>
     * <ol>
     *   <li>入参传了项目代号且已存在（未删除）→ 判定为同一个项目，复用该记录并转为在研
     *       （项目类型置为签约转化、项目状态置为推进中），公共字段以原记录为准，
     *       仅写入在研扩展字段，不新建记录、不清空原有数据；</li>
     *   <li>入参传了项目代号但不存在 → 以该代号新建记录；</li>
     *   <li>未传项目代号 → 按项目分类的编号规则自动生成代号后新建记录。</li>
     * </ol>
     *
     * @param createDTO 项目创建DTO
     * @param currentUser 当前登录用户ID
     * @return 项目ID
     */
    Long createProject(ProjectCreateDTO createDTO, LoginUserInfo currentUser);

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
     * 项目关闭（状态流转）
     * <p>将项目状态置为「转订单」或「关闭」；流转为「转订单」时需传转订单金额。</p>
     *
     * @param closeDTO   关闭信息（项目ID、关闭类型、转订单金额）
     * @param currentUser 当前登录用户
     */
    void closeProject(ProjectCloseDTO closeDTO, LoginUserInfo currentUser);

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
     * @return 项目详情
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

    /**
     * 项目下拉选项列表
     *
     * @return 项目名称与项目ID的选项列表（label=项目名称，value=项目ID，key=项目代号）
     */
    List<VueSelectVO> options();
}
