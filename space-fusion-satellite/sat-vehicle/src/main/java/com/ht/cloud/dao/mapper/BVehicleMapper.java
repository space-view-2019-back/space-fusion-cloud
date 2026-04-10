package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BVehicle;

import java.util.List;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-12-16
 */
public interface BVehicleMapper extends BaseMapper<BVehicle> {

    void updateVehicleTrain(BVehicle vehicle);

    List<BVehicle> trainList();
}
