package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.vehicle.QueryVehicleSensorDataDTO;
import com.ht.cloud.model.entity.BVehicleSensorData;
import com.ht.cloud.model.vo.vehicle.VehicleSensorGpsDataVO;

import java.util.List;
import java.util.Map;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-12-16
 */
public interface IBVehicleSensorDataService extends IService<BVehicleSensorData> {

    List<VehicleSensorGpsDataVO> getVehicleSensorData(QueryVehicleSensorDataDTO queryVehicleSensorDataDTO);

    List<Map<String, Object>> getVehicleSensorChartData(QueryVehicleSensorDataDTO queryVehicleSensorDataDTO);
}
