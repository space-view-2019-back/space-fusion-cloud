package com.sf.quality.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 型号主表更新请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
public class WaveModelUpdateDTO {

    /**
     * 主键ID
     */
    @NotNull(message = "型号ID不能为空")
    private Long id;

    /**
     * 型号编码，唯一标识
     */
    @NotBlank(message = "型号编码不能为空")
    private String modelCode;

    /**
     * 型号名称
     */
    @NotBlank(message = "型号名称不能为空")
    private String modelName;
}
