package com.ht.cloud.service;

import com.ht.cloud.model.bo.formation.OrbitalFormationParamCfg;
import com.ht.cloud.model.dto.formation.OrbitControllerConditionDTO;
import com.ht.cloud.model.dto.formation.SatelliteCtlDeployDTO;
import com.ht.cloud.model.dto.formation.SatelliteManualDeployDTO;
import com.ht.cloud.model.entity.BAlnesBasicSatelliteRecord;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BSatelliteFormationParam;
import com.baomidou.mybatisplus.extension.service.IService;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 卫星相对参数表 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-03-13
 */
public interface IBSatelliteFormationParamService extends IService<BSatelliteFormationParam> {

    void startAutoCalcCtlDeploy(SatelliteCtlDeployDTO ctlDeployDTO);

    OrbitalFormationParamCfg getGroupConfig();

    void manualCalc(SatelliteManualDeployDTO orbitalCtlManualCalcParamDTO);

    void startManualCalcCtlDeploy(OrbitControllerConditionDTO orbitControllerConditionDTO);

    BAlnesBasicSatelliteRecord getBasicSatelliteRecord();

    void updateBasicSatelliteId(@Param("satelliteId") String satelliteId);

    List<BSatellite> satelliteList();
}
