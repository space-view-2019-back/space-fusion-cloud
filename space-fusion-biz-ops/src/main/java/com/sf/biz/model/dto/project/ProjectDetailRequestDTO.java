package com.sf.biz.model.dto.project;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 项目详情查询请求DTO
 *
 * @author Wh
 * @since 2025-09-22
 */
@Schema(description = "项目详情查询请求DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectDetailRequestDTO {

    /**
     * 项目ID
     * <p>必填；待查询项目的唯一标识</p>
     */
    @NotNull(message = "项目ID不能为空")
    @Schema(description = "项目ID，必填；待查询项目的唯一标识", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long projectId;
}
