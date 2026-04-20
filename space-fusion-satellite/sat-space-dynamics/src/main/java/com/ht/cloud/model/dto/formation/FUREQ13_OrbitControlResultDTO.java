package com.ht.cloud.model.dto.formation;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * FUREQ13 单批次轨控点火时刻计算结果
 * 对应：表19 输出参数
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FUREQ13_OrbitControlResultDTO {

    /**
     * 批次内点火次数 N_p'
     * 对应：表19-序号13
     */
    private int ignitionCount;

    /**
     * 累计点火时长
     */
    private long ignitionSecTotal;

    /**
     * 批次内预计变轨量 Δā_mp (m)
     * 对应：表19-序号14
     */
    private double plannedDeltaA;

    /**
     * 预估燃料消耗 ΔM_Sfuel (g)
     * 对应：表19-序号18
     */
    private double estimatedFuelConsumption;

    /**
     * 点火时序列表
     * 长度为 N_p'
     */
    private List<FUREQ13_IgnitionTimingDTO> ignitionTimings;

    // ==================== 中间计算结果（用于调试和交叉验证） ====================


}