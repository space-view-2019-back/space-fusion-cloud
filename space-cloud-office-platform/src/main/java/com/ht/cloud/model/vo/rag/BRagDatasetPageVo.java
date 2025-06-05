package com.ht.cloud.model.vo.rag;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ht.cloud.model.entity.BRagDataset;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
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
public class BRagDatasetPageVo extends BRagDataset{
    /**
     * 是否能编辑的权限
     */
    @TableField(exist = false)
    private Boolean canEdit = false;

    /**
     * 文件解析进度
     */
    private BigDecimal progress;

    /**
     * 是否为因为管理员权限才能查看到的知识库
     */
    private Boolean adminShow = false;
}
