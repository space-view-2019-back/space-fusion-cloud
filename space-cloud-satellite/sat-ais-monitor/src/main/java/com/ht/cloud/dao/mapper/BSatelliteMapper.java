package com.ht.cloud.dao.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BSatellite;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-07-31
 */
@DS("sat-db")
public interface BSatelliteMapper extends BaseMapper<BSatellite> {
    String getCxyPushConfig();

    void updateCxyPushConfig(@Param("data") String data);

    List<BSatellite> getSatelliteNameList();
}
