package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BVehicleMapper;
import com.ht.cloud.model.entity.BVehicle;
import com.ht.cloud.service.IBVehicleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-12-16
 */
@Service
public class BVehicleServiceImpl extends ServiceImpl<BVehicleMapper, BVehicle> implements IBVehicleService {

    @Autowired
    private BVehicleMapper bVehicleMapper;


    @Override
    public void updateVehicleTrain(BVehicle vehicle) {
        bVehicleMapper.updateVehicleTrain(vehicle);
    }

    @Override
    public List<BVehicle> trainList() {
        return bVehicleMapper.trainList();
    }
}
