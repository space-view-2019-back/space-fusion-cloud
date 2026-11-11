package com.sf.biz.model.dto.dict;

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
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RemoveCustomDictDTO {

    /**
     * 字典ID
     */
    @NotNull(message = "字典ID必传")
    private Long dataId;

}
