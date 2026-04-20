package com.ht.cloud.model.bo;

import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.utils.orbit.OrbitUtil;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * @program: sat-manager-cloud
 * @description: 轨道六根数类，用于存储KeplerianOrbit中的轨道参数。
 * @author: JiachengLai
 * @create: 2024-07-24
 **/
@Data
@Slf4j
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrbitalElements {
    /**
     * 半长轴 (a) 单位KM
     */
    private Double semiMajorAxis;

    /**
     * 偏心率 (e)
     */
    private Double eccentricity;

    /**
     * 倾角 (i),单位 deg
     */
    private Double inclination;

    /**
     * 升交点经度 (Ω),单位 deg
     */
    private Double rightAscensionOfAscendingNode;

    /**
     * 近地点幅角 (ω),单位 deg
     */
    private Double argumentOfPerigee;

    /**
     * 平近点角 (M),单位 deg
     */
    private Double meanAnomaly;


    /**
     * 打印KeplerianElements对象中各字段的值
     */
    public void printElements() {
        log.info("半长轴: {} km, 偏心率: {}, 倾角: {} deg, 升交点经度: {} deg, 近地点幅角: {} deg, 平近点角: {} deg",
                semiMajorAxis, eccentricity, inclination, rightAscensionOfAscendingNode,
                argumentOfPerigee, meanAnomaly);
    }

    /**
     * 转为平根轨道实体（仅六根数；satelliteId、createAt、satelliteAt 需调用方补全）
     */
    public BAlnesMeanOrbit transEty() {
        BAlnesMeanOrbit entity = new BAlnesMeanOrbit();
        entity.setSemiMajorAxis(toPrimDouble(semiMajorAxis));
        entity.setEccentricity(toPrimDouble(eccentricity));
        entity.setInclination(toPrimDouble(inclination));
        entity.setRightAscensionOfAscendingNode(toPrimDouble(rightAscensionOfAscendingNode));
        entity.setArgumentOfPerigee(toPrimDouble(argumentOfPerigee));
        entity.setMeanAnomaly(toPrimDouble(meanAnomaly));
        entity.calcArgOfLat();
        return entity;
    }

    private static double toPrimDouble(Double v) {
        return v != null ? v : 0.0;
    }

}
