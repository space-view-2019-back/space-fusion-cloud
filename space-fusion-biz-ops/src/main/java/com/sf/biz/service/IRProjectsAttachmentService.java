package com.sf.biz.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.biz.model.entity.RProjectsAttachment;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * <p>
 * 项目附件明细 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-11-10
 */
public interface IRProjectsAttachmentService extends IService<RProjectsAttachment> {

    /**
     * 整单覆盖保存项目的附件明细
     *
     * @param projectId      项目ID
     * @param projectNumber  项目编号（快照留痕）
     * @param attachmentList 附件列表（projectId / projectNumber 由入参覆盖）
     */
    void replaceByProjectId(Long projectId, String projectNumber, List<RProjectsAttachment> attachmentList);

    /**
     * 按项目ID批量查询附件明细
     *
     * @param projectIds 项目ID集合
     * @return 项目ID -> 附件列表
     */
    Map<Long, List<RProjectsAttachment>> getAttachmentMap(Set<Long> projectIds);
}
