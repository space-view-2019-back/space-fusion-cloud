package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.entity.RProjectsTaskSource;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * <p>
 * 项目任务来源 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-11-10
 */
public interface IRProjectsTaskSourceService extends IService<RProjectsTaskSource> {

    /**
     * 整单覆盖保存项目的任务来源
     *
     * @param projectId  项目ID
     * @param sourceList 任务来源单位名称列表
     */
    void replaceByProjectId(Long projectId, List<String> sourceList);

    /**
     * 按项目ID批量查询任务来源
     *
     * @param projectIds 项目ID集合
     * @return 项目ID -> 任务来源名称列表
     */
    Map<Long, List<String>> getSourceMap(Set<Long> projectIds);
}
