package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BSatelliteExt;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 卫星扩展表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2026-07-17
 */
public interface BSatelliteExtMapper extends BaseMapper<BSatelliteExt> {

    /**
     * 按 satellite_id 列表 + type 批量查询卫星扩展配置
     *
     * @param satelliteIds 卫星id列表
     * @param type         扩展配置类型
     * @return 配置列表
     */
    List<BSatelliteExt> selectBySatelliteIdsAndType(@Param("satelliteIds") List<Long> satelliteIds,
                                                    @Param("type") String type);
}
