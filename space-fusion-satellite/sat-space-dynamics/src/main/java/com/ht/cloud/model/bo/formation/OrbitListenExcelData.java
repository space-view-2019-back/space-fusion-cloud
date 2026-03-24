package com.ht.cloud.model.bo.formation;

import cn.hutool.core.date.LocalDateTimeUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


@Data
@NoArgsConstructor
public class OrbitListenExcelData {

    // === 轨道控制计划部分 ===
    private Integer seq;                        // 序号
    private String noradId;                     // norad编号
    private String spacecraftName;              // 航天器名称
    private String controlType;                 // 控制类型
    private String controlLevel;                // 控制等级
    private String ignitionTime;                // 点火时刻（BJT）
    private String flameoutTime;                // 熄火时刻（BJT）
    private Integer accumulatedIgnitions;       // 累计点火次数
    private Integer accumulatedDuration;        // 累计点火时长（s）
    private String controlTarget;               // 轨控指标
    private String preControlOrbitTime;         // 控前定轨时刻T1
    private String theoreticalControlAmount;    // 理论控制量（M）
    private String theoreticalFuelConsumption;  // 理论燃料消耗（kg）

    // === 轨道控制效果评估部分 (待填报留空) ===
    private String actualControlAmount;         // 实际控制量
    private String actualFuelConsumption;       // 实际燃料消耗（kg）
    private String postControlOrbitTime;        // 控后定轨时刻T2
    private String precisionEvaluation = "持续变轨中";         // 控后24小时星历精度评估

}
