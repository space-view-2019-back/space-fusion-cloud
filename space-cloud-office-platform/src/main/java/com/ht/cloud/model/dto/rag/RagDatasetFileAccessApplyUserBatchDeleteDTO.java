package com.ht.cloud.model.dto.rag;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 知识库文件可访问性审批部门负责人表 批量删除DTO
 *
 * @author Wh
 * @since 2026-04-09
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class RagDatasetFileAccessApplyUserBatchDeleteDTO {

    /**
     * 要删除的记录ID列表
     */
    @NotEmpty(message = "ID列表不能为空")
    private List<Long> ids;
}