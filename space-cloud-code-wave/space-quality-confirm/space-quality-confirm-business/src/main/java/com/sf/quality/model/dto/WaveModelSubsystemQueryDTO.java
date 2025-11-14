package com.sf.quality.model.dto;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.quality.model.entity.RWaveModelSubsystem;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 型号分系统关联表查询请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = false)
public class WaveModelSubsystemQueryDTO extends Page<RWaveModelSubsystem> {

    /**
     * 型号ID
     */
    private Long modelId;

    /**
     * 分系统ID
     */
    private Long subsystemId;

    /**
     * 型号名称（模糊）
     */
    private String modelName;

    /**
     * 分系统名称（模糊）
     */
    private String subsystemName;
}
