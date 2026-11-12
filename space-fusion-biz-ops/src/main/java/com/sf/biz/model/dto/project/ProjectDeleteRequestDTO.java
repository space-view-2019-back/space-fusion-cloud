package com.sf.biz.model.dto.project;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 项目删除请求DTO
 *
 * @author Wh
 * @since 2025-09-22
 */
@Schema(description = "项目删除请求DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectDeleteRequestDTO {

    /**
     * 项目ID
     */
    @NotNull(message = "项目ID不能为空")
    @Schema(description = "项目ID，必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long projectId;
}
