package com.ht.cloud.model.bo.formation;

import com.ht.cloud.model.enums.DeployStageEnum;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrbitControlPlanConfig {

    /**
     * 用户卫星标识
     */
    @NotNull(message = "用户侧卫星标识")
    private String sateCode;

    /**
     * 用户指令地址
     */
    @NotNull(message = "用户指令地址")
    private String insAddr;


    /**
     * 轨控自主规划首控最小圈号：触发第一次自主轨控规划所需的最小轨道圈数。
     */
    @NotNull(message = "首控最小圈号不能为空")
    private Integer minRevFirstAuto;

    /**
     * 自主轨控规划时长：单次自主轨控规划的时间长度。
     */
    @NotNull(message = "自主轨控规划时长不能为空")
    private Integer autoPlanDur;

    /**
     * 应急报送周期：应急状态下遥测或状态报告的时间间隔。
     */
    @NotNull(message = "应急报送周期不能为空")
    private Integer emgRptCyc;

    /**
     * 目标轨道半长轴偏置量（m）。
     */
    @NotNull(message = "目标轨道半长轴偏置量不能为空")
    private Double tgtSmaBiasM;

    /**
     * 单批次升轨控制周期（秒）。
     */
    @NotNull(message = "单批次升轨控制周期不能为空")
    private Integer batRaiseCycD;

    /**
     * 单批次升轨控制周期内计划升轨量（m）。
     */
    @NotNull(message = "单批次计划升轨量不能为空")
    private Double batPlanRaiseM;

    /**
     * 升轨目标相位偏置量（deg）。
     */
    @NotNull(message = "升轨目标相位偏置量不能为空")
    private Double raiseTgtPhBiasDeg;

    /**
     * 升轨目标相位精控阈值上限（deg）。
     */
    @NotNull(message = "升轨目标相位精控阈值上限不能为空")
    private Double raiseTgtPhFineHiDeg;

    /**
     * 升轨目标相位精控阈值下限（deg）。
     */
    @NotNull(message = "升轨目标相位精控阈值下限不能为空")
    private Double raiseTgtPhFineLoDeg;

    /**
     * 相对升交点经度允许偏差（deg）。
     */
    @NotNull(message = "相对升交点经度允许偏差不能为空")
    private Double relRaanTolDeg;

    /**
     * 应急材料报送周期（天）： 用于生成报送文件。
     */
    @NotNull(message = "应急材料报送周期不能为空")
    private Integer forecastDataDay;

    /**
     * 部署阶段：0-升轨 1-相位精控。
     */
    @NotNull(message = "部署阶段不能为空")
    private DeployStageEnum depStage;

    /**
     * 使用相对升交点赤经约束
     */
    private boolean useRaanRule;


}
