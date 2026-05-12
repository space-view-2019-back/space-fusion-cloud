package com.ht.cloud.model.dto.formation;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.bo.formation.OrbitalFormationParamCfg;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.enums.DelayFlagEnum;
import com.ht.cloud.telemetry.param.ProtocolParam;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.DateUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

@EqualsAndHashCode(callSuper = true)
@Slf4j
@Data
@NoArgsConstructor
public class OrbitalFormationParamDTO extends SatelliteGnssData {
    /**
     * GNSS数据状态 0-正常
     */
    private boolean normal;

    public static final LocalDateTime REFERENCE_TIME_BEIJING = LocalDateTime.of(2017, 1, 1, 8, 0);


    public static OrbitalFormationParamDTO makeData(Set<BPackageData> packageDataList, OrbitalFormationParamCfg paramCfgBO, Long satelliteId) {
        List<BPackageData> packageDataArray = new ArrayList<>(packageDataList);
        for (int i = packageDataArray.size() - 1; i >= 0; i--) {
            OrbitalFormationParamDTO orbitalCtlParamDTO =makeData(packageDataArray.get(i), paramCfgBO, satelliteId);
            if (ObjectUtil.isNull(orbitalCtlParamDTO)) {
                continue;
            }
            return orbitalCtlParamDTO;
        }
        return null;
    }

    private static OrbitalFormationParamDTO makeData(BPackageData packageData, OrbitalFormationParamCfg paramCfgBO, Long satelliteId) {
        OrbitalFormationParamDTO orbitalCtlParamDTO = new OrbitalFormationParamDTO(packageData.getSatelliteTime());
        orbitalCtlParamDTO.setNormal(Objects.requireNonNull(getFixedData(satelliteId, packageData.getData(), paramCfgBO.getPramsMap().get("pos"),paramCfgBO.getPackageCode())).intValue() == 0);
        if (!orbitalCtlParamDTO.isNormal()) {
            return null;
        }
        orbitalCtlParamDTO.setRx(getFixedData(satelliteId, packageData.getData(), paramCfgBO.getPramsMap().get("rx"),paramCfgBO.getPackageCode()));
        orbitalCtlParamDTO.setRy(getFixedData(satelliteId, packageData.getData(), paramCfgBO.getPramsMap().get("ry"),paramCfgBO.getPackageCode()));
        orbitalCtlParamDTO.setRz(getFixedData(satelliteId, packageData.getData(), paramCfgBO.getPramsMap().get("rz"),paramCfgBO.getPackageCode()));

        orbitalCtlParamDTO.setVx(getFixedData(satelliteId, packageData.getData(), paramCfgBO.getPramsMap().get("vx"),paramCfgBO.getPackageCode()));
        orbitalCtlParamDTO.setVy(getFixedData(satelliteId, packageData.getData(), paramCfgBO.getPramsMap().get("vy"),paramCfgBO.getPackageCode()));
        orbitalCtlParamDTO.setVz(getFixedData(satelliteId, packageData.getData(), paramCfgBO.getPramsMap().get("vz"),paramCfgBO.getPackageCode()));
        orbitalCtlParamDTO.setTime(REFERENCE_TIME_BEIJING.plusSeconds(getFixedData(satelliteId, packageData.getData(), paramCfgBO.getPramsMap().get("time")
                ,paramCfgBO.getPackageCode()).intValue()));
        return orbitalCtlParamDTO;
    }

    public static List<OrbitalFormationParamDTO> makeDataList(Set<BPackageData> packageDataList, OrbitalFormationParamCfg paramCfgBO, Long satelliteId) {
        List<OrbitalFormationParamDTO> dataList = new ArrayList<>(packageDataList.size());
        AtomicReference<OrbitalFormationParamDTO> atomicReference = new AtomicReference<>();
        Set<String> timeSet = new HashSet<>();
        packageDataList.forEach(packageData -> {
            OrbitalFormationParamDTO orbitalCtlParamDTO =makeData(packageData,paramCfgBO,satelliteId);
            if (ObjectUtil.isNotNull(orbitalCtlParamDTO) && !timeSet.contains(orbitalCtlParamDTO.getTimeFmt())) {
                timeSet.add(orbitalCtlParamDTO.getTimeFmt());
                dataList.add(orbitalCtlParamDTO);
                if(Objects.isNull(atomicReference.get())) {
                    atomicReference.set(orbitalCtlParamDTO);
                }else {
                    long betSec = LocalDateTimeUtil.between(atomicReference.get().getTime(), orbitalCtlParamDTO.getTime(), ChronoUnit.SECONDS);
                    if (betSec> paramCfgBO.getGnssInvSec()){
                        String msg = String.format("GNSS数据量超【阈值间隔】%s秒(%s)，关联数据#(1): %s (2): %s",paramCfgBO.getGnssInvSec(),betSec,atomicReference.get().getTime(),orbitalCtlParamDTO.getTime());
                        throw new InvalidParamException(msg);
                    }
                    atomicReference.set(orbitalCtlParamDTO);
                }
            }
        });
       return dataList;
    }



    private static Double getFixedData(Long satelliteId, byte[] data, String paramCode,String packageCode) {
        BParam param = CacheManager.getBParam(satelliteId, paramCode);
        if(param == null) {
            param = CacheManager.getBParam(satelliteId, paramCode.replaceAll(packageCode,packageCode+"0"));
        }
        ProtocolParam protocolParam = CacheManager.getParamIdProtocolParamCache(param.getId());
        try {
            return protocolParam.unpack(null, DelayFlagEnum.REALTIME, data, null, null, Boolean.FALSE).getParamValue();
        } catch (Exception e) {
            log.error("卫星[{}] 参数值 [{}]提取异常！", param.getSatelliteId(), param.getParaCode(), e);
            return 0.00;
        }
    }

    public OrbitalFormationParamDTO(Timestamp satelliteTime) {
        this.time = DateUtil.toLocalDateTime(satelliteTime);
    }

    public SatelliteGnssData trans() {
        return new SatelliteGnssData(this.time, this.rx, this.ry, this.rz, this.vx, this.vy, this.vz);
    }
}