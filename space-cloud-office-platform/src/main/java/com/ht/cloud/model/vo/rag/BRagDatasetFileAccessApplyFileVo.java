package com.ht.cloud.model.vo.rag;

import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 知识库文件可访问性审批文件详情 VO
 *
 * @author Wh
 * @since 2026-04-10
 */
@Data
@Accessors(chain = true)
public class BRagDatasetFileAccessApplyFileVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 审批申请ID（用于分组映射）
     */
    private Long accessApplyId;

    /**
     * 文件ID
     */
    private Long fileId;

    /**
     * 文件名称
     */
    private String fileName;

    /**
     * 剩余下载次数
     */
    private Long remainingAttempts;
}