package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.QueryMenuSatelliteDTO;
import com.ht.cloud.model.dto.QuerySatelliteListDTO;
import com.ht.cloud.model.dto.satellite.SaveSatelliteVo;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.vo.satellite.ShowSatelliteVo;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author LJH
 * @since 2021-04-30
 */
public interface IBSatelliteService extends IService<BSatellite> {
    BSatellite getSatellite(Long id);

    List<ShowSatelliteVo> getList(QuerySatelliteListDTO satelliteListDTO);

    void updateSatellite(SaveSatelliteVo vo);

    /**
     * 获取当前用户的授权卫星
     */
    Set<Long> getAssignSatelliteId();

    Long getAssignSatellite(String satelliteCode);

    Map<Long, String> getSatelliteMap();

    Map<String, List<BSatellite>> queryAuthedSatellite(List<Long> satelliteIds, QueryMenuSatelliteDTO satelliteDTO);
}
