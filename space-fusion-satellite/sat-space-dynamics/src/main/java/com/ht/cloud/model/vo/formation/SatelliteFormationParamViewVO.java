package com.ht.cloud.model.vo.formation;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.bo.formation.OrbitDeployConstraint;
import com.ht.cloud.model.entity.BSatelliteFormationParam;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 卫星构型基础参数视图 VO
 * <p>
 * 用于构型基础参数接口返回，包含备选基准星、基准星参、相对轨位、部署约束及标称构型等。
 * </p>
 */
@Data
@NoArgsConstructor
public class SatelliteFormationParamViewVO {

    /** 备选基准星信息（可选参考星名称、NORAD、历元等） */
    private AltRefSat altRefSat;

    /** 基准星轨道参数（含 TOD/J2000 平根数及历元） */
    private RefSat refSat;

    /** 相对轨位参数表，按卫星维度（相对相位、相对升交点赤经等） */
    private List<BSatelliteFormationParam> relOrbits;

    /** 各升轨卫星部署约束参数（半长轴偏置、控制周期、相位阈值等） */
    private List<DeployConstraint> deployConstraints;

    /** 星下标称构型参数列表，按卫星维度（标称/当前 TOD 平根数等） */
    private List<NominalConfig> nominalConfigs;

    /**
     * 备选基准星
     * <p>用于构型计算时可选的参考卫星基本信息。</p>
     */
    @Data
    public static class AltRefSat {
        /** 卫星名称 */
        private String satelliteName;
        /** NORAD 编号 */
        private String norad;
        /** 历元时间 */
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
        private LocalDateTime epoch;
        /** 数据更新时间 */
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
        private LocalDateTime updateTime;
    }

    /**
     * 基准星轨道参数
     * <p>当前选定的基准星及其在 TOD、J2000 下的平根数等。</p>
     */
    @Data
    public static class RefSat {
        /** 卫星名称 */
        private String satelliteName;
        /** NORAD 编号 */
        private String norad;
        /** 历元时间 */
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
        private LocalDateTime epoch;
        /** 数据更新时间 */
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
        private LocalDateTime updateTime;
        /** TOD 坐标系轨道平根数（布劳威尔六根数），顺序一般为 a,e,i,Ω,ω,M */
        private List<Double> todElems;
        /** J2000 坐标系轨道平根数（布劳威尔六根数） */
        private List<Double> j2000Elems;
    }

    /**
     * 部署约束项
     * <p>单条部署约束记录，关联轨道部署约束配置 DTO。</p>
     */
    @Data
    public static class DeployConstraint {
        /** 数据主键 ID */
        private Long dataId;
        /** 轨道部署约束配置（半长轴偏置、控制周期、相位阈值等） */
        private OrbitDeployConstraint config;
    }

    /**
     * 星下标称构型参数（单星）
     * <p>标称轨道与当前轨道在 TOD 下的平根数，用于构型保持/控制计算。</p>
     */
    @Data
    public static class NominalConfig {
        /** 卫星名称 */
        private String satelliteName;
        /** NORAD 编号 */
        private String norad;
        /** 是否为基准星 */
        private boolean flagStSat;
        /** 历元时间 */
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
        private LocalDateTime epoch;
        /** 标称轨道 TOD 平根数（布劳威尔六根数） */
        private List<Double> nomTodElems;
        /** 当前轨道 TOD 平根数（布劳威尔六根数） */
        private List<Double> curTodElems;
    }
}
