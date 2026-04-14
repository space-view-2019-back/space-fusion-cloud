package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2026-04-09
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_rag_dataset_file_access_apply_detail")
public class BRagDatasetFileAccessApplyDetail implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    private Long accessApplyId;

    private Long fileId;

    private Long accessCount;

    private Long remainingAttempts;
}
