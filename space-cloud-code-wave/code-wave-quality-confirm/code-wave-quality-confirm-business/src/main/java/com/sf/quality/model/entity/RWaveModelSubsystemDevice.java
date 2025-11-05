package com.sf.quality.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.sf.quality.model.enums.SatelliteDeviceStatusEnum;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 型号设备关联表，记录每个型号包含的设备及其状态
 * </p>
 *
 * @author Wh
 * @since 2025-10-24
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("r_wave_model_subsystem_device")
public class RWaveModelSubsystemDevice implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 型号ID，关联b_wave_model.id
     */
    private Long modelId;

    /**
     * 型号分系统关联ID，关联r_wave_model_subsystem.id
     */
    private Long modelSubsystemId;

    /**
     * 设备ID，关联b_wave_satellite_device.id
     */
    private Long deviceId;

    /**
     * 设备数量
     */
    private Integer quantity;

    /**
     * 设备状态：A A类设备, B B类设备, C C类设备, D D类设备,E_A E类设备-A类设备、E_B E类设备-B类设备、E_C E类设备-C类设备、E_D E类设备-D类设备
     */
    private SatelliteDeviceStatusEnum status;

    private String remark;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;

    /**
     * 更新时间
     */
    private LocalDateTime updateAt;

    /**
     * 创建人ID
     */
    private Long createBy;

    /**
     * 更新人ID
     */
    private Long updateBy;

    /**
     * 删除标志
     */
    private Boolean delFlag;
}
