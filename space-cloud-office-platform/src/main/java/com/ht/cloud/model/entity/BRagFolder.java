package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.ht.cloud.model.vo.rag.BRagDatasetFilePageVo;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-05-29
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_rag_folder")
public class BRagFolder implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 文件夹名称
     */
    private String name;

    /**
     * 父级id
     */
    private Long parentId;

    /**
     * 知识库id
     */
    private Long datasetId;

    private Long createUserId;

    private LocalDateTime createTime;

    private Long updateUserId;

    private LocalDateTime updateTime;

    @TableField(exist = false)
    private List<BRagFolder> children;

    @TableField(exist = false)
    private List<BRagDatasetFile> files;

    /**
     * 文件夹文件总处理进度
     */
    @TableField(exist = false)
    private BigDecimal progress;
}
