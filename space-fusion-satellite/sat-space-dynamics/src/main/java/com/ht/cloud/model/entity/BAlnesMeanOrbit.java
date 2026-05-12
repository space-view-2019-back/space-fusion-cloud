package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.ht.cloud.model.bo.OrbitalElements;
import com.ht.cloud.utils.orbit.OrbitUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

/**
 * <p>
 * 卫星轨道参数表
 * </p>
 *
 * @author Wh
 * @since 2026-03-31
 */
@Slf4j
@Data
@TableName("b_alnes_mean_orbit")
public class BAlnesMeanOrbit implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;

    /**
     * 星上时间
     */
    private LocalDateTime satelliteAt;

    /**
     * 星上时间(开始)
     */
    private LocalDateTime satelliteStartAt;

    /**
     * 半长轴 (Semi-Major Axis)
     */
    private double semiMajorAxis;

    /**
     * 偏心率 (Eccentricity)
     */
    private double eccentricity;

    /**
     * 倾角 (Inclination), 单位deg
     */
    private double inclination;

    /**
     * 升交点赤经 (RAAN), 单位deg
     */
    private double rightAscensionOfAscendingNode;

    /**
     * 近地点幅角 (Argument of Perigee), 单位deg
     */
    private double argumentOfPerigee;

    /**
     * 平近点角 (Mean Anomaly), 单位deg
     */
    private double meanAnomaly;

    /**
     * 纬度幅角,单位 deg
     */
    private double argOfLat;

    /**
     * J2000轨道
     */
    private String J2000Orbit;

    /**
     * 最后的Gnss数据
     */
    private String lastGnssData;

    @TableField(exist = false)
    private String msg;

    public void  calcArgOfLat(){
        argOfLat = OrbitUtil.normalDeg(argumentOfPerigee+meanAnomaly);
    }

    public void transOrbitJson(){
        if(StrUtil.isNotBlank(J2000Orbit)){
            orbitalElements = JacksonUtil.parseObject(getJ2000Orbit(), OrbitalElements.class);
            this.J2000Orbit = StrUtil.EMPTY;
        }
    }

    @TableField(exist = false)
    private OrbitalElements orbitalElements;

    public double getSemiMajorAxisM() {
        return semiMajorAxis * 1000;
    }

    public void printElements() {
        log.info("半长轴: {} km, 偏心率: {}, 倾角: {} deg, 升交点经度: {} deg, 近地点幅角: {} deg, 平近点角: {} deg",
                semiMajorAxis, eccentricity, inclination, rightAscensionOfAscendingNode,
                argumentOfPerigee, meanAnomaly);
    }
}
