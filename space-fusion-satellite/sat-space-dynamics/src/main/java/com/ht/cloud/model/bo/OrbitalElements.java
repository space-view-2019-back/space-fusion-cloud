package com.ht.cloud.model.bo;

import com.ht.cloud.utils.orbit.OrbitUtil;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hipparchus.util.FastMath;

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
     * 半长轴 (a)
     */
    private Double semiMajorAxis;

    /**
     * 偏心率 (e)
     */
    private Double eccentricity;

    /**
     * 倾角 (i)
     */
    private Double inclination;

    /**
     * 升交点经度 (Ω)
     */
    private Double rightAscensionOfAscendingNode;

    /**
     * 近地点幅角 (ω)
     */
    private Double argumentOfPerigee;

    /**
     * 平近点角 (M)
     */
    private Double meanAnomaly;


    private Double argOfLat;

    public void  calcArgOfLat(double trueAnomaly ,double perigeeArgument){
        double argOfLatitude = FastMath.toDegrees(trueAnomaly + perigeeArgument);
        this.argOfLat = OrbitUtil.normalDeg(argOfLatitude);
    }

    /**
     * 打印KeplerianElements对象中各字段的值
     */
    public void printElements() {
        log.info("半长轴 (a): {} m", semiMajorAxis);
        log.info("偏心率 (e): {}", eccentricity);
        log.info("倾角 (i): {} rad", inclination);
        log.info("倾角 (i): {} deg", FastMath.toDegrees(inclination));
        log.info("升交点经度 (Ω): {} rad", rightAscensionOfAscendingNode);
        log.info("升交点经度 (Ω): {} deg", FastMath.toDegrees(rightAscensionOfAscendingNode));
        log.info("近地点幅角 (ω): {} rad", argumentOfPerigee);
        log.info("近地点幅角 (ω): {} deg", FastMath.toDegrees(argumentOfPerigee));
        log.info("平近点角 (M): {} rad", meanAnomaly);
        log.info("平近点角 (M): {} deg", FastMath.toDegrees(meanAnomaly));
    }


}
