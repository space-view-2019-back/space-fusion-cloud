package com.ht.cloud.model.vo.formation;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 轨道控制计划预览 VO
 * <p>
 * 用于卫星轨道预览接口返回，展示单颗卫星相对基准星的当前轨道、标称轨道及二者偏差，
 * 便于前端进行轨道控制计划的可视化与对比分析。
 * </p>
 */
@Data
@NoArgsConstructor
public class OrbitControlPlanPreviewVO {

    /** 基准星代号 */
    private String refSatelliteName;
    /** 基准星 NORAD 编号 */
    private String refNorad;
    /** 本星代号 */
    private String satelliteName;
    /** 本星 ID */
    private Long satelliteId;
    /** 本星 NORAD 编号 */
    private String norad;

    /** 本星当前轨道历元（默认为首次入境出站时刻） */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDateTime currEpoch;

    /** 本星当前轨道：TOD 坐标系下布劳威尔轨道平根数（六根数组，顺序一般为 a,e,i,Ω,ω,M） */
    private List<Double> currTodElems;
    /** 本星当前轨道纬度幅角 (deg) */
    private Double currArgLat;

    /** 标称轨道：TOD 坐标系下布劳威尔轨道平根数（六根数组） */
    private List<Double> nomTodElems;
    /** 标称轨道纬度幅角 (deg) */
    private Double nomArgLat;

    /** 轨道偏差：半长轴差 (m)，当前值减标称值 */
    private Double smaDiff;
    /** 轨道偏差：倾角差 (deg) */
    private Double incDiff;
    /** 轨道偏差：升交点赤经差 (deg) */
    private Double raanDiff;
    /** 轨道偏差：纬度幅角差 (deg) */
    private Double argLatDiff;
}
