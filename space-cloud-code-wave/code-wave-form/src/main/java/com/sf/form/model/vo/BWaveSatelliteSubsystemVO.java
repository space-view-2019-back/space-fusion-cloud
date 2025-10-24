package com.sf.form.model.vo;

import com.sf.form.model.entity.BWaveSatelliteSubsystem;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 卫星分系统VO
 *
 * @author Wh
 * @since 2025-10-24
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class BWaveSatelliteSubsystemVO extends BWaveSatelliteSubsystem {

    /**
     * 创建人姓名
     */
    private String createByName;

    /**
     * 更新人姓名
     */
    private String updateByName;
}
