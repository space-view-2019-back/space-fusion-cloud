package com.sf.biz.model.dto.project;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 项目更新DTO
 * <p>字段集与 {@link ProjectCreateDTO} 一致，额外携带项目ID。</p>
 *
 * @author Wh
 * @since 2025-09-22
 */
@Schema(description = "项目更新DTO，字段集与项目创建DTO一致，额外携带项目ID")
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
public class ProjectUpdateDTO extends ProjectCreateDTO {

    /**
     * 项目ID
     * <p>必填；待更新项目的唯一标识</p>
     */
    @NotNull(message = "项目ID不能为空")
    @Schema(description = "项目ID，必填；待更新项目的唯一标识", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

}
