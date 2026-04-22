package com.ht.cloud.model.vo.formation;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.bo.formation.OrbitControlPlanConfig;
import com.ht.cloud.model.bo.satellite.OrbitControlConfig;
import com.ht.cloud.model.bo.satellite.SatelliteExpInfo;
import com.ht.cloud.model.entity.BAlnesBasicSatelliteRecord;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.model.entity.BSatellite;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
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

    /** 基准星信息（可选参考星名称、NORAD、历元等） */
    private BasicSatelliteVO basicSatellite;

    /** 基准星轨道参数（含 TOD/J2000 平根数及历元） */
    private List<BasicSatelliteDetail> satelliteDetailList;

    /**
     * 备选基准星
     * <p>用于构型计算时可选的参考卫星基本信息。</p>
     */
    @Data
    @NoArgsConstructor
    public static class BasicSatelliteVO {
        /** 卫星名称 */
        private String satelliteName;
        private Long satelliteId;
        /** NORAD 编号 */
        private String catalogNumber;
        /** 历元时间 */
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
        private LocalDateTime epoch;

        /** 数据更新时间 */
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
        private LocalDateTime updateTime;

        /** 基准卫星轨道确定时间 */
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
        private LocalDateTime confirmTime;

        /**
         * 是否自动计算
         */
        private boolean autoCalc;

        /** 基准星轨道参数（含 TOD/J2000 平根数及历元） */
        private BAlnesMeanOrbit meanOrbit;

        public BasicSatelliteVO(BSatellite satellite) {
            this.satelliteName = satellite.getCnName();
            this.satelliteId = satellite.getId();
            this.catalogNumber = satellite.getCatalogNumber();
        }

        public void addMeanOrbit(BAlnesMeanOrbit meanOrbit) {
            meanOrbit.transOrbitJson();
            this.meanOrbit = meanOrbit;
            this.epoch = meanOrbit.getSatelliteAt();
            this.updateTime = meanOrbit.getCreateAt();
        }

        public void addBasicRecord(BAlnesBasicSatelliteRecord meanOrbit) {
            this.confirmTime = meanOrbit.getCreateAt();
            this.updateTime = meanOrbit.getCreateAt();
            this.autoCalc = meanOrbit.isAutoCalc();
        }


    }

    /**
     * 基准星轨道参数
     * <p>当前选定的基准星及其在 TOD、J2000 下的平根数等。</p>
     */
    @EqualsAndHashCode(callSuper = true)
    @Data
    @NoArgsConstructor
    public static class BasicSatelliteDetail extends BasicSatelliteVO {

        /**
         * 相对升交点赤经(DEG)
         */

        private BigDecimal refRaan;

        /**
         * 相对纬度幅角(DEG)
         */
        private BigDecimal refArgOfLat;

        /**
         * 部署参数配置
         */
        private OrbitControlPlanConfig planConfig;

        /**
         * 轨控参数配置
         */
        private OrbitControlConfig orbitControlConfig;

        public BasicSatelliteDetail(BSatellite satellite) {
           super(satellite);
           orbitControlConfig = JacksonUtil.parseObject(satellite.getExpInfo(), SatelliteExpInfo.class).getOrbitControl();
        }

        public void addPlanConfig(String config) {
            if(StrUtil.isNotBlank(config)){
                this.planConfig = JacksonUtil.parseObject(config, OrbitControlPlanConfig.class);
            }
        }
    }

}
