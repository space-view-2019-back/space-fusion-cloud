package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.RProjectsTaskSourceMapper;
import com.sf.biz.model.entity.RProjectsTaskSource;
import com.sf.biz.service.IRProjectsTaskSourceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 * 项目任务来源 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-11-10
 */
@Service
public class RProjectsTaskSourceServiceImpl extends ServiceImpl<RProjectsTaskSourceMapper, RProjectsTaskSource>
        implements IRProjectsTaskSourceService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replaceByProjectId(Long projectId, List<String> sourceList) {
        if (projectId == null) {
            return;
        }
        this.remove(new LambdaQueryWrapper<RProjectsTaskSource>()
                .eq(RProjectsTaskSource::getProjectId, projectId));
        if (CollectionUtil.isEmpty(sourceList)) {
            return;
        }
        List<RProjectsTaskSource> entities = new ArrayList<>();
        int sort = 0;
        // 多值去空、去重，保持前端选择顺序
        for (String sourceName : sourceList) {
            if (StrUtil.isBlank(sourceName)) {
                continue;
            }
            String trimmed = sourceName.trim();
            boolean duplicated = entities.stream()
                    .anyMatch(item -> item.getSourceName().equals(trimmed));
            if (duplicated) {
                continue;
            }
            entities.add(new RProjectsTaskSource()
                    .setProjectId(projectId)
                    .setSourceName(trimmed)
                    .setSortOrder(sort++));
        }
        if (CollectionUtil.isNotEmpty(entities)) {
            this.saveBatch(entities);
        }
    }

    @Override
    public Map<Long, List<String>> getSourceMap(Set<Long> projectIds) {
        if (CollectionUtil.isEmpty(projectIds)) {
            return Collections.emptyMap();
        }
        return this.lambdaQuery()
                .in(RProjectsTaskSource::getProjectId, projectIds)
                .orderByAsc(RProjectsTaskSource::getSortOrder)
                .list().stream()
                .collect(Collectors.groupingBy(RProjectsTaskSource::getProjectId,
                        Collectors.mapping(RProjectsTaskSource::getSourceName, Collectors.toList())));
    }
}
