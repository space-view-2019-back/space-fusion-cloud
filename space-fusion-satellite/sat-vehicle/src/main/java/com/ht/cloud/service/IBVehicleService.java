package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BVehicle;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-12-16
 */
public interface IBVehicleService extends IService<BVehicle> {

    void updateVehicleTrain(BVehicle vehicle);

    List<BVehicle> trainList();
}
