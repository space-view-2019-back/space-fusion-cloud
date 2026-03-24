package com.ht.cloud.model.bo.formation;

import com.ht.cloud.model.enums.DeployStageEnum;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 轨道部署约束 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrbitDeployConstraint {

    /**
     * 升轨目标轨道半长轴偏置量
     * 单位：m
     */
    @NotNull(message = "升轨目标轨道半长轴偏置量不能为空")
    private Double smaOffset;

    /**
     * 单批次升轨控制周期
     * 单位：天
     */
    @NotNull(message = "单批次升轨控制周期不能为空")
    private Double ctrlPeriod;

    /**
     * 单批次升轨控制周期内计划升轨量
     * 单位：m
     */
    @NotNull(message = "单批次升轨控制周期内计划升轨量不能为空")
    private Double plannedAscent;

    /**
     * 升轨目标相位偏置量
     * 单位：deg
     */
    @NotNull(message = "升轨目标相位偏置量不能为空")
    private Double phaseOffset;

    /**
     * 升轨目标相位精控阈值上限
     * 单位：deg
     */
    @NotNull(message = "升轨目标相位精控阈值上限不能为空")
    private Double phaseMax;

    /**
     * 升轨目标相位精控阈值下限
     * 单位：deg
     */
    @NotNull(message = "升轨目标相位精控阈值下限不能为空")
    private Double phaseMin;

    /**
     * 相对升交点经度允许偏差
     * 单位：deg
     */
    @NotNull(message = "相对升交点经度允许偏差不能为空")
    private Double raanTolerance;

    /**
     * 部署阶段
     * 0-升轨 1-相位精控
     */
    @NotNull(message = "部署阶段不能为空")
    private DeployStageEnum flagStg;

}
