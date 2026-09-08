package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.dao.mapper.BSatelliteMapper;
import com.ht.cloud.model.dto.QueryMenuSatelliteDTO;
import com.ht.cloud.model.dto.QuerySatelliteListDTO;
import com.ht.cloud.model.dto.satellite.SaveSatelliteVo;
import com.ht.cloud.model.entity.BConstellation;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.vo.satellite.ShowSatelliteVo;
import com.ht.cloud.service.IBConstellationService;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IDCustomDictService;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.utils.JacksonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author LJH
 * @since 2021-04-30
 */
@Service
public class BSatelliteServiceImpl extends ServiceImpl<BSatelliteMapper, BSatellite> implements IBSatelliteService {

    @Autowired
    private BSatelliteMapper satelliteMapper;

    @Autowired
    private IBConstellationService constellationService;

    @Autowired
    private IDCustomDictService customDictService;

    @Override
    public BSatellite getSatellite(Long id) {
        return getById(id);
    }

    @Override
    public List<ShowSatelliteVo> getList(QuerySatelliteListDTO satelliteListDTO) {
        return satelliteMapper.queryList(satelliteListDTO);
    }

    @Override
    public void updateSatellite(SaveSatelliteVo vo) {
        satelliteMapper.updateSatellite(vo);
    }

    @Override
    public Set<Long> getAssignSatelliteId() {
//        SUser user = SatStpUtil.getLoginInfo();
//        return user.getMenuResources()
//                .stream()
//                .filter(e -> "screen".equals(e.getCode()))
//                .map(SMenuResource::getSatelliteId)
//                .collect(Collectors.toSet());
        return new HashSet<>();
    }

    @Override
    public Map<Long, String> getSatelliteMap() {
        return lambdaQuery().select(BSatellite::getId, BSatellite::getCnName)
                .eq(BSatellite::getManage, Boolean.TRUE)
                .list().stream()
                .collect(Collectors.toMap(BSatellite::getId, BSatellite::getCnName));
    }

    /**
     * @param satelliteIds
     * @return
     */
    @Override
    public Map<String, List<BSatellite>> queryAuthedSatellite(List<Long> satelliteIds, QueryMenuSatelliteDTO satelliteDTO) {
        if (CollectionUtil.isEmpty(satelliteIds)) {
            return new HashMap<>();
        }
       boolean isAll =  satelliteIds.contains(SfCoreSystemGlobalConstant.ALL_SAT);
        /* 获取用户拥有权限的卫星 */
        List<BSatellite> satellites = lambdaQuery()
                .select(BSatellite::getId, BSatellite::getConstellationId, BSatellite::getCnName,
                        BSatellite::getEnName, BSatellite::getCodeRateConfig, BSatellite::getInstructionSatelliteCode, BSatellite::getFovConfig, BSatellite::getOrbitHeight)
                .in(!isAll,BSatellite::getId, satelliteIds)
                .eq(!satelliteDTO.isAllSat(), BSatellite::getManage, Boolean.TRUE)
                .isNotNull(Integer.valueOf(8).equals(satelliteDTO.getType()), BSatellite::getImageConfig)
                .orderByAsc(BSatellite::getConstellationId, BSatellite::getSort)
                .list();
        if (CollectionUtil.isEmpty(satellites)) {
            return new HashMap<>();
        }
        /* 获取用户拥有权限的卫星 */
        /* 获取一个 key-星座id，value-星座名称的Map */
        Map<Long, String> constellationIdConstellationNameMap = constellationService.lambdaQuery()
                .in(BConstellation::getId, satellites.stream().map(BSatellite::getConstellationId).collect(Collectors.toList()))
                .list()
                .stream()
                .collect(Collectors.toMap(BConstellation::getId, BConstellation::getConstellationName));
        satellites.forEach(satellite -> {
            satellite.setConstellation(constellationIdConstellationNameMap.get(satellite.getConstellationId()));
        });
        /* key-星座名称 value-星座下的BSatellite对象List 的Map */
        return satellites.stream().collect(Collectors.groupingBy(BSatellite::getConstellation));
    }

    @Override
    public Long getAssignSatellite(String satelliteCode) {
        return JacksonUtil.jsonToMap(customDictService.getValue(SatCustomDictGlobalConstant.SATELLITE_LIST_8511), String.class, Long.class).get(satelliteCode);
    }

}
