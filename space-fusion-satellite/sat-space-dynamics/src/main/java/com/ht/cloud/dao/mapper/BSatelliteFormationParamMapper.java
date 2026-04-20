package com.ht.cloud.dao.mapper;

import com.ht.cloud.model.entity.BAlnesBasicSatelliteRecord;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BSatelliteFormationParam;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 卫星相对参数表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2026-03-13
 */
public interface BSatelliteFormationParamMapper extends BaseMapper<BSatelliteFormationParam> {

    BAlnesBasicSatelliteRecord getBasicSatelliteRecord();

    void updateBasicSatelliteId(@Param("recordId") String recordId);

    List<BSatellite> satelliteList();
}
