package com.ht.cloud.model.bo;

import com.ht.cloud.utils.OrekitUtil;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import lombok.*;
import lombok.experimental.Accessors;
import org.hipparchus.geometry.euclidean.threed.Vector3D;
import org.orekit.frames.Frame;
import org.orekit.frames.FramesFactory;
import org.orekit.frames.ITRFVersion;
import org.orekit.time.AbsoluteDate;
import org.orekit.utils.IERSConventions;
import org.orekit.utils.PVCoordinates;

import java.time.LocalDateTime;

/**
 * @program: sat-manager-cloud
 * @description: 表示卫星状态的业务对象，包含卫星的位置、速度和时间信息。
 * @author: JiachengLai
 * @create: 2024-08-20
 **/
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class SatelliteState {
    /**
     * 卫星在X轴上的位置坐标（单位：米）
     */
    private double x;

    /**
     * 卫星在Y轴上的位置坐标（单位：米）
     */
    private double y;

    /**
     * 卫星在Z轴上的位置坐标（单位：米）
     */
    private double z;

    /**
     * 卫星在X轴上的速度分量（单位：米/秒）
     */
    private double vx;

    /**
     * 卫星在Y轴上的速度分量（单位：米/秒）
     */
    private double vy;

    /**
     * 卫星在Z轴上的速度分量（单位：米/秒）
     */
    private double vz;

    /**
     * 数据对应的UTC8时间
     */
    private LocalDateTime time;

    /**
     * 将GCRF坐标系（ECI）下的卫星状态转换为ITRF坐标系（ECEF）
     *
     * @param eciData ECI坐标系下的卫星状态
     * @return ECEF 坐标系下的卫星状态
     */
    public static SatelliteState convertECItoECEF(SatelliteState eciData) {
        // 初始化Orekit库
        OrekitUtil.init();

        // 定义 ECEF 和 ECI 参考系
        Frame ecef = FramesFactory.getITRF(ITRFVersion.ITRF_2014, IERSConventions.IERS_2010, true);
        Frame eci = FramesFactory.getGCRF();

        // 创建 ECI 坐标
        Vector3D position = new Vector3D(eciData.getX(), eciData.getY(), eciData.getZ());
        Vector3D velocity = new Vector3D(eciData.getVx(), eciData.getVy(), eciData.getVz());
        PVCoordinates pvECI = new PVCoordinates(position, velocity);

        // 执行坐标转换
        LocalDateTime utc8Time = eciData.getTime();
        AbsoluteDate utcTime = AbsoluteDateUtil.utc8ToAbsoluteDate(utc8Time);
        PVCoordinates pvECEF = eci.getTransformTo(ecef, utcTime).transformPVCoordinates(pvECI);

        // 创建并返回新的SatelliteState对象，包含ECEF坐标
        return new SatelliteState()
                .setX(pvECEF.getPosition().getX())
                .setY(pvECEF.getPosition().getY())
                .setZ(pvECEF.getPosition().getZ())
                .setVx(pvECEF.getVelocity().getX())
                .setVy(pvECEF.getVelocity().getY())
                .setVz(pvECEF.getVelocity().getZ())
                .setTime(utc8Time);
    }
}
