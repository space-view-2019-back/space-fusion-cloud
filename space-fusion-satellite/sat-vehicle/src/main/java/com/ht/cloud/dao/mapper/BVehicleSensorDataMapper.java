package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.dto.vehicle.QueryVehicleSensorDataDTO;
import com.ht.cloud.model.entity.BVehicleSensorData;
import com.ht.cloud.model.vo.vehicle.VehicleSensorGpsDataVO;

import java.util.List;
import java.util.Map;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-12-16
 */
public interface BVehicleSensorDataMapper extends BaseMapper<BVehicleSensorData> {

    List<VehicleSensorGpsDataVO> getVehicleSensorData(QueryVehicleSensorDataDTO queryVehicleSensorDataDTO);

    List<Map<String, Object>> getVehicleSensorChartData(QueryVehicleSensorDataDTO queryVehicleSensorDataDTO);
}
