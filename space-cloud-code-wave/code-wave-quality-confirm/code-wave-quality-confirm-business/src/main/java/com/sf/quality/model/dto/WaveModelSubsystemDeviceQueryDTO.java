package com.sf.quality.model.dto;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.quality.model.entity.RWaveModelSubsystemDevice;
import com.sf.quality.model.enums.SatelliteDeviceStatusEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 型号设备关联表查询请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class WaveModelSubsystemDeviceQueryDTO extends Page<RWaveModelSubsystemDevice> {

    /**
     * 型号ID
     */
    private Long modelId;

    /**
     * 型号名称（模糊查询）
     */
    private String modelName;

    /**
     * 型号分系统关联ID
     */
    private Long modelSubsystemId;

    /**
     * 分系统名称（模糊查询）
     */
    private String subsystemName;

    /**
     * 设备ID
     */
    private Long deviceId;

    /**
     * 设备名称（模糊查询）
     */
    private String deviceName;

    /**
     * 设备状态
     */
    private SatelliteDeviceStatusEnum status;
}
