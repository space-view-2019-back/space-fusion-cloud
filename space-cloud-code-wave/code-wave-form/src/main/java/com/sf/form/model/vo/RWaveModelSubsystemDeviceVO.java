package com.sf.form.model.vo;

import com.sf.form.model.entity.RWaveModelSubsystemDevice;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 型号设备关联表VO
 *
 * @author Wh
 * @since 2025-10-24
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RWaveModelSubsystemDeviceVO extends RWaveModelSubsystemDevice {

    /**
     * 型号编码
     */
    private String modelCode;

    /**
     * 型号名称
     */
    private String modelName;

    /**
     * 型号分系统关联的型号ID
     */
    private Long modelSubsystemModelId;

    /**
     * 型号分系统关联的分系统ID
     */
    private Long modelSubsystemSubsystemId;

    /**
     * 设备代号
     */
    private String deviceCode;

    /**
     * 设备名称
     */
    private String deviceName;

    /**
     * 创建人姓名
     */
    private String createByName;

    /**
     * 更新人姓名
     */
    private String updateByName;
}
