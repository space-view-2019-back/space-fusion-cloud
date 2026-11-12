package com.sf.biz.model.dto.dict;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 自定义字典删除参数
 *
 * @author Wh
 * @since 2026-11-10
 */
@Schema(description = "自定义字典删除参数")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RemoveCustomDictDTO {

    /**
     * 字典ID
     */
    @NotNull(message = "字典ID必传")
    @Schema(description = "字典ID，必填", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long dataId;

}
