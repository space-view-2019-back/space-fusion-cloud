package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BVehicleSensorDataMapper;
import com.ht.cloud.model.dto.vehicle.QueryVehicleSensorDataDTO;
import com.ht.cloud.model.entity.BVehicleSensorData;
import com.ht.cloud.model.vo.vehicle.VehicleSensorGpsDataVO;
import com.ht.cloud.service.IBVehicleSensorDataService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-12-16
 */
@Service
public class BVehicleSensorDataServiceImpl extends ServiceImpl<BVehicleSensorDataMapper, BVehicleSensorData> implements IBVehicleSensorDataService {


    @Autowired
    private BVehicleSensorDataMapper bVehicleSensorDataMapper;


    @Override
    public List<VehicleSensorGpsDataVO> getVehicleSensorData(QueryVehicleSensorDataDTO queryVehicleSensorDataDTO) {
        return bVehicleSensorDataMapper.getVehicleSensorData(queryVehicleSensorDataDTO);
    }

    @Override
    public List<Map<String, Object>> getVehicleSensorChartData(QueryVehicleSensorDataDTO queryVehicleSensorDataDTO) {
        return bVehicleSensorDataMapper.getVehicleSensorChartData(queryVehicleSensorDataDTO);
    }
}
