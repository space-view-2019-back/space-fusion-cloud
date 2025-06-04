package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.ht.cloud.enums.RagDatasetFileTypeEnum;
import com.ht.cloud.enums.RagPullFileProgressStatusEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 知识库主表
 * </p>
 *
 * @author Wh
 * @since 2025-05-12
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_rag_dataset_file")
public class BRagDatasetFile implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 外部知识库id
     */
    private String datasetOutId;

    /**
     * 知识库文件名称
     */
    private String fileName;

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
     * 外部文件id
     */
    private String fileOutId;

    /**
     * 知识库id
     */
    private Long datasetId;

    /**
     * 文件类型
     * @see RagDatasetFileTypeEnum
     */
    private RagDatasetFileTypeEnum type;

    /**
     * 文件夹id
     */
    private Long folderId;

    /**
     * 文件解析进度
     */
    private BigDecimal progress;

    /**
     * 远程拉取解析进度条状态
     */
    private RagPullFileProgressStatusEnum pullProgressStatus;

    /**
     * 远程拉取解析进度条版本
     */
    private Long pullVersion;

    /**
     * 文件大小
     */
    private Long fileSize;
}
