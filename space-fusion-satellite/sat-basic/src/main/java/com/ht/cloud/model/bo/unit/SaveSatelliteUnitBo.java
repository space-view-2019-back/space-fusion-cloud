package com.ht.cloud.model.bo.unit;

import com.ht.cloud.model.entity.BSatelliteUnit;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaveSatelliteUnitBo implements Serializable {

    private Long id;

    /**
     * 部件类型
     */
    @NotBlank(message = "部件类型" + "必填")
    private String unitType;

    /**
     * 分系统
     */
    @NotBlank(message = "分系统" + "必填")
    private String sysCode;

    /**
     * 部件统称
     */
    @NotBlank(message = "部件统称" + "必填")
    private String unitGroup;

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

    /**
     * 部件负责人存json
     */
    @NotEmpty(message = "部件负责人" + "必填")
    private List<SatelliteUnitPersonInfoBo> unitPersonList;

    public BSatelliteUnit transEty() {
        BSatelliteUnit satelliteUnit = new BSatelliteUnit(id, unitType, sysCode, unitGroup, unitStyle, providerName, unitPersonList);
        satelliteUnit.setDevice(device);
        return satelliteUnit;
    }

    public ValidSatelliteUnitBo transValidEty() {
        ValidSatelliteUnitBo satelliteUnit = new ValidSatelliteUnitBo(id, unitStyle, providerName, device);
        return satelliteUnit;
    }
}
