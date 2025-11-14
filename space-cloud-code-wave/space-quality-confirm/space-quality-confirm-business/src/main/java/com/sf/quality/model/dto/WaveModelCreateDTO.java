package com.sf.quality.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 型号主表创建请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
public class WaveModelCreateDTO {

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
