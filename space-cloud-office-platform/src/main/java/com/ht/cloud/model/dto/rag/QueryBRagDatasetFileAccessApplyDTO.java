package com.ht.cloud.model.dto.rag;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ht.cloud.model.entity.BRagDatasetFileAccessApply;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 知识库文件可访问性审批记录表 分页查询DTO
 *
 * @author Wh
 * @since 2026-04-10
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class QueryBRagDatasetFileAccessApplyDTO extends Page<BRagDatasetFileAccessApply> {

    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    private Long id;

    /**
     * 用户id
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long userId;

    /**
     * 审批状态
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Integer applyStatus;

    /**
     * 知识库内部id
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Long datasetId;
}