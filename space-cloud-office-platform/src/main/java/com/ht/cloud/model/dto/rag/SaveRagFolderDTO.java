package com.ht.cloud.model.dto.rag;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ht.cloud.model.entity.BRagDatasetFile;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
    @NotBlank(message = "文件夹名称不能为空")
    @Size(max = 50, message = "文件夹名称不能超过50个字符")
    private String name;

    /**
     * 父级id 根目录传0
     */
    @NotNull(message = "父级id不能为空")
    private Long parentId;

    /**
     * 内部知识库id
     */
    @NotNull(message = "内部知识库id不能为空")
    private Long datasetId;

}
