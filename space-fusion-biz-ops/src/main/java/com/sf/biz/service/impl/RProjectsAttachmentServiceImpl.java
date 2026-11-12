package com.sf.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.biz.dao.mapper.RProjectsAttachmentMapper;
import com.sf.biz.model.entity.RProjectsAttachment;
import com.sf.biz.service.IRProjectsAttachmentService;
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
 * 项目附件明细 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-11-10
 */
@Service
public class RProjectsAttachmentServiceImpl extends ServiceImpl<RProjectsAttachmentMapper, RProjectsAttachment>
        implements IRProjectsAttachmentService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void replaceByProjectId(Long projectId, String projectNumber,
                                  List<RProjectsAttachment> attachmentList) {
        if (projectId == null) {
            return;
        }
        this.remove(new LambdaQueryWrapper<RProjectsAttachment>()
                .eq(RProjectsAttachment::getProjectId, projectId));
        if (CollectionUtil.isEmpty(attachmentList)) {
            return;
        }
        List<RProjectsAttachment> entities = new ArrayList<>();
        int sort = 0;
        for (RProjectsAttachment attachment : attachmentList) {
            if (attachment == null || StrUtil.isBlank(attachment.getFileUrl())) {
                continue;
            }
            entities.add(new RProjectsAttachment()
                    .setProjectId(projectId)
                    .setProjectNumber(projectNumber)
                    .setFileName(attachment.getFileName())
                    .setFileUrl(attachment.getFileUrl().trim())
                    .setFileSize(attachment.getFileSize())
                    .setSortOrder(sort++));
        }
        if (CollectionUtil.isNotEmpty(entities)) {
            this.saveBatch(entities);
        }
    }

    @Override
    public Map<Long, List<RProjectsAttachment>> getAttachmentMap(Set<Long> projectIds) {
        if (CollectionUtil.isEmpty(projectIds)) {
            return Collections.emptyMap();
        }
        return this.lambdaQuery()
                .in(RProjectsAttachment::getProjectId, projectIds)
                .orderByAsc(RProjectsAttachment::getSortOrder)
                .list().stream()
                .collect(Collectors.groupingBy(RProjectsAttachment::getProjectId));
    }
}
