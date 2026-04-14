package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.ht.cloud.enums.RagFileAccessApplyStatusEnum;
import com.ht.cloud.enums.RagFileAccessApplyAccessTypeEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 知识库文件可访问性审批记录表
 * </p>
 *
 * @author Wh
 * @since 2026-04-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_rag_dataset_file_access_apply")
public class BRagDatasetFileAccessApply implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 内部文件ids
     */
    private String fileIds;

    /**
     * 审批状态
     */
    private RagFileAccessApplyStatusEnum applyStatus;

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
     * 可访问开始时间
     */
    private LocalDateTime accessStartTime;

    /**
     * 可访问结束时间
     */
    private LocalDateTime accessEndTime;

    /**
     * 访问类型 0下载
     */
    private RagFileAccessApplyAccessTypeEnum accessType;

    /**
     * 知识库内部id
     */
    private Long datasetId;

    /**
     * 流程实例ID
     */
    private Long processId;

    /**
     * 申请理由
     */
    private String applyReason;
}
