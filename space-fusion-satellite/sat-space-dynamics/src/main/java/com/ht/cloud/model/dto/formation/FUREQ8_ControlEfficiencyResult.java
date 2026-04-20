package com.ht.cloud.model.dto.formation;

import lombok.Data;

@Data
public class FUREQ8_ControlEfficiencyResult {

    /** 半长轴作用率 (m/s): 点火1s可变半长轴量 */
    private double smaChangeRate;
    /** 燃料消耗率 (g/s) */
    private double fuelConsumptionRate;
}
