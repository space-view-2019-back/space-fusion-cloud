package com.ht.cloud.model.dto.formation;

import lombok.Data;

import java.time.LocalDateTime;


/**
 * 升轨时机窗口计算结果（对应 FUREQ9 式(17)~(25) 及升轨开始时刻估计步骤 12~14）
 */
@Data
public class FUREQ9_OrbitRaiseTimeResult {


    /** 式(13) 预测升交点部署精度 ΔΩ̄_err（°） */
    private double deltaOmegaErrDeg;
    /** 式(13) 预测升交点部署精度 λ
     * ̄_err（°） */
    private double deltaLambdaErrDeg;
    /** 式(14) 升轨开始标志：true 可立即开始，false 延后开始 */
    private boolean ascensionStartFlag;
    /** 发散启动标志：相位精控中相位发散但升轨后可收敛时置 true */
    private boolean divergenceStart;
    /** 式(14) 升轨机动开始历元 t_m0 */
    private LocalDateTime maneuverStartTime;
    /** 式(14) 升轨机动结束历元 t_mf */
    private LocalDateTime maneuverEndTime;

    /** 待升轨量：目标半长轴（标称 + 偏置）与当前半长轴之差 */
    private  double deltaBarAmM;
}
