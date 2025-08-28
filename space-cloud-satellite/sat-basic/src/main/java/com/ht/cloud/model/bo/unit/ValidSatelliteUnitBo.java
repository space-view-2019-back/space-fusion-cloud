package com.ht.cloud.model.bo.unit;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ValidSatelliteUnitBo implements Serializable {

    private Long id;

    /**
     * 部件型号
     */
    @NotBlank(message = "部件型号" + "必填")
    private String unitStyle;

    /**
     * 厂家名称
     */
    @NotBlank(message = "厂家名称" + "必填")
    private String providerName;

    /**
     * 所属设备
     */
    @NotBlank(message = "所属设备" + "必填")
    private String device;

}
