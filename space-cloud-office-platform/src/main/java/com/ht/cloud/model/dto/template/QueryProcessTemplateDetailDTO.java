package com.ht.cloud.model.dto.template;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 流程模板详情查询参数
 *
 * @author Wh
 * @since 2026-11-10
 */
@Data
@NoArgsConstructor
public class QueryProcessTemplateDetailDTO {

    /**
     * 模板ID
     */
    @NotNull(message = "模板ID必传")
    private Long templateId;

}
