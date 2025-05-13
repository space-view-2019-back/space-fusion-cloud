package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 协作权限表
 * </p>
 *
 * @author Wh
 * @since 2025-05-12
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("r_rag_dataset_collaborators")
public class RRagDatasetCollaborators implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 知识库主表id
     */
    private Long datasetId;

    /**
     * 用户id
     */
    private Long userId;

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
}
