package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.ht.cloud.enums.RagDatasetInitStatusEnum;
import com.ht.cloud.enums.RagDatasetViewTypeEnum;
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
@TableName("b_rag_dataset")
public class BRagDataset implements Serializable {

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
     * 知识库名称
     */
    private String name;

    /**
     * 备注
     */
    private String remark;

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
     * 协作人ids
     */
    private String collaboratorIds;

    /**
     * 查看人ids
     */
    private String viewerIds;

    /**
     * 文件数量
     */
    private Integer fileNum;

    /**
     * 初始化状态
     */
    private RagDatasetInitStatusEnum initStatus;

    /**
     * 查看权限类型
     */
    private RagDatasetViewTypeEnum viewType;
}
