package com.ht.cloud.model.entity;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.DingTalkMessage;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.ht.cloud.utils.orbit.OrbitUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.mq.service.IRocketMQService;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-04-27
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_tle_parse_result")
public class BTleParseResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 系统ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 参考 Tle Id
     */
    private Long refTleId;

    /**
     * TLE更新时间(北京时)
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime tleTime;

    /**
     * 参考DEG配置
     */
    private Long refDegConfigId;

    /**
     * 外推时长(h)
     */
    private double extHours;

    /**
     * 降交点地方时
     */
    private String localTimeDn;

    /**
     * 轨道历元(北京时)
     */
    private LocalDateTime epochTime;


    /*  ====================卫星轨道信息=================== */

    /**
     * 平半长轴(km)
     */
    private double semiMajorAxis;

    /**
     * 平偏心率
     */
    private double eccentricity;

    /**
     * 平轨道倾角(deg)
     */
    private double inclination;

    /**
     * 平升交点赤经(deg)
     */
    private double raan;

    /**
     * 平近地点辐角(deg)
     */
    private double argOfPerigee;

    /**
     * 平近点角(deg)
     */
    private double meanAnomaly;


    /*  ====================计算所得=================== */

    /**
     * 平纬度辐角(deg)
     */
    private double argOfLatitude;

    /**
     * 平交点周期(sec)
     */
    private double nodalPeriod;


    /*  ====================外推计算信息=================== */

    /**
     * 远地点时刻(北京时)
     */
    private LocalDateTime apogeeTime;

    /**
     * 近地点高度(km)
     */
    private double perigeeHeight;

    /**
     * 远地点高度(km)
     */
    private double apogeeHeight;

    /**
     * 升交点赤经漂移率(deg/天)
     */
    private double raanDriftRate;

    /**
     * 纬度辐角变率(deg/s)
     */
    private double argLatDriftRate;

    /*  ====================相对构型参数信息=================== */

    /**
     * 相对相位(deg)
     */
    private double relativeArgLat;

    /**
     * 相对RAAN(deg)
     */
    private double relativeRaan;

    /**
     * 升交点赤经漂移率差值（X星-基准星）
     */
    private double relativeRaanRate;

    /**
     * 纬度幅角变率差值（X星-基准星）
     */
    private double relativeArgLatRate;

    /**
     * 是否超差
     */
    private Boolean outOfBounds;

    /**
     * 是否为TLE解析
     */
    private Boolean tleParse;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;

    /**
     * 更新时间
     */
    private LocalDateTime updateAt;



    /*==========虚拟字段=======*/
    /**
     * 卫星名称
     */
    @TableField(exist = false)
    private String satelliteName;

    /**
     * 卫星名称
     */
    @TableField(exist = false)
    private double sma;

    public BTleParseResult(Long satelliteId,BTle refTle) {
        this.satelliteId = satelliteId;
        this.refTleId = refTle.getId();
        this.tleTime = refTle.getTleTime();
        this.id  = IdUtil.getSnowflakeNextId();
        this.createAt  = LocalDateTime.now();
        this.tleParse  = Boolean.FALSE;
    }

    public void calcRelativePhase(BTleParseResult refResult,BSatelliteDegConfig satelliteDegConfig){
        //标称相位值
        double calcRelativeDeg =   OrbitUtil.modDeg(refResult.getArgOfLatitude()+satelliteDegConfig.getRefRelativeDeg());
        //计算相位差
        this.relativeArgLat =  handleDeg(OrbitUtil.modDeg(getArgOfLatitude()-calcRelativeDeg));
        calcRelativeArgLatRate(refResult);
    }

    public void calcRelativeArgLatRate(BTleParseResult refResult){

        this.relativeArgLatRate =  getArgLatDriftRate()-refResult.getArgLatDriftRate();
    }

    public void calRelativeRAAN(BTleParseResult refResult,BSatelliteDegConfig satelliteDegConfig){
        //标称RAAN值
        double  calcRelativeRaanDeg =   OrbitUtil.modDeg(refResult.getRaan()+satelliteDegConfig.getRefRelativeRaanDeg());
        //标称RAAN值差
        this.relativeRaan  = handleDeg(OrbitUtil.modDeg(getRaan()-calcRelativeRaanDeg));
        this.relativeRaanRate =  getRaanDriftRate()-refResult.getRaanDriftRate();
    }

    public void calRelativeRaanRate(BTleParseResult refResult){
        this.relativeRaanRate =  getRaanDriftRate()-refResult.getRaanDriftRate();
    }

    public void calcOutOfBounds(BSatelliteDegConfig satelliteDegConfig){
        //卫星漂移判定
        this.outOfBounds =  (getRelativeArgLat() >=  satelliteDegConfig.getRelativeLowerDeg()
                && getRelativeArgLat() <=  satelliteDegConfig.getRelativeUpperDeg())
                                && (getRelativeRaan() >=  satelliteDegConfig.getRelativeRaanLowerDeg()
                && getRelativeRaan() <=  satelliteDegConfig.getRelativeRaanUpperDeg());
        this.updateAt = LocalDateTime.now();
        if(outOfBounds){
            String sat = CacheManager.satelliteIdToBSatelliteCache.get(getSatelliteId()).getCnName();
            DingTalkMessage dingTalkMsg = new DingTalkMessage(SatSystemGlobalConstant.RAAN_ERROR_SATELLITE_ID, DingTalkLogEnum.ORBIT_RAAN_EXCEPTION.getDesc()+"("+sat+")", "外推时间为："+ LocalDateTimeUtil.formatNormal(epochTime)
                    , DingTalkLogEnum.ORBIT_RAAN_EXCEPTION);
            SpringUtil.getBean(IRocketMQService.class).asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(dingTalkMsg.getSatelliteId())), dingTalkMsg);
        }
    }

    public double handleDeg(double deg) {
        double subDeg = 0.0;
        if (deg > 180.0) {
            subDeg = 360.0;
        } else if(deg < -180.0) {
            subDeg = - 360.0;
        }
        return deg - subDeg;
    }


}
