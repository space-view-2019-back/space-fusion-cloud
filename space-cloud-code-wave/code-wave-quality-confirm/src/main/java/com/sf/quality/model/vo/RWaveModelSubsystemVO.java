package com.sf.quality.model.vo;

import com.sf.quality.model.entity.RWaveModelSubsystem;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 型号分系统关联表VO
 *
 * @author Wh
 * @since 2025-10-24
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RWaveModelSubsystemVO extends RWaveModelSubsystem {

    /**
     * 型号编码
     */
    private String modelCode;

    /**
     * 型号名称
     */
    private String modelName;

    /**
     * 分系统代字
     */
    private String subsystemCode;

    /**
     * 分系统名称
     */
    private String subsystemName;

}
