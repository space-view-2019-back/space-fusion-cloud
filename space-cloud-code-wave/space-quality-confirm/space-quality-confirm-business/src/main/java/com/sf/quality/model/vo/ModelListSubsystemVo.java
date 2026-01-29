package com.sf.quality.model.vo;

import com.sf.quality.model.entity.RWaveModelSubsystem;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 型号绑定分系统列表VO
 *
 * @author system
 * @since 2025-01-28
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ModelListSubsystemVo extends RWaveModelSubsystem {

    /**
     * 分系统编码
     */
    private String subsystemCode;

    /**
     * 分系统名称
     */
    private String subsystemName;

    /**
     * 型号分系统绑定的设备列表
     */
    private List<ModelListSubsystemDeviceVo> devices;
}
