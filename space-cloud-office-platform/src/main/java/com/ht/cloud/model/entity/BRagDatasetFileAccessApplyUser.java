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
 * 知识库文件可访问性审批部门负责人表
 * </p>
 *
 * @author Wh
 * @since 2026-04-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_rag_dataset_file_access_apply_user")
public class BRagDatasetFileAccessApplyUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户ids
     */
    private String userIds;

    /**
     * 部门id
     */
    private Long deptId;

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
