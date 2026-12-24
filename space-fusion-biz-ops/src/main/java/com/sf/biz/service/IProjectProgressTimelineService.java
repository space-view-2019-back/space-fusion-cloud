package com.sf.biz.service;

import com.sf.biz.model.vo.project.ProjectProgressLatestVO;
import com.sf.biz.model.vo.project.ProjectProgressVO;

import java.util.List;

/**
 * <p>
 * 项目进展时间线 服务类
 * </p>
 * <p>把「导入的周进展」（{@code b_projects_weekly_progress}）与「手工填报的进展」
 * （{@code b_projects_progress}）合并成一条时间线，供项目详情页与进展列表一次性展示。</p>
 * <p>合并逻辑单独成服务，避免在周进展服务内注入填报服务造成
 * 「填报服务 → 项目服务 → 周进展服务」的循环依赖。</p>
 *
 * @author Wh
 * @since 2026-12-21
 */
public interface IProjectProgressTimelineService {

    /**
     * 查询项目的进展时间线
     * <p>导入的周进展按周区间展示，进展内容落在 {@code content}；
     * 手工填报记录没有周区间，周期取填报日，进展内容落在 {@code currentProgress}，
     * 「下期计划」单独带出。</p>
     * <p>排序：周期起始日升序；同一日按来源升序（导入在前、手工填报在后），再按创建时间升序。</p>
     *
     * @param projectId 项目ID
     * @return 合并后的进展列表
     */
    List<ProjectProgressVO> listTimelineByProjectId(Long projectId);

    /**
     * 批量查询多个项目的最近一期进展
     * <p>合并「导入的周进展」与「手工填报的进展」后，按与
     * {@link #listTimelineByProjectId(Long)} 一致的口径取每个项目最新的一条，
     * 用于列表页一次性展示，避免逐项目查询。</p>
     *
     * @param projectIds 项目ID集合
     * @return 每个项目最近一期的进展列表（无进展记录的项目不出现在结果中）
     */
    List<ProjectProgressLatestVO> listLatestByProjectIds(List<Long> projectIds);

}
