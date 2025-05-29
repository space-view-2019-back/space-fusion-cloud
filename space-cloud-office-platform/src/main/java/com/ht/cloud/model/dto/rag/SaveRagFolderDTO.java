package com.ht.cloud.model.dto.rag;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ht.cloud.model.entity.BRagDatasetFile;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-05-29
 */
@Data
@NoArgsConstructor
public class SaveRagFolderDTO {

    /**
     * 文件夹名称
     */
    private String name;

    /**
     * 父级id
     */
    private Long parentId;

    /**
     * 内部知识库id
     */
    private Long datasetId;

}
