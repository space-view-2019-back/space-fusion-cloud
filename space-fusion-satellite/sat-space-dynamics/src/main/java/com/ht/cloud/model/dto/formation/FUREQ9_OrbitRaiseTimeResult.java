package com.ht.cloud.model.dto.formation;

import lombok.Data;

import java.time.LocalDateTime;


/**
 * 升轨时机窗口计算结果（对应 FUREQ9 式(17)~(25) 及升轨开始时刻估计步骤 12~14）
 */
@Data
public class FUREQ9_OrbitRaisingResult {

    /** 式(17) 后续升轨机动时长 t_m（s） */
    private double maneuverDurationSec;
    /** 式(20) 相对相位周期 T_ph（s） */
    private double relativePhasePeriodSec;
    /** 式(23) 距最近相位对准时机的间隔时长 t_pc（s） */
    private double phaseAlignIntervalSec;
    /** 式(19) 相对相位变化率 Δλ̇（°/s） */
    private double deltaLambdaDotDegPerSec;
    /** 式(24) 相对升交点赤经变化率 ΔΩ̇（°/s） */
    private double deltaOmegaDotDegPerSec;
    /** 式(25) 相对相位周期内升交点相对进动量 ΔΩ̄_ph（°） */
    private double deltaOmegaPrecessionInPhasePeriodDeg;
    /** 式(18) 修订后的升轨段相对相位 Δλ̄（°），范围 (-360°, 0°] */
    private double revisedDeltaLambdaDeg;
    /** 式(21) 轨控过程相对标称轨道的相位偏差 Δλ_m（°） */
    private double deltaLambdaControlDeg;
    /** 式(22) 归一化到 [0,360°) 的瞬时升轨相对相位到位偏差 Δλ̄_err（°） */
    private double deltaLambdaErrDeg;
    /** 式(12) 轨控过程升交点经度偏差 ΔΩ_m（°） */
    private double deltaOmegaControlDeg;
    /** 式(13) 实时相对升交点经度到达偏差 ΔΩ̄_err（°） */
    private double deltaOmegaErrDeg;
    /** 式(14) 升轨开始标志：true 可立即开始，false 延后开始 */
    private boolean ascensionStartFlag;
    /** 式(14) 升轨机动开始历元 t_m0 */
    private LocalDateTime maneuverStartTime;
    /** 式(14) 升轨机动结束历元 t_mf */
    private LocalDateTime maneuverEndTime;

    /** 待升轨量：目标半长轴（标称 + 偏置）与当前半长轴之差 */
    private  double deltaBarAmKm;
}
