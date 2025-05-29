package com.ht.cloud.model.vo.rag;

import com.ht.cloud.enums.RagDatasetFileTypeEnum;
import com.ht.cloud.forest.ragflow.model.DocumentManagementResponse;
import com.ht.cloud.model.entity.BRagDataset;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * <p>
 * 知识库主表page vo
 * </p>
 *
 * @author Wh
 * @since 2025-05-12
 */
@Data
@AllArgsConstructor
public class BRagDatasetFilePageVo extends DocumentManagementResponse.ListDocumentsResponseData.DocumentInfo {
    /**
     * 添加人
     */
    private Long createUserId;

    /**
     * 添加时间
     */
    private LocalDateTime createTime;

    /**
     * 更新人
     */
    private Long updateUserId;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 文件类型
     */
    private RagDatasetFileTypeEnum localType;

    /**
     * 文件夹id
     */
    private Long folderId;
}
