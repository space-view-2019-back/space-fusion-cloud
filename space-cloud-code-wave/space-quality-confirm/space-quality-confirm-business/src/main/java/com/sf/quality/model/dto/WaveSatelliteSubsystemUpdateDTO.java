package com.sf.quality.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 卫星分系统更新请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
public class WaveSatelliteSubsystemUpdateDTO {

    /**
     * 主键ID
     */
    @NotNull(message = "分系统ID不能为空")
    private Long id;

    /**
     * 分系统代字
     */
    @NotBlank(message = "分系统代字不能为空")
    private String subsystemCode;

    /**
     * 分系统名称
     */
    @NotBlank(message = "分系统名称不能为空")
    private String subsystemName;

    /**
     * 备注
     */
    private String remark;
}
