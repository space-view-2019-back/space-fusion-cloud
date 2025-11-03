package com.sf.quality.model.dto;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.quality.model.entity.BWaveSatelliteDevice;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 星上设备表查询请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class WaveSatelliteDeviceQueryDTO extends Page<BWaveSatelliteDevice> {

    /**
     * 设备代号（模糊查询）
     */
    private String deviceCode;

    /**
     * 设备名称（模糊查询）
     */
    private String deviceName;
}
