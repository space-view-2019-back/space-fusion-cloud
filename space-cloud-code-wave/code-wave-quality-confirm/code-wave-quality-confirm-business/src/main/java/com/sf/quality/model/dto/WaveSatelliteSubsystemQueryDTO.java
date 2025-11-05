package com.sf.quality.model.dto;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.quality.model.entity.BWaveSatelliteSubsystem;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 卫星分系统查询请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class WaveSatelliteSubsystemQueryDTO extends Page<BWaveSatelliteSubsystem> {

    /**
     * 分系统代字（模糊查询）
     */
    private String subsystemCode;

    /**
     * 分系统名称（模糊查询）
     */
    private String subsystemName;
}
