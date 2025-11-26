package com.sf.quality.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 星上设备表更新请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
public class WaveSatelliteDeviceUpdateDTO {

    /**
     * 主键ID
     */
    @NotNull(message = "设备ID不能为空")
    private Long id;

    /**
     * 设备代号
     */
    @NotBlank(message = "设备代号不能为空")
    private String deviceCode;

    /**
     * 设备名称
     */
    @NotBlank(message = "设备名称不能为空")
    private String deviceName;

    /**
     * 备注
     */
    private String remark;
}
