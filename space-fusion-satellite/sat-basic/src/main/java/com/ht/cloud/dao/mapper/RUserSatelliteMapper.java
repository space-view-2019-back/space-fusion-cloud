package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.RUserSatellite;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-29
 */
public interface RUserSatelliteMapper extends BaseMapper<RUserSatellite> {

    @Select("select distinct satellite_id from r_user_satellite where user_id = #{userId}")
    List<Long> querySatelliteIds(Long userId);
}
