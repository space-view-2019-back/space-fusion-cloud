package com.ht.cloud.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrbitalCtlAutoCalcParamDTO {

    // 1. 电推工作时长 (s)
    protected int electricThrusterDuration;

    // 2. 轨控圈数 (圈)
    protected int controlOrbitCount;

    // 3. 首控圈号
    protected int firstControlOrbitNumber;

}