package com.ht.cloud.service;

import com.ht.cloud.model.dto.rag.SaveRagFolderDTO;
import com.ht.cloud.model.entity.BRagDatasetFile;
import com.ht.cloud.model.entity.BRagFolder;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-05-29
 */
public interface IBRagFolderService extends IService<BRagFolder> {
    BRagFolder createFolder(SaveRagFolderDTO folder);

    void deleteFolder(Long datasetId, Long folderId);

    void moveFolder(Long folderId, Long newParentId);

    List<BRagFolder> getFolderTree(Long datasetId);

}
