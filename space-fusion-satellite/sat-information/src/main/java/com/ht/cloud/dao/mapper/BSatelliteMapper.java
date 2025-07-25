package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BSatellite;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2020-06-18
 */
public interface BSatelliteMapper extends BaseMapper<BSatellite> {

    @Select("select rule_desc from b_instruction_rule where satellite_id=#{satelliteId} and stage_type= 3 and instruction_type = 3 limit 1")
    String getCommonBeforExp(@Param("satelliteId") Long satelliteId);

}
