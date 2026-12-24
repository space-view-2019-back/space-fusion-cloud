package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.dto.project.ProjectProgressReportDTO;
import com.sf.biz.model.entity.BProjectsProgress;
import com.sf.biz.model.vo.project.ProjectProgressVO;
import com.sf.core.model.bo.user.LoginUserInfo;

import java.util.List;

/**
 * <p>
 * 项目进展填报 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-12-17
 */
public interface IBProjectsProgressService extends IService<BProjectsProgress> {

    /**
     * 填报项目进展
     * <p>前置条件：项目状态为「推进中」，且当前登录人为该项目负责人。</p>
     *
     * @param reportDTO   填报内容
     * @param currentUser 当前登录用户
     * @return 填报记录ID
     */
    Long reportProgress(ProjectProgressReportDTO reportDTO, LoginUserInfo currentUser);

    /**
     * 查询项目的进展填报历史
     *
     * @param projectId 项目ID
     * @return 进展记录列表，按填报时间倒序
     */
    List<ProjectProgressVO> listByProjectId(Long projectId);

    /**
     * 批量查询多个项目的进展填报历史
     * <p>仅用于列表页一次性取回多个项目的进展记录，避免逐项目查询。</p>
     *
     * @param projectIds 项目ID集合
     * @return 进展记录列表，按填报时间倒序
     */
    List<ProjectProgressVO> listByProjectIds(List<Long> projectIds);

}
