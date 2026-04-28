package com.ht.cloud.model.dto.formation;

import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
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

    public void setBatchNo(int no) {
          String batchNo =  String.format("批次No%d",no);
            ignitionTimings.forEach(timing -> timing.setBatchNo(batchNo));
    }

    public FUREQ13_OrbitControlResultDTO(long ignitionSecTotal, double plannedDeltaA, double estimatedFuelConsumption, List<FUREQ13_IgnitionTimingDTO> ignitionTimings) {
        this.ignitionSecTotal = ignitionSecTotal;
        this.plannedDeltaA = plannedDeltaA;
        this.estimatedFuelConsumption = estimatedFuelConsumption;
        this.ignitionTimings = ignitionTimings;
        this.ignitionCount = ignitionTimings.size();
    }

    public void addResult(FUREQ13_OrbitControlResultDTO resultDTO) {
        this.ignitionSecTotal += resultDTO.getIgnitionSecTotal();
        this.plannedDeltaA += resultDTO.getPlannedDeltaA();
        this.estimatedFuelConsumption += resultDTO.getEstimatedFuelConsumption();
        this.ignitionTimings.addAll(resultDTO.getIgnitionTimings());
        this.ignitionCount += resultDTO.getIgnitionTimings().size();
    }

    public FUREQ13_OrbitControlResultDTO copyData(){
        return  new FUREQ13_OrbitControlResultDTO(ignitionSecTotal,plannedDeltaA,estimatedFuelConsumption,new ArrayList<>(ignitionTimings));
    }

}
