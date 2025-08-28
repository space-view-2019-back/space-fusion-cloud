package com.ht.cloud.model.bo.intg;

import cn.hutool.core.util.IdUtil;
import com.ht.cloud.model.entity.BTemperature;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = false)
public class SyncTemperatureBo {

    /**
     * 电阻类型，1-上拉电阻 2-下拉电阻
     */
    private Integer rT;

    /**
     * 基准电压
     */
    private String rV;

    /**
     * 固定电阻阻值
     */
    private Double fR;

    /**
     * 热敏电阻计算公式y=kx+b中的k
     */
    private String tK;

    /**
     * 热敏电阻计算公式y=kx+b中的b
     */
    private String tB;

    /**
     * 固定值a
     */
    private Double vA;

    /**
     * 固定值b
     */
    private Double vB;

    /**
     * 固定值c
     */
    private Double vC;

    /**
     * 热敏型号
     */
    private Integer tI;

    public BTemperature tranEny(Long satelliteId, String paramCode) {
        BTemperature entity = new BTemperature();
        entity.setId(IdUtil.getSnowflakeNextId());
        entity.setResistanceType(getRT());
        entity.setReferenceVoltage(getRV());
        entity.setFixedResistance(getFR());
        entity.setThermistorId(getTI().longValue());
        entity.setThermistorValueK(getTK());
        entity.setThermistorValueB(getTB());
        entity.setValueA(getVA());
        entity.setValueB(getVB());
        entity.setValueC(getVC());
        entity.setParamCode(paramCode);
        entity.setSatelliteId(satelliteId);
        return entity;
    }


}
