package com.ht.cloud.model.dto;

import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.bo.OrbitalCtlParamCfg;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.enums.DelayFlagEnum;
import com.ht.cloud.telemetry.param.ProtocolParam;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Data
@NoArgsConstructor
public class OrbitalCtlParamDTO {

    // 1. 半长轴相对量 (m)
    private Double semiMajorAxis;

    // 2. 轨道偏心率X分量
    private Double eccentricityX;

    // 3. 轨道偏心率Y分量
    private Double eccentricityY;

    // 4. 平纬度幅角 (rad)
    private Double latitudeAngle;

    // 5. 历元时刻 (s)
    private Double epochMoment;

    /*==============虚拟配置===================*/

    // 4. 近地点幅角 (rad)
    private Double argAngle;

    //与近地点幅角的差值 (rad)
    private double argAvgDiff;

    /**
     * 星上时间，TS
     */
    private Timestamp satelliteTime;

    private LocalDateTime epochTime;




    public static List<OrbitalCtlParamDTO> makeData(Set<BPackageData> packageDataList, OrbitalCtlParamCfg paramCfgBO, Long satelliteId,LocalDateTime bjTime){
      return   packageDataList.stream().map(packageData->{
          OrbitalCtlParamDTO orbitalCtlParamDTO = new OrbitalCtlParamDTO(packageData.getSatelliteTime());
          orbitalCtlParamDTO.setSemiMajorAxis(getFixedData(satelliteId, packageData.getData(),paramCfgBO.getPramsMap().get("semiMajorAxis")));
          orbitalCtlParamDTO.setEccentricityX(getFixedData(satelliteId, packageData.getData(),paramCfgBO.getPramsMap().get("eccentricityX")));
          orbitalCtlParamDTO.setEccentricityY(getFixedData(satelliteId, packageData.getData(),paramCfgBO.getPramsMap().get("eccentricityY")));
          orbitalCtlParamDTO.setLatitudeAngle(getFixedData(satelliteId, packageData.getData(),paramCfgBO.getPramsMap().get("latitudeAngle")));
          orbitalCtlParamDTO.setEpochMoment(getFixedData(satelliteId, packageData.getData(),paramCfgBO.getPramsMap().get("epochMoment")));
          orbitalCtlParamDTO.setEpochTime(bjTime.plusSeconds(orbitalCtlParamDTO.getEpochMoment().intValue()));
          return orbitalCtlParamDTO;
        }).collect(Collectors.toList());
    }


    private static Double getFixedData(Long satelliteId, byte[] data, String paramCode) {
        BParam param = CacheManager.getBParam(satelliteId, paramCode);
        ProtocolParam protocolParam = CacheManager.getParamIdProtocolParamCache(param.getId());
        try {
            return protocolParam.unpack(null, DelayFlagEnum.REALTIME, data, null, null, Boolean.FALSE).getParamValue();
        } catch (Exception e) {
            log.error("卫星[{}]参数[{}]提取异常！", param.getSatelliteId(), param.getParaCode());
            e.printStackTrace();
            return null;
        }
    }

    public void calcAvgDiff(double avgLatitudeAngle) {
        this.argAvgDiff = Math.abs(avgLatitudeAngle - this.argAngle);
    }

    public OrbitalCtlParamDTO(Timestamp satelliteTime) {
        this.satelliteTime = satelliteTime;
    }
}