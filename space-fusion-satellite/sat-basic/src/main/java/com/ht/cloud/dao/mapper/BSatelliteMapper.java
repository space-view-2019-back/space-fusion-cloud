package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.dto.QuerySatelliteListDTO;
import com.ht.cloud.model.dto.satellite.SaveSatelliteVo;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.vo.satellite.ShowSatelliteVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author LJH
 * @since 2021-04-30
 */
public interface BSatelliteMapper extends BaseMapper<BSatellite> {

    List<ShowSatelliteVo> queryList(@Param("query") QuerySatelliteListDTO satelliteListDTO );

    void updateSatellite(SaveSatelliteVo vo);

}
