package com.sf.quality.model.vo;

import com.sf.quality.model.entity.RWaveModelSubsystemDevice;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 型号分系统绑定设备列表VO
 *
 * @author system
 * @since 2025-01-28
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ModelListSubsystemDeviceVo extends RWaveModelSubsystemDevice {

    /**
     * 设备编码
     */
    private String deviceCode;

    /**
     * 设备名称
     */
    private String deviceName;
}
