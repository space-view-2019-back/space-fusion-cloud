package com.sf.biz.model.dto.project;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 项目最近一期进展批量查询请求DTO
 *
 * @author Wh
 * @since 2026-12-23
 */
@Schema(description = "项目最近一期进展批量查询请求DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectProgressLatestBatchDTO {

    /**
     * 项目ID列表
     * <p>必填；待查询项目的ID集合，用于列表页一次性取回各项目最近一期进展。</p>
     */
    @NotEmpty(message = "项目ID列表不能为空")
    @Size(max = 200, message = "项目ID列表不能超过200个")
    @Schema(description = "项目ID列表，必填；待查询项目的ID集合", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> projectIds;
}
