package com.sf.quality.model.dto;

import com.sf.quality.model.enums.SatelliteDeviceStatusEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 型号设备关联表更新请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
public class WaveModelSubsystemDeviceUpdateDTO {

    /**
     * 主键ID
     */
    @NotNull(message = "关联ID不能为空")
    private Long id;

    /**
     * 型号ID，关联b_wave_model.id
     */
    @NotNull(message = "型号ID不能为空")
    private Long modelId;

    /**
     * 型号分系统关联ID，关联r_wave_model_subsystem.id
     */
    @NotNull(message = "型号分系统关联ID不能为空")
    private Long modelSubsystemId;

    /**
     * 设备ID，关联b_wave_satellite_device.id
     */
    @NotNull(message = "设备ID不能为空")
    private Long deviceId;

    /**
     * 设备数量
     */
    private Integer quantity;

    /**
     * 设备状态：A A类设备, B B类设备, C C类设备, D D类设备,E_A E类设备-A类设备、E_B E类设备-B类设备、E_C E类设备-C类设备、E_D E类设备-D类设备
     */
    private SatelliteDeviceStatusEnum status;

    /**
     * 备注
     */
    private String remark;
}
